package ke.solomon.waterleak.storage;

import java.sql.*;
import java.time.*;
import java.util.*;
import ke.solomon.waterleak.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Parameterised persistence helpers. Table/column fragments are application literals only. */
@Repository
public class Db {
  private final JdbcTemplate jdbc;
  private final ObjectMapper json = new ObjectMapper();

  public Db(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public JdbcTemplate jdbc() {
    return jdbc;
  }

  public List<Map<String, Object>> rows(String sql, Object... args) {
    return jdbc.queryForList(sql, args);
  }

  public Map<String, Object> one(String sql, Object... args) {
    var rows = rows(sql, args);
    if (rows.isEmpty()) throw new ApiException(404, "Resource not found");
    return rows.get(0);
  }

  public Map<String, Object> optional(String sql, Object... args) {
    var rows = rows(sql, args);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public long count(String sql, Object... args) {
    return jdbc.queryForObject(sql, Long.class, args);
  }

  public int update(String sql, Object... args) {
    return jdbc.update(sql, args);
  }

  public long insert(String table, Map<String, Object> fields) {
    var keys = new GeneratedKeyHolder();
    String sql =
        "INSERT INTO "
            + table
            + " ("
            + String.join(",", fields.keySet())
            + ") VALUES ("
            + String.join(",", Collections.nCopies(fields.size(), "?"))
            + ")";
    jdbc.update(
        c -> {
          var ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
          int i = 1;
          for (Object value : fields.values())
            ps.setObject(i++, value instanceof Instant t ? Timestamp.from(t) : value);
          return ps;
        },
        keys);
    Number generated = keys.getKey();
    return generated == null ? 0 : generated.longValue();
  }

  public String json(Object value) {
    return json.writeValueAsString(value);
  }

  public Map<String, Object> object(String value) {
    return json.readValue(value, new TypeReference<Map<String, Object>>() {});
  }

  public static Instant time(Map<String, ?> row, String key) {
    Object v = row.get(key);
    return v == null
        ? null
        : v instanceof Timestamp t ? t.toInstant() : ((LocalDateTime) v).toInstant(ZoneOffset.UTC);
  }

  public static String sid(Map<String, ?> row, String key) {
    Object v = row.get(key);
    return v == null ? null : v.toString();
  }

  public void audit(Long actor, String action, String type, String target) {
    insert(
        "audit_logs",
        Values.map(
            "actor_id",
            actor,
            "action",
            action,
            "target_type",
            type,
            "target_id",
            target,
            "changed_at",
            Instant.now(),
            "safe_summary",
            action));
  }
}
