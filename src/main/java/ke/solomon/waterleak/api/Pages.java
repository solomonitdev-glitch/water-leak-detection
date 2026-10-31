package ke.solomon.waterleak.api;

import java.util.*;
import java.util.function.Function;
import ke.solomon.waterleak.storage.Db;

public final class Pages {
  private Pages() {}

  public static void check(int page, int size) {
    if (page < 0 || page > 1000000 || size < 1 || size > 200)
      throw new ApiException(400, "Invalid page or size");
  }

  public static Map<String, Object> read(
      Db db,
      String table,
      int page,
      int size,
      Function<Map<String, Object>, Map<String, Object>> mapper) {
    check(page, size);
    return Values.map(
        "items",
        db
            .rows(
                "SELECT * FROM " + table + " ORDER BY id DESC LIMIT ? OFFSET ?",
                size,
                (long) page * size)
            .stream()
            .map(mapper)
            .toList(),
        "page",
        page,
        "size",
        size,
        "totalElements",
        db.count("SELECT COUNT(*) FROM " + table));
  }
}
