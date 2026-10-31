package ke.solomon.waterleak.monitoring;

import static ke.solomon.waterleak.api.Values.*;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import ke.solomon.waterleak.devices.Registry;
import ke.solomon.waterleak.live.LiveEvents;
import ke.solomon.waterleak.storage.Db;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Durable evidence state. Only new continuous valid LIVE intervals advance timers. */
@Service
@SuppressWarnings("unchecked")
public class Monitor {
  private final Db db;
  private final Registry registry;
  private final LiveEvents live;

  public Monitor(Db d, Registry r, LiveEvents l) {
    db = d;
    registry = r;
    live = l;
  }

  private void clear(Map<String, Object> s) {
    s.put("window", new ArrayList<>());
    s.put("freshMs", 0L);
    s.put("pendingMs", 0L);
    s.put("recoveryMs", 0L);
    s.put("detectionState", "QUALITY_UNKNOWN");
    s.put("continuity", false);
  }

  @EventListener(ApplicationReadyEvent.class)
  @Transactional
  public void restart() {
    registry.lock(1);
    var row = db.one("SELECT * FROM monitoring_states WHERE section_id=1 FOR UPDATE");
    var s = db.object(text(row, "state_json"));
    clear(s);
    db.update("UPDATE monitoring_states SET state_json=? WHERE section_id=1", db.json(s));
    db.update("UPDATE alerts SET quality_unknown=TRUE WHERE condition_state='ACTIVE'");
  }

  public void sample(
      Map<String, Object> d, Map<String, Object> m, Map<String, Object> config, boolean eligible) {
    var row = db.one("SELECT * FROM monitoring_states WHERE section_id=1 FOR UPDATE");
    var s = db.object(text(row, "state_json"));
    var raw = (Map<String, Object>) m.get("rawInterval");
    long duration = number(raw, "intervalEndMs") - number(raw, "intervalStartMs");
    boolean continuous =
        eligible
            && Boolean.TRUE.equals(s.get("continuity"))
            && Objects.equals(s.get("boot"), m.get("bootId"))
            && Objects.equals(s.get("config"), m.get("detectionConfigId"))
            && Objects.equals(s.get("inletCalibration"), m.get("inletCalibrationId"))
            && Objects.equals(s.get("outletCalibration"), m.get("outletCalibrationId"))
            && s.get("sequence") != null
            && number(s, "sequence") + 1 == number(m, "sequence")
            && number(s, "endMs") == number(raw, "intervalStartMs");
    if (!continuous) clear(s);
    s.put("latestMeasurement", m);
    s.put("quality", m.get("quality"));
    s.put("lastReceivedAt", m.get("receivedAt"));
    s.put("lastAcquisitionAt", m.get("acquisitionEnd"));
    s.put("boot", m.get("bootId"));
    s.put("config", m.get("detectionConfigId"));
    s.put("inletCalibration", m.get("inletCalibrationId"));
    s.put("outletCalibration", m.get("outletCalibrationId"));
    s.put("sequence", m.get("sequence"));
    s.put("endMs", raw.get("intervalEndMs"));
    Long active = row.get("active_alert_id") == null ? null : number(row, "active_alert_id");
    if (eligible && config != null) {
      Instant end = instant(text(m, "acquisitionEnd"));
      s.put(
          "lastEligibleAt",
          time(
              end.plusMillis(
                  raw.get("clockUncertaintyMs") == null ? 0 : number(raw, "clockUncertaintyMs"))));
      s.put("staleMs", config.get("stale_ms"));
      s.put("continuity", true);
      if (row.get("offline_alert_id") != null) {
        recover(number(row, "offline_alert_id"), end);
        db.update("UPDATE monitoring_states SET offline_alert_id=NULL WHERE section_id=1");
      }
      var window = (List<Map<String, Object>>) s.computeIfAbsent("window", k -> new ArrayList<>());
      window.add(
          map(
              "duration",
              duration,
              "inlet",
              m.get("inletLitres"),
              "outlet",
              m.get("outletLitres")));
      long width = number(config, "window_ms");
      long total = window.stream().mapToLong(x -> number(x, "duration")).sum();
      while (total > width && !window.isEmpty()) total -= number(window.remove(0), "duration");
      long oldFresh = ((Number) s.getOrDefault("freshMs", 0)).longValue();
      s.put("freshMs", Math.min(oldFresh + duration, number(config, "stabilisation_ms")));
      if (oldFresh < number(config, "stabilisation_ms"))
        s.put(
            "detectionState",
            number(s, "freshMs") >= number(config, "stabilisation_ms")
                ? (active == null ? "NORMAL" : "SUSPECTED_LOSS")
                : "STABILISING");
      else if (total == width) {
        double iq = window.stream().mapToDouble(x -> decimal(x, "inlet")).sum() * 60000 / width;
        double oq = window.stream().mapToDouble(x -> decimal(x, "outlet")).sum() * 60000 / width;
        double difference = iq - oq,
            threshold =
                Math.max(
                    decimal(config, "absolute_lpm"), decimal(config, "relative_fraction") * iq);
        if (active == null) {
          long pending =
              difference > threshold
                  ? ((Number) s.getOrDefault("pendingMs", 0)).longValue() + duration
                  : 0;
          s.put("pendingMs", pending);
          s.put("detectionState", pending > 0 ? "PENDING" : "NORMAL");
          if (pending >= number(config, "trigger_ms")) {
            active = open(d, "SUSPECTED_LOSS", end, config, difference);
            db.update("UPDATE monitoring_states SET active_alert_id=? WHERE section_id=1", active);
            s.put("detectionState", "SUSPECTED_LOSS");
            s.put("pendingMs", 0L);
          }
        } else {
          db.update(
              "UPDATE alerts SET"
                  + " quality_unknown=FALSE,peak_difference_lpm=GREATEST(COALESCE(peak_difference_lpm,0),?)"
                  + " WHERE id=?",
              difference,
              active);
          long recovery =
              difference < decimal(config, "clearing_ratio") * threshold
                  ? ((Number) s.getOrDefault("recoveryMs", 0)).longValue() + duration
                  : 0;
          s.put("recoveryMs", recovery);
          s.put("detectionState", recovery > 0 ? "RECOVERY_PENDING" : "SUSPECTED_LOSS");
          if (recovery >= number(config, "recovery_ms")) {
            recover(active, end);
            active = null;
            db.update("UPDATE monitoring_states SET active_alert_id=NULL WHERE section_id=1");
            s.put("detectionState", "NORMAL");
            s.put("recoveryMs", 0L);
          }
        }
      }
    } else if (active != null)
      db.update("UPDATE alerts SET quality_unknown=TRUE WHERE id=?", active);
    db.update(
        "UPDATE monitoring_states SET device_id=?,state_json=? WHERE section_id=1",
        d.get("id"),
        db.json(s));
    live.publish("MEASUREMENT", m.get("sampleId").toString(), d.get("source_type").toString(), m);
    live.publish("STATUS", null, d.get("source_type").toString(), overview());
  }

  public long open(
      Map<String, Object> d,
      String category,
      Instant time,
      Map<String, Object> config,
      Double peak) {
    long alert =
        db.insert(
            "alerts",
            map(
                "section_id",
                1,
                "device_id",
                d.get("id"),
                "source_type",
                d.get("source_type"),
                "boot_id",
                d.get("active_boot_id"),
                "category",
                category,
                "condition_state",
                "ACTIVE",
                "started_at",
                time,
                "config_id",
                config == null ? null : config.get("id"),
                "peak_difference_lpm",
                peak));
    queue(alert, "OPENED");
    live.publish("ALERT", Long.toString(alert), text(d, "source_type"), alert(alert));
    return alert;
  }

  private void recover(long alert, Instant end) {
    db.update(
        "UPDATE alerts SET condition_state='RECOVERED',recovered_at=?,quality_unknown=FALSE WHERE"
            + " id=?",
        Timestamp.from(end),
        alert);
    queue(alert, "RECOVERED");
    var a = alert(alert);
    live.publish("ALERT", Long.toString(alert), text(a, "sourceType"), a);
  }

  private void queue(long alert, String type) {
    if (bool(db.one("SELECT * FROM notification_settings WHERE id=1"), "enabled"))
      db.insert(
          "notification_jobs",
          map(
              "alert_id",
              alert,
              "event_type",
              type,
              "channel",
              "TELEGRAM",
              "status",
              "PENDING",
              "next_attempt_at",
              Instant.now()));
  }

  public Map<String, Object> alert(long id) {
    return alertDto(
        db.one(
            "SELECT a.*,d.public_device_id FROM alerts a JOIN devices d ON a.device_id=d.id WHERE"
                + " a.id=?",
            id));
  }

  public Map<String, Object> alertDto(Map<String, Object> r) {
    String publicId =
        r.containsKey("public_device_id")
            ? text(r, "public_device_id")
            : text(
                db.one("SELECT public_device_id FROM devices WHERE id=?", r.get("device_id")),
                "public_device_id");
    var job =
        db.optional(
            "SELECT status FROM notification_jobs WHERE alert_id=? ORDER BY id DESC LIMIT 1",
            r.get("id"));
    return map(
        "id",
        Db.sid(r, "id"),
        "sectionId",
        Db.sid(r, "section_id"),
        "deviceId",
        publicId,
        "sourceType",
        r.get("source_type"),
        "category",
        r.get("category"),
        "conditionState",
        r.get("condition_state"),
        "qualityUnknown",
        bool(r, "quality_unknown"),
        "startedAt",
        time(Db.time(r, "started_at")),
        "recoveredAt",
        time(Db.time(r, "recovered_at")),
        "configId",
        Db.sid(r, "config_id"),
        "peakDifferenceLpm",
        r.get("peak_difference_lpm"),
        "acknowledgedBy",
        Db.sid(r, "acknowledged_by"),
        "acknowledgedAt",
        time(Db.time(r, "acknowledged_at")),
        "notificationStatus",
        job == null ? "NOT_QUEUED" : job.get("status"));
  }

  @Transactional
  public Map<String, Object> acknowledge(long alert, long actor) {
    registry.lock(1);
    var r = db.one("SELECT * FROM alerts WHERE id=? AND section_id=1 FOR UPDATE", alert);
    if (r.get("acknowledged_at") == null) {
      db.update(
          "UPDATE alerts SET acknowledged_by=?,acknowledged_at=? WHERE id=?",
          actor,
          Timestamp.from(Instant.now()),
          alert);
      db.audit(actor, "ALERT_ACKNOWLEDGED", "ALERT", Long.toString(alert));
    }
    return alert(alert);
  }

  @EventListener
  public void sourceChanged(Registry.SourceChanged event) {
    var snapshot = overview();
    if (snapshot.get("sourceType") != null) {
      live.publish("STATUS", null, text(snapshot, "sourceType"), snapshot);
    }
  }

  public Map<String, Object> overview() {
    var section = registry.section(1);
    var row = db.one("SELECT * FROM monitoring_states WHERE section_id=1");
    var s = db.object(text(row, "state_json"));
    var d =
        section.get("active_device_id") == null
            ? null
            : db.one("SELECT * FROM devices WHERE id=?", section.get("active_device_id"));
    String connectivity =
        s.get("lastEligibleAt") == null
            ? "NO_DATA"
            : Instant.now().toEpochMilli() - instant(text(s, "lastEligibleAt")).toEpochMilli()
                    >= ((Number) s.getOrDefault("staleMs", 10000)).longValue()
                ? "OFFLINE"
                : "ONLINE";
    return map(
        "sectionId",
        "1",
        "eventId",
        section.get("commit_event_sequence").toString(),
        "deviceId",
        d == null ? null : d.get("public_device_id"),
        "sourceType",
        d == null ? null : d.get("source_type"),
        "latestMeasurement",
        s.get("latestMeasurement"),
        "connectivity",
        connectivity,
        "quality",
        s.getOrDefault("quality", List.of("TIMING_UNCERTAIN")),
        "detectionState",
        s.getOrDefault("detectionState", "STABILISING"),
        "activeAlertId",
        Db.sid(row, "active_alert_id"),
        "lastAcquisitionAt",
        s.get("lastAcquisitionAt"),
        "lastReceivedAt",
        d == null ? null : time(Db.time(d, "last_received_at")));
  }

  @Scheduled(fixedDelay = 1000)
  @Transactional
  public void offline() {
    registry.lock(1);
    var section = registry.section(1);
    if (section.get("active_device_id") == null) return;
    var row = db.one("SELECT * FROM monitoring_states WHERE section_id=1 FOR UPDATE");
    var s = db.object(text(row, "state_json"));
    if (s.get("lastEligibleAt") == null
        || Instant.now().toEpochMilli() - instant(text(s, "lastEligibleAt")).toEpochMilli()
            < ((Number) s.getOrDefault("staleMs", 10000)).longValue()) return;
    if (!"QUALITY_UNKNOWN".equals(s.get("detectionState"))) {
      clear(s);
      db.update("UPDATE monitoring_states SET state_json=? WHERE section_id=1", db.json(s));
      if (row.get("active_alert_id") != null)
        db.update("UPDATE alerts SET quality_unknown=TRUE WHERE id=?", row.get("active_alert_id"));
    }
    if (row.get("offline_alert_id") == null) {
      var d = db.one("SELECT * FROM devices WHERE id=?", section.get("active_device_id"));
      long alert = open(d, "DEVICE_OFFLINE", Instant.now(), registry.atConfig(Instant.now()), null);
      db.update("UPDATE monitoring_states SET offline_alert_id=? WHERE section_id=1", alert);
      live.publish("STATUS", null, text(d, "source_type"), overview());
    }
  }
}
