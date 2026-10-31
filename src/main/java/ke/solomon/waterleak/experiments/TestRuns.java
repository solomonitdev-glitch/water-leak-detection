package ke.solomon.waterleak.experiments;

import static ke.solomon.waterleak.api.Values.*;

import java.security.Principal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import ke.solomon.waterleak.api.*;
import ke.solomon.waterleak.devices.Registry;
import ke.solomon.waterleak.security.Accounts;
import ke.solomon.waterleak.storage.Db;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/test-runs")
public class TestRuns {
  private final Db db;
  private final Registry registry;
  private final Accounts accounts;
  private final Contracts contracts;

  public TestRuns(Db d, Registry r, Accounts a, Contracts c) {
    db = d;
    registry = r;
    accounts = a;
    contracts = c;
  }

  public Map<String, Object> dto(Map<String, Object> r) {
    var d = db.one("SELECT public_device_id FROM devices WHERE id=?", r.get("device_id"));
    return map(
        "id",
        Db.sid(r, "id"),
        "sectionId",
        Db.sid(r, "section_id"),
        "deviceId",
        d.get("public_device_id"),
        "sourceType",
        r.get("source_type"),
        "scenario",
        r.get("scenario"),
        "seed",
        r.get("seed"),
        "startedAt",
        time(Db.time(r, "started_at")),
        "endedAt",
        time(Db.time(r, "ended_at")),
        "actualCollectedLitres",
        r.get("actual_collected_litres"),
        "notes",
        r.get("notes"));
  }

  @GetMapping
  Object list(
      @RequestParam String sectionId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size) {
    registry.section(id(sectionId));
    return Pages.read(db, "(SELECT * FROM test_runs WHERE section_id=1) scoped", page, size, this::dto);
  }

  @GetMapping("/{id}")
  Object get(@PathVariable String id) {
    return dto(db.one("SELECT * FROM test_runs WHERE id=? AND section_id=1", id(id)));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  Object create(@RequestBody Map<String, Object> b, Principal p) {
    contracts.check("TestRunCreate", b);
    registry.lock(id(text(b, "sectionId")));
    var d =
        db.one(
            "SELECT * FROM devices WHERE public_device_id=? AND source_type=? AND section_id=1",
            b.get("deviceId"),
            b.get("sourceType"));
    long actor = number(accounts.enabled(p.getName()), "id");
    long id =
        db.insert(
            "test_runs",
            map(
                "section_id",
                1,
                "device_id",
                d.get("id"),
                "source_type",
                d.get("source_type"),
                "scenario",
                b.get("scenario"),
                "seed",
                b.get("seed"),
                "started_at",
                Instant.now(),
                "notes",
                b.get("notes"),
                "created_by",
                actor));
    db.audit(actor, "TEST_RUN_CREATED", "TEST_RUN", Long.toString(id));
    return dto(db.one("SELECT * FROM test_runs WHERE id=? AND section_id=1", id));
  }

  @PatchMapping("/{id}")
  @Transactional
  Object update(@PathVariable String id, @RequestBody Map<String, Object> b, Principal p) {
    contracts.check("TestRunUpdate", b);
    registry.lock(1);
    var old = db.one("SELECT * FROM test_runs WHERE id=? AND section_id=1 FOR UPDATE", id(id));
    if (b.containsKey("endedAt")) {
      Instant end = instant(text(b, "endedAt"));
      if (old.get("ended_at") != null
          || end.isBefore(Db.time(old, "started_at"))
          || end.isAfter(Instant.now()))
        throw new ApiException(409, "Invalid or already recorded experiment finish");
      db.update("UPDATE test_runs SET ended_at=? WHERE id=?", Timestamp.from(end), id(id));
    }
    if (b.containsKey("actualCollectedLitres")) {
      if ("SIMULATOR".equals(old.get("source_type")) && b.get("actualCollectedLitres") != null)
        throw new ApiException(400, "Simulator runs cannot claim physically collected volume");
      db.update(
          "UPDATE test_runs SET actual_collected_litres=? WHERE id=?",
          b.get("actualCollectedLitres"),
          id(id));
    }
    db.update("UPDATE test_runs SET notes=? WHERE id=?", b.get("notes"), id(id));
    db.audit(number(accounts.enabled(p.getName()), "id"), "TEST_RUN_UPDATED", "TEST_RUN", id);
    return get(id);
  }
}
