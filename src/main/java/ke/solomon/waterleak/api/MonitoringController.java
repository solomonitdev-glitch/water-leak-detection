package ke.solomon.waterleak.api;

import static ke.solomon.waterleak.api.Values.*;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.*;
import ke.solomon.waterleak.devices.Registry;
import ke.solomon.waterleak.monitoring.Monitor;
import ke.solomon.waterleak.reports.Reports;
import ke.solomon.waterleak.security.Accounts;
import ke.solomon.waterleak.storage.Db;
import ke.solomon.waterleak.telemetry.Telemetry;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MonitoringController {
  private final Db db;
  private final Registry registry;
  private final Telemetry telemetry;
  private final Monitor monitor;
  private final Reports reports;
  private final Contracts contracts;
  private final Accounts accounts;

  public MonitoringController(
      Db d, Registry r, Telemetry t, Monitor m, Reports p, Contracts c, Accounts a) {
    db = d;
    registry = r;
    telemetry = t;
    monitor = m;
    reports = p;
    contracts = c;
    accounts = a;
  }

  private long actor(Principal p) {
    return number(accounts.enabled(p.getName()), "id");
  }

  @PostMapping("/telemetry/batches")
  Object ingest(@RequestBody Map<String, Object> b, HttpServletRequest request) {
    contracts.check("TelemetryBatch", b);
    return telemetry.accept(b, request.getHeader("Authorization").substring(7));
  }

  @GetMapping("/pipeline-sections")
  Object sections() {
    var s = registry.section(1);
    return List.of(
        map(
            "id",
            "1",
            "name",
            s.get("name"),
            "description",
            s.get("description"),
            "activeDeviceId",
            Db.sid(s, "active_device_id")));
  }

  @PutMapping("/pipeline-sections/{id}/active-source")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void activate(@PathVariable String id, @RequestBody Map<String, Object> b, Principal p) {
    contracts.check("SourceActivation", b);
    registry.activate(id(id), text(b, "deviceId"), actor(p));
  }

  @GetMapping("/pipeline-sections/{id}/overview")
  @Transactional(readOnly = true)
  Object overview(@PathVariable String id) {
    registry.section(id(id));
    return monitor.overview();
  }

  @GetMapping("/pipeline-sections/{id}/readings")
  Object readings(
      @PathVariable String id,
      @RequestParam String from,
      @RequestParam String to,
      @RequestParam String deviceId,
      @RequestParam String sourceType,
      @RequestParam(defaultValue = "60") int bucketSeconds,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size,
      @RequestParam(defaultValue = "buckets") String mode) {
    return reports.readings(
        reports.range(id, deviceId, sourceType, from, to), bucketSeconds, page, size, mode);
  }

  @GetMapping("/reports/volume")
  Object volume(
      @RequestParam String sectionId,
      @RequestParam String deviceId,
      @RequestParam String sourceType,
      @RequestParam String from,
      @RequestParam String to) {
    return reports.volume(reports.range(sectionId, deviceId, sourceType, from, to));
  }

  @GetMapping(value = "/reports/export", produces = "text/csv")
  ResponseEntity<String> export(
      @RequestParam String sectionId,
      @RequestParam String deviceId,
      @RequestParam String sourceType,
      @RequestParam String from,
      @RequestParam String to) {
    return ResponseEntity.ok()
        .header("Content-Disposition", "attachment; filename=water-volume.csv")
        .body(reports.export(reports.range(sectionId, deviceId, sourceType, from, to)));
  }

  @GetMapping("/alerts")
  Object alerts(
      @RequestParam String sectionId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size,
      @RequestParam(required = false) String conditionState,
      @RequestParam(required = false) String sourceType) {
    registry.section(id(sectionId));
    Pages.check(page, size);
    String where = " WHERE section_id=1";
    var args = new ArrayList<Object>();
    if (conditionState != null) {
      if (!List.of("ACTIVE", "RECOVERED").contains(conditionState))
        throw new ApiException(400, "Invalid condition");
      where += " AND condition_state=?";
      args.add(conditionState);
    }
    if (sourceType != null) {
      if (!List.of("SIMULATOR", "PHYSICAL").contains(sourceType))
        throw new ApiException(400, "Invalid source");
      where += " AND source_type=?";
      args.add(sourceType);
    }
    long count = db.count("SELECT COUNT(*) FROM alerts" + where, args.toArray());
    args.add(size);
    args.add((long) page * size);
    return map(
        "items",
        db
            .rows(
                "SELECT * FROM alerts"
                    + where
                    + " ORDER BY started_at DESC,id DESC LIMIT ? OFFSET ?",
                args.toArray())
            .stream()
            .map(monitor::alertDto)
            .toList(),
        "page",
        page,
        "size",
        size,
        "totalElements",
        count);
  }

  @GetMapping("/alerts/{id}")
  Object alert(@PathVariable String id) {
    return monitor.alert(id(id));
  }

  @PostMapping("/alerts/{id}/acknowledgement")
  Object acknowledge(@PathVariable String id, Principal p) {
    return monitor.acknowledge(id(id), actor(p));
  }

  @GetMapping("/admin/telemetry-diagnostics")
  Object diagnostics(
      @RequestParam String deviceId,
      @RequestParam String sourceType,
      @RequestParam String from,
      @RequestParam String to,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size) {
    var r = reports.range("1", deviceId, sourceType, from, to);
    Pages.check(page, size);
    String where =
        " FROM telemetry_samples s JOIN measurement_results m ON m.sample_id=s.id WHERE"
            + " s.device_id=? AND s.received_at>=? AND s.received_at<?";
    var a = java.sql.Timestamp.from(r.from());
    var b = java.sql.Timestamp.from(r.to());
    return map(
        "items",
        db
            .rows(
                "SELECT m.result_json" + where + " ORDER BY s.received_at,s.id LIMIT ? OFFSET ?",
                r.device(),
                a,
                b,
                size,
                (long) page * size)
            .stream()
            .map(x -> db.object(text(x, "result_json")))
            .toList(),
        "page",
        page,
        "size",
        size,
        "totalElements",
        db.count("SELECT COUNT(*)" + where, r.device(), a, b));
  }
}
