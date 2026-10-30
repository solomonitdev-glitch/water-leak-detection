package ke.solomon.waterleak.devices;

import static ke.solomon.waterleak.api.Values.*;

import java.security.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import ke.solomon.waterleak.api.*;
import ke.solomon.waterleak.storage.Db;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Registry {
  public record SourceChanged() {}
  private final Db db;
  private final org.springframework.context.ApplicationEventPublisher events;

  public Registry(Db db, org.springframework.context.ApplicationEventPublisher events) {
    this.db = db;
    this.events = events;
  }

  public static String hash(String secret) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private String secret() {
    byte[] b = new byte[32];
    new SecureRandom().nextBytes(b);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
  }

  public Map<String, Object> authenticate(String key) {
    if (key == null || key.length() < 40 || key.length() > 100)
      throw new ApiException(401, "Device credential required");
    var row =
        db.optional("SELECT * FROM devices WHERE credential_hash=? AND enabled=TRUE AND section_id=1", hash(key));
    if (row == null) throw new ApiException(401, "Invalid device credential");
    return row;
  }

  public Map<String, Object> section(long id) {
    if (id != 1) throw new ApiException(404, "Section not found");
    return db.one("SELECT * FROM pipeline_sections WHERE id=?", id);
  }

  public Map<String, Object> lock(long id) {
    section(id);
    return db.one("SELECT * FROM pipeline_sections WHERE id=? FOR UPDATE", id);
  }

  public Map<String, Object> device(long id) {
    return deviceDto(db.one("SELECT * FROM devices WHERE id=? AND section_id=1", id));
  }

  public Map<String, Object> deviceDto(Map<String, Object> r) {
    var sensors = db.rows("SELECT id,position FROM sensors WHERE device_id=?", r.get("id"));
    Object inlet = null, outlet = null;
    for (var s : sensors) {
      if ("INLET".equals(s.get("position"))) inlet = Db.sid(s, "id");
      else outlet = Db.sid(s, "id");
    }
    return map(
        "id",
        Db.sid(r, "id"),
        "deviceId",
        r.get("public_device_id"),
        "sectionId",
        Db.sid(r, "section_id"),
        "sourceType",
        r.get("source_type"),
        "enabled",
        bool(r, "enabled"),
        "timeSourceValidated",
        bool(r, "time_source_validated"),
        "inletSensorId",
        inlet,
        "outletSensorId",
        outlet);
  }

  @Transactional
  public Map<String, Object> create(Map<String, Object> b, long actor) {
    lock(id(text(b, "sectionId")));
    String key = secret();
    long did =
        db.insert(
            "devices",
            map(
                "public_device_id",
                b.get("deviceId"),
                "section_id",
                id(text(b, "sectionId")),
                "source_type",
                b.get("sourceType"),
                "credential_hash",
                hash(key),
                "enabled",
                true,
                "time_source_validated",
                b.get("timeSourceValidated")));
    for (String pos : List.of("INLET", "OUTLET"))
      db.insert(
          "sensors",
          map(
              "device_id",
              did,
              "position",
              pos,
              "model",
              b.get(pos.equals("INLET") ? "inletModel" : "outletModel")));
    db.audit(actor, "DEVICE_CREATED", "DEVICE", Long.toString(did));
    return map("device", device(did), "deviceSecret", key);
  }

  @Transactional
  public Map<String, Object> change(long did, Map<String, Object> b, long actor) {
    lock(1);
    device(did);
    db.update(
        "UPDATE devices SET enabled=?,time_source_validated=? WHERE id=?",
        b.get("enabled"),
        b.get("timeSourceValidated"),
        did);
    db.update("UPDATE monitoring_states SET state_json='{}' WHERE section_id=1");
    db.update("UPDATE alerts SET quality_unknown=TRUE WHERE condition_state='ACTIVE'");
    db.audit(actor, "DEVICE_UPDATED", "DEVICE", Long.toString(did));
    events.publishEvent(new SourceChanged());
    return device(did);
  }

  @Transactional
  public Map<String, Object> rotate(long did, long actor) {
    lock(1);
    device(did);
    String key = secret();
    db.update("UPDATE devices SET credential_hash=? WHERE id=?", hash(key), did);
    db.audit(actor, "DEVICE_KEY_ROTATED", "DEVICE", Long.toString(did));
    return map("device", device(did), "deviceSecret", key);
  }

  @Transactional
  public void activate(long section, String publicId, long actor) {
    lock(section);
    var d =
        db.one(
            "SELECT * FROM devices WHERE public_device_id=? AND section_id=? AND enabled=TRUE",
            publicId,
            section);
    var old = db.one("SELECT * FROM monitoring_states WHERE section_id=? FOR UPDATE", section);
    for (String col : List.of("active_alert_id", "offline_alert_id"))
      if (old.get(col) != null)
        db.update("UPDATE alerts SET quality_unknown=TRUE WHERE id=?", old.get(col));
    db.update("UPDATE pipeline_sections SET active_device_id=? WHERE id=?", d.get("id"), section);
    db.update(
        "UPDATE monitoring_states SET"
            + " device_id=?,active_alert_id=NULL,offline_alert_id=NULL,state_json='{}' WHERE"
            + " section_id=?",
        d.get("id"),
        section);
    db.audit(actor, "SOURCE_ACTIVATED", "DEVICE", Db.sid(d, "id"));
    events.publishEvent(new SourceChanged());
  }

  @Transactional
  public Map<String, Object> calibrate(Map<String, Object> b, long actor) {
    lock(1);
    long sensor = id(text(b, "sensorId"));
    db.one("SELECT s.* FROM sensors s JOIN devices d ON s.device_id=d.id WHERE s.id=? AND d.section_id=1", sensor);
    Instant effective = future(text(b, "effectiveFrom"));
    long version =
        db.count("SELECT COALESCE(MAX(version),0)+1 FROM calibrations WHERE sensor_id=?", sensor);
    long cid =
        db.insert(
            "calibrations",
            map(
                "sensor_id",
                sensor,
                "version",
                version,
                "pulses_per_litre",
                b.get("pulsesPerLitre"),
                "effective_from",
                effective,
                "synthetic",
                b.get("synthetic"),
                "created_by",
                actor,
                "notes",
                b.get("notes")));
    db.audit(actor, "CALIBRATION_APPENDED", "CALIBRATION", Long.toString(cid));
    return calibration(db.one("SELECT * FROM calibrations WHERE id=?", cid));
  }

  @Transactional
  public Map<String, Object> configure(Map<String, Object> b, long actor) {
    long section = id(text(b, "sectionId"));
    lock(section);
    Instant effective = future(text(b, "effectiveFrom"));
    long version =
        db.count(
            "SELECT COALESCE(MAX(version),0)+1 FROM detection_configs WHERE section_id=?", section);
    var f =
        map(
            "section_id",
            section,
            "version",
            version,
            "effective_from",
            effective,
            "created_by",
            actor,
            "synthetic",
            b.get("synthetic"));
    for (String k :
        List.of(
            "absoluteLpm",
            "relativeFraction",
            "windowMs",
            "stabilisationMs",
            "triggerMs",
            "recoveryMs",
            "staleMs",
            "clearingRatio",
            "minValidLpm")) f.put(snake(k), b.get(k));
    long cid = db.insert("detection_configs", f);
    db.audit(actor, "CONFIG_APPENDED", "CONFIG", Long.toString(cid));
    return config(db.one("SELECT * FROM detection_configs WHERE id=?", cid));
  }

  private Instant future(String value) {
    Instant t = instant(value);
    if (t.isBefore(Instant.now()))
      throw new ApiException(
          400, "effectiveFrom must be in the future at commit; allow time for the request");
    return t;
  }

  private String snake(String s) {
    return s.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
  }

  public Map<String, Object> calibration(Map<String, Object> r) {
    return map(
        "id",
        Db.sid(r, "id"),
        "sensorId",
        Db.sid(r, "sensor_id"),
        "version",
        r.get("version"),
        "pulsesPerLitre",
        r.get("pulses_per_litre"),
        "effectiveFrom",
        time(Db.time(r, "effective_from")),
        "synthetic",
        bool(r, "synthetic"),
        "createdBy",
        Db.sid(r, "created_by"),
        "notes",
        r.get("notes"));
  }

  public Map<String, Object> config(Map<String, Object> r) {
    var b =
        map(
            "id",
            Db.sid(r, "id"),
            "sectionId",
            Db.sid(r, "section_id"),
            "version",
            r.get("version"),
            "effectiveFrom",
            time(Db.time(r, "effective_from")),
            "synthetic",
            bool(r, "synthetic"),
            "createdBy",
            Db.sid(r, "created_by"));
    for (String k :
        List.of(
            "absoluteLpm",
            "relativeFraction",
            "windowMs",
            "stabilisationMs",
            "triggerMs",
            "recoveryMs",
            "staleMs",
            "clearingRatio",
            "minValidLpm")) b.put(k, r.get(snake(k)));
    return b;
  }

  public Map<String, Object> atCalibration(long device, String position, Instant t) {
    return db.optional(
        "SELECT c.* FROM calibrations c JOIN sensors s ON c.sensor_id=s.id WHERE s.device_id=? AND"
            + " s.position=? AND c.effective_from<=? ORDER BY c.effective_from DESC LIMIT 1",
        device,
        position,
        Timestamp.from(t));
  }

  public Map<String, Object> atConfig(Instant t) {
    return db.optional(
        "SELECT * FROM detection_configs WHERE section_id=1 AND effective_from<=? ORDER BY"
            + " effective_from DESC LIMIT 1",
        Timestamp.from(t));
  }
}
