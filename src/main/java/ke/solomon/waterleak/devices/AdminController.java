package ke.solomon.waterleak.devices;

import static ke.solomon.waterleak.api.Values.*;

import java.security.Principal;
import java.util.*;
import ke.solomon.waterleak.api.*;
import ke.solomon.waterleak.security.Accounts;
import ke.solomon.waterleak.storage.Db;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
  private final Db db;
  private final Accounts accounts;
  private final Registry registry;
  private final Contracts contracts;

  public AdminController(Db d, Accounts a, Registry r, Contracts c) {
    db = d;
    accounts = a;
    registry = r;
    contracts = c;
  }

  private long actor(Principal p) {
    return number(accounts.enabled(p.getName()), "id");
  }

  @GetMapping("/users")
  Object users(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
    return Pages.read(db, "users", page, size, accounts::publicUser);
  }

  @PostMapping("/users")
  @ResponseStatus(HttpStatus.CREATED)
  Object createUser(@RequestBody Map<String, Object> b, Principal p) {
    return accounts.create(contracts.check("UserCreate", b), actor(p));
  }

  @PatchMapping("/users/{id}")
  Object user(@PathVariable String id, @RequestBody Map<String, Object> b, Principal p) {
    return accounts.change(id(id), contracts.check("UserUpdate", b), actor(p));
  }

  @GetMapping("/devices")
  Object devices(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
    return Pages.read(db, "devices", page, size, registry::deviceDto);
  }

  @PostMapping("/devices")
  @ResponseStatus(HttpStatus.CREATED)
  Object createDevice(@RequestBody Map<String, Object> b, Principal p) {
    return registry.create(contracts.check("DeviceCreate", b), actor(p));
  }

  @PatchMapping("/devices/{id}")
  Object device(@PathVariable String id, @RequestBody Map<String, Object> b, Principal p) {
    return registry.change(id(id), contracts.check("DeviceUpdate", b), actor(p));
  }

  @PostMapping("/devices/{id}/credential")
  Object credential(@PathVariable String id, Principal p) {
    return registry.rotate(id(id), actor(p));
  }

  @GetMapping("/calibrations")
  Object calibrations(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
    return Pages.read(db, "calibrations", page, size, registry::calibration);
  }

  @PostMapping("/calibrations")
  @ResponseStatus(HttpStatus.CREATED)
  Object calibrate(@RequestBody Map<String, Object> b, Principal p) {
    return registry.calibrate(contracts.check("CalibrationCreate", b), actor(p));
  }

  @GetMapping("/detection-configs")
  Object configs(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
    return Pages.read(db, "detection_configs", page, size, registry::config);
  }

  @PostMapping("/detection-configs")
  @ResponseStatus(HttpStatus.CREATED)
  Object configure(@RequestBody Map<String, Object> b, Principal p) {
    return registry.configure(contracts.check("DetectionConfigCreate", b), actor(p));
  }

  @GetMapping("/audit")
  Object audit(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
    return Pages.read(
        db,
        "audit_logs",
        page,
        size,
        r ->
            map(
                "id",
                Db.sid(r, "id"),
                "actorId",
                Db.sid(r, "actor_id"),
                "action",
                r.get("action"),
                "targetType",
                r.get("target_type"),
                "targetId",
                r.get("target_id"),
                "changedAt",
                time(Db.time(r, "changed_at")),
                "safeSummary",
                r.get("safe_summary")));
  }
}
