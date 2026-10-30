package ke.solomon.waterleak.api;

import java.time.Instant;
import java.time.format.DateTimeFormatterBuilder;
import java.util.*;

/** Shared wire conversions; nullable values never become fabricated zeroes. */
public final class Values {
  private Values() {}

  public static Map<String, Object> map(Object... pairs) {
    var out = new LinkedHashMap<String, Object>();
    for (int i = 0; i < pairs.length; i += 2) out.put((String) pairs[i], pairs[i + 1]);
    return out;
  }

  public static String text(Map<String, ?> m, String k) {
    return (String) m.get(k);
  }

  public static long number(Map<String, ?> m, String k) {
    return ((Number) m.get(k)).longValue();
  }

  public static double decimal(Map<String, ?> m, String k) {
    return ((Number) m.get(k)).doubleValue();
  }

  public static boolean bool(Map<String, ?> m, String k) {
    Object v = m.get(k);
    return v instanceof Boolean b ? b : v instanceof Number n && n.intValue() != 0;
  }

  public static long id(String value) {
    try {
      if (!value.matches("[1-9][0-9]{0,18}")) throw new NumberFormatException();
      return Long.parseLong(value);
    } catch (Exception e) {
      throw new ApiException(400, "Invalid identifier");
    }
  }

  public static Instant instant(String s) {
    try {
      return Instant.parse(s);
    } catch (Exception e) {
      throw new ApiException(400, "Invalid UTC timestamp");
    }
  }

  public static String time(Instant t) {
    return t == null
        ? null
        : new DateTimeFormatterBuilder().appendInstant(3).toFormatter().format(t);
  }
}
