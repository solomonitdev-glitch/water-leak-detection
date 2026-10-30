package ke.solomon.waterleak.telemetry;

import static ke.solomon.waterleak.api.Values.*;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import ke.solomon.waterleak.api.*;
import ke.solomon.waterleak.devices.Registry;
import ke.solomon.waterleak.monitoring.Monitor;
import ke.solomon.waterleak.storage.Db;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@SuppressWarnings("unchecked")
public class Telemetry {
  private final Db db;
  private final Registry registry;
  private final Monitor monitor;

  public Telemetry(Db d, Registry r, Monitor m) {
    db = d;
    registry = r;
    monitor = m;
  }

  @Transactional
  public Map<String, Object> accept(Map<String, Object> b, String secret) {
    Instant received = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
    var section = registry.lock(1);
    var device = registry.authenticate(secret);
    long did = number(device, "id");
    if (!Objects.equals(b.get("deviceId"), device.get("public_device_id"))
        || !Objects.equals(b.get("sourceType"), device.get("source_type")))
      throw new ApiException(403, "Credential and registered source must match");
    String boot = text(b, "bootId").toLowerCase(Locale.ROOT), mode = text(b, "deliveryMode");
    var samples = (List<Map<String, Object>>) b.get("samples");
    long previous = -1;
    int accepted = 0, duplicates = 0, historical = 0, uncertain = 0;
    for (var raw : samples) {
      long seq = number(raw, "sequence"),
          start = number(raw, "intervalStartMs"),
          end = number(raw, "intervalEndMs");
      if (seq < previous) throw new ApiException(400, "Samples must be sequence sorted");
      previous = seq;
      if (end <= start
          || end - start > 60000
          || number(raw, "inletEndCount") < number(raw, "inletStartCount")
          || number(raw, "outletEndCount") < number(raw, "outletStartCount"))
        throw new ApiException(400, "Invalid interval or counters");
      var sample = new LinkedHashMap<>(raw);
      sample.putIfAbsent("deviceTime", null);
      sample.putIfAbsent("clockUncertaintyMs", null);
      var canonical =
          map(
              "schemaVersion",
              1,
              "deviceId",
              b.get("deviceId"),
              "bootId",
              boot,
              "sourceType",
              b.get("sourceType"),
              "deliveryMode",
              mode,
              "sample",
              sample);
      var existing =
          db.optional(
              "SELECT canonical_payload FROM telemetry_samples WHERE device_id=? AND boot_id=? AND"
                  + " sequence_number=?",
              did,
              boot,
              seq);
      if (existing != null) {
        if (!db.object(text(existing, "canonical_payload")).equals(canonical))
          throw new ApiException(409, "Sequence already has a different payload");
        duplicates++;
        continue;
      }
      var bootRow =
          db.optional(
              "SELECT * FROM device_boots WHERE device_id=? AND boot_id=? FOR UPDATE", did, boot);
      if (bootRow == null) {
        db.insert(
            "device_boots", map("device_id", did, "boot_id", boot, "first_received_at", received));
        bootRow = db.one("SELECT * FROM device_boots WHERE device_id=? AND boot_id=?", did, boot);
      }
      var before =
          db.optional(
              "SELECT * FROM telemetry_samples WHERE device_id=? AND boot_id=? AND"
                  + " sequence_number<? ORDER BY sequence_number DESC LIMIT 1",
              did,
              boot,
              seq);
      var after =
          db.optional(
              "SELECT * FROM telemetry_samples WHERE device_id=? AND boot_id=? AND"
                  + " sequence_number>? ORDER BY sequence_number LIMIT 1",
              did,
              boot,
              seq);
      neighbour(before, sample, true);
      neighbour(after, sample, false);
      Long uncertainty =
          sample.get("clockUncertaintyMs") == null ? null : number(sample, "clockUncertaintyMs");
      Instant acquisition =
          sample.get("deviceTime") == null ? null : instant(text(sample, "deviceTime"));
      boolean trusted =
          bool(device, "time_source_validated")
              && bool(sample, "clockSynchronized")
              && acquisition != null
              && uncertainty != null
              && uncertainty <= 1000
              && !acquisition.plusMillis(uncertainty).isAfter(received);
      if (trusted)
        trusted =
            clockConsistent(before, sample, acquisition, uncertainty)
                && clockConsistent(after, sample, acquisition, uncertainty);
      if (trusted && db.count("SELECT COUNT(*) FROM telemetry_samples WHERE device_id=? AND acquisition_start<? AND acquisition_end>?",did,Timestamp.from(acquisition),Timestamp.from(acquisition.minusMillis(end-start)))>0) {
        trusted=false; // Never give overlapping acquisition intervals authoritative report placement.
      }
      boolean old =
          mode.equals("BACKLOG")
              || !Objects.equals(section.get("active_device_id"), device.get("id"))
              || bool(bootRow, "retired")
              || (trusted
                  && acquisition.minusMillis(uncertainty).isBefore(received.minusMillis(10000)))
              || (bootRow.get("live_sequence") != null && seq <= number(bootRow, "live_sequence"));
      String classification = !trusted ? "UNCERTAIN" : old ? "HISTORICAL" : "LIVE";
      if (classification.equals("LIVE") && !Objects.equals(boot, device.get("active_boot_id"))) {
        db.update(
            "UPDATE device_boots SET retired=TRUE WHERE device_id=? AND boot_id<>?", did, boot);
        db.update("UPDATE devices SET active_boot_id=? WHERE id=?", boot, did);
        device.put("active_boot_id", boot);
      }
      Instant acquiredStart = trusted ? acquisition.minusMillis(end - start) : null;
      Instant versionTime = trusted ? acquiredStart : received;
      var inlet = registry.atCalibration(did, "INLET", versionTime);
      var outlet = registry.atCalibration(did, "OUTLET", versionTime);
      var config = registry.atConfig(versionTime);
      var quality = new ArrayList<String>();
      if (!trusted) quality.add("TIMING_UNCERTAIN");
      boolean gap = before != null && number(before, "sequence_number") + 1 != seq;
      if (gap) quality.add("GAP");
      Double iv = null, ov = null, iq = null, oq = null;
      if (inlet == null || outlet == null || config == null) quality.add("UNCALIBRATED");
      else {
        try {
          var i =
              PulseMath.channel(
                  number(sample, "inletStartCount"),
                  number(sample, "inletEndCount"),
                  end - start,
                  decimal(inlet, "pulses_per_litre"));
          var o =
              PulseMath.channel(
                  number(sample, "outletStartCount"),
                  number(sample, "outletEndCount"),
                  end - start,
                  decimal(outlet, "pulses_per_litre"));
          iv = i.litres();
          ov = o.litres();
          iq = i.lpm();
          oq = o.lpm();
          if (iq < decimal(config, "min_valid_lpm") || oq < decimal(config, "min_valid_lpm"))
            quality.add("BELOW_VALIDATED_RANGE");
        } catch (IllegalArgumentException e) {
          quality.add("SENSOR_SUSPECT");
        }
        if (trusted) {
          var ie = registry.atCalibration(did, "INLET", acquisition.minusMillis(1));
          var oe = registry.atCalibration(did, "OUTLET", acquisition.minusMillis(1));
          var ce = registry.atConfig(acquisition.minusMillis(1));
          if (!same(inlet, ie) || !same(outlet, oe) || !same(config, ce))
            quality.add("CONFIG_BOUNDARY");
        }
        if ("PHYSICAL".equals(device.get("source_type"))
            && (bool(inlet, "synthetic") || bool(outlet, "synthetic") || bool(config, "synthetic")))
          quality.add("UNCALIBRATED");
      }
      boolean valid = quality.stream().allMatch(q -> q.equals("GAP"));
      if (quality.isEmpty()) quality.add("VALID");
      long sid =
          db.insert(
              "telemetry_samples",
              map(
                  "device_id",
                  did,
                  "boot_id",
                  boot,
                  "sequence_number",
                  seq,
                  "interval_start_ms",
                  start,
                  "interval_end_ms",
                  end,
                  "inlet_start_count",
                  sample.get("inletStartCount"),
                  "inlet_end_count",
                  sample.get("inletEndCount"),
                  "outlet_start_count",
                  sample.get("outletStartCount"),
                  "outlet_end_count",
                  sample.get("outletEndCount"),
                  "device_time",
                  acquisition,
                  "uncertainty_ms",
                  uncertainty,
                  "clock_synchronized",
                  sample.get("clockSynchronized"),
                  "received_at",
                  received,
                  "classification",
                  classification,
                  "delivery_mode",
                  mode,
                  "acquisition_start",
                  acquiredStart,
                  "acquisition_end",
                  trusted ? acquisition : null,
                  "canonical_payload",
                  db.json(canonical),
                  "raw_interval",
                  db.json(sample)));
      var result =
          map(
              "sampleId",
              Long.toString(sid),
              "deviceId",
              b.get("deviceId"),
              "sourceType",
              b.get("sourceType"),
              "bootId",
              boot,
              "sequence",
              seq,
              "rawInterval",
              sample,
              "deliveryMode",
              mode,
              "acquisitionStart",
              time(acquiredStart),
              "acquisitionEnd",
              trusted ? time(acquisition) : null,
              "receivedAt",
              time(received),
              "classification",
              classification,
              "quality",
              quality,
              "inletLitres",
              iv,
              "outletLitres",
              ov,
              "signedDifferenceLitres",
              iv == null || ov == null ? null : iv - ov,
              "inletLpm",
              iq,
              "outletLpm",
              oq,
              "inletCalibrationId",
              inlet == null ? null : Db.sid(inlet, "id"),
              "outletCalibrationId",
              outlet == null ? null : Db.sid(outlet, "id"),
              "detectionConfigId",
              config == null ? null : Db.sid(config, "id"),
              "provisional",
              !trusted);
      db.insert(
          "measurement_results",
          map(
              "sample_id",
              sid,
              "inlet_calibration_id",
              inlet == null ? null : inlet.get("id"),
              "outlet_calibration_id",
              outlet == null ? null : outlet.get("id"),
              "config_id",
              config == null ? null : config.get("id"),
              "inlet_litres",
              iv,
              "outlet_litres",
              ov,
              "inlet_lpm",
              iq,
              "outlet_lpm",
              oq,
              "report_valid",
              valid && trusted,
              "result_json",
              db.json(result)));
      if (classification.equals("LIVE")) {
        db.update("UPDATE devices SET last_received_at=? WHERE id=?",Timestamp.from(received),did);
        db.update(
            "UPDATE device_boots SET live_sequence=?,live_end_ms=? WHERE device_id=? AND boot_id=?",
            seq,
            end,
            did,
            boot);
        monitor.sample(device, result, config, valid && !gap);
      }
      accepted++;
      if (classification.equals("HISTORICAL")) historical++;
      if (classification.equals("UNCERTAIN")) uncertain++;
    }
    if (accepted > 0)
      db.update("UPDATE devices SET last_received_at=? WHERE id=?", Timestamp.from(received), did);
    Long last =
        db.jdbc()
            .queryForObject(
                "SELECT MAX(sequence_number) FROM telemetry_samples WHERE device_id=? AND"
                    + " boot_id=?",
                Long.class,
                did,
                boot);
    return map(
        "acceptedCount",
        accepted,
        "duplicateCount",
        duplicates,
        "historicalCount",
        historical,
        "uncertainCount",
        uncertain,
        "lastAcceptedSequence",
        last,
        "requestId",
        UUID.randomUUID().toString());
  }

  private boolean same(Map<String, Object> a, Map<String, Object> b) {
    return a != null && b != null && Objects.equals(a.get("id"), b.get("id"));
  }

  private void neighbour(Map<String, Object> row, Map<String, Object> s, boolean before) {
    if (row == null) return;
    long oldSeq = number(row, "sequence_number"), seq = number(s, "sequence");
    boolean adjacent = Math.abs(oldSeq - seq) == 1;
    long leftEnd = before ? number(row, "interval_end_ms") : number(s, "intervalEndMs"),
        rightStart = before ? number(s, "intervalStartMs") : number(row, "interval_start_ms");
    if (leftEnd > rightStart || (adjacent && leftEnd != rightStart))
      throw new ApiException(409, "Intervals overlap or break adjacent continuity");
    for (String position : List.of("inlet", "outlet")) {
      long left = before ? number(row, position + "_end_count") : number(s, position + "EndCount");
      long right =
          before ? number(s, position + "StartCount") : number(row, position + "_start_count");
      if (left > right || (adjacent && left != right))
        throw new ApiException(409, "Counters conflict with neighbouring interval");
    }
  }

  private boolean clockConsistent(
      Map<String, Object> r, Map<String, Object> s, Instant end, long uncertainty) {
    if (r == null || Db.time(r, "acquisition_end") == null) return true;
    long wall = Duration.between(Db.time(r, "acquisition_end"), end).toMillis();
    long uptime = number(s, "intervalEndMs") - number(r, "interval_end_ms");
    return Math.abs(wall - uptime) <= uncertainty + number(r, "uncertainty_ms");
  }
}
