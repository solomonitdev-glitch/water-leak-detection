package ke.solomon.waterleak.reports;

import static ke.solomon.waterleak.api.Values.*;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import ke.solomon.waterleak.api.*;
import ke.solomon.waterleak.devices.Registry;
import ke.solomon.waterleak.storage.Db;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Reports {
  private final Db db;
  private final Registry registry;

  public Reports(Db d, Registry r) {
    db = d;
    registry = r;
  }

  public record Range(long device, String publicId, String source, Instant from, Instant to) {}

  public Range range(String section, String device, String source, String from, String to) {
    registry.section(id(section));
    var d =
        db.one(
            "SELECT * FROM devices WHERE public_device_id=? AND section_id=1 AND source_type=?",
            device,
            source);
    Instant a = instant(from), b = instant(to);
    if (!a.isBefore(b) || Duration.between(a, b).toMillis() > 31L * 86400000)
      throw new ApiException(400, "Range must be positive and at most 31 days");
    return new Range(number(d, "id"), device, source, a, b);
  }

  private ReportWindow accumulate(Range r) {
    var w = new ReportWindow(r.from.toEpochMilli(), r.to.toEpochMilli());
    String sql =
        "SELECT"
            + " s.acquisition_start,s.acquisition_end,m.report_valid,m.inlet_litres,m.outlet_litres,m.inlet_lpm,m.outlet_lpm"
            + " FROM telemetry_samples s JOIN measurement_results m ON s.id=m.sample_id WHERE"
            + " s.device_id=? AND s.acquisition_start<? AND s.acquisition_end>? ORDER BY"
            + " s.acquisition_start,s.acquisition_end,s.id";
    db.jdbc()
        .query(
            c -> {
              var ps =
                  c.prepareStatement(
                      sql,
                      java.sql.ResultSet.TYPE_FORWARD_ONLY,
                      java.sql.ResultSet.CONCUR_READ_ONLY);
              ps.setFetchSize(Integer.MIN_VALUE);
              ps.setLong(1, r.device);
              ps.setTimestamp(2, Timestamp.from(r.to));
              ps.setTimestamp(3, Timestamp.from(r.from));
              return ps;
            },
            (RowCallbackHandler)
                rs ->
                    w.add(
                        rs.getTimestamp(1).toInstant().toEpochMilli(),
                        rs.getTimestamp(2).toInstant().toEpochMilli(),
                        rs.getBoolean(3),
                        rs.getDouble(4),
                        rs.getDouble(5),
                        rs.getDouble(6),
                        rs.getDouble(7)));
    return w;
  }

  @Transactional(readOnly = true)
  public Map<String, Object> volume(Range r) {
    var out =
        map(
            "sectionId",
            "1",
            "deviceId",
            r.publicId,
            "sourceType",
            r.source,
            "from",
            time(r.from),
            "to",
            time(r.to));
    out.putAll(accumulate(r).totals());
    out.put(
        "provenanceHref",
        "/api/v1/pipeline-sections/1/readings?mode=measurements&deviceId="
            + r.publicId
            + "&sourceType="
            + r.source
            + "&from="
            + time(r.from)
            + "&to="
            + time(r.to));
    return out;
  }

  @Transactional(readOnly = true)
  public Map<String, Object> readings(Range r, int bucketSeconds, int page, int size, String mode) {
    Pages.check(page, size);
    if (bucketSeconds < 1
        || bucketSeconds > 86400
        || !List.of("measurements", "buckets").contains(mode))
      throw new ApiException(400, "Invalid readings mode or bucket width");
    long count =
        (Duration.between(r.from, r.to).toMillis() + bucketSeconds * 1000L - 1)
            / (bucketSeconds * 1000L);
    if (count > 2000) throw new ApiException(400, "At most 2000 buckets; increase bucketSeconds");
    var empty = map("items", List.of(), "page", page, "size", size, "totalElements", 0);
    if (mode.equals("measurements")) {
      var args = new Object[] {r.device, Timestamp.from(r.from), Timestamp.from(r.to)};
      String where =
          " FROM telemetry_samples s JOIN measurement_results m ON s.id=m.sample_id WHERE"
              + " s.device_id=? AND s.acquisition_start>=? AND s.acquisition_end<=?";
      var items =
          db
              .rows(
                  "SELECT m.result_json"
                      + where
                      + " ORDER BY s.acquisition_start,s.id LIMIT ? OFFSET ?",
                  r.device,
                  Timestamp.from(r.from),
                  Timestamp.from(r.to),
                  size,
                  (long) page * size)
              .stream()
              .map(x -> db.object(text(x, "result_json")))
              .toList();
      return map(
          "deviceId",
          r.publicId,
          "sourceType",
          r.source,
          "buckets",
          empty,
          "measurements",
          map(
              "items",
              items,
              "page",
              page,
              "size",
              size,
              "totalElements",
              db.count("SELECT COUNT(*)" + where, args)));
    }
    var items = new ArrayList<Map<String, Object>>();
    for (long i = (long) page * size; i < Math.min(count, (long) (page + 1) * size); i++) {
      Instant a = r.from.plusMillis(i * bucketSeconds * 1000L), b = a.plusSeconds(bucketSeconds);
      if (b.isAfter(r.to)) b = r.to;
      items.add(accumulate(new Range(r.device, r.publicId, r.source, a, b)).bucket());
    }
    return map(
        "deviceId",
        r.publicId,
        "sourceType",
        r.source,
        "measurements",
        empty,
        "buckets",
        map("items", items, "page", page, "size", size, "totalElements", count));
  }

  public static String csvCell(Object v) {
    String s = Objects.toString(v, "");
    if (!(v instanceof Number) && s.matches("^[=+@-].*")) s = "'" + s;
    return "\"" + s.replace("\"", "\"\"") + "\"";
  }

  public String export(Range r) {
    var v = volume(r);
    var out = new StringBuilder("metric,value\r\n");
    for (var e : v.entrySet())
      out.append(csvCell(e.getKey()))
          .append(',')
          .append(csvCell(e.getValue() instanceof Map ? db.json(e.getValue()) : e.getValue()))
          .append("\r\n");
    return out.toString();
  }
}
