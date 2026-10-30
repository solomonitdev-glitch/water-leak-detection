package ke.solomon.waterleak.api;

import java.math.*;
import java.util.*;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Scalar validation from the checked-in OpenAPI schemas. Services add relational invariants. */
@Component
@SuppressWarnings("unchecked")
public class Contracts {
  private final Map<String, Map<String, Object>> schemas;

  public Contracts() throws Exception {
    try (var in = getClass().getResourceAsStream("/contracts.json")) {
      schemas =
          new ObjectMapper()
              .readValue(in, new TypeReference<Map<String, Map<String, Object>>>() {});
    }
  }

  public Map<String, Object> check(String name, Map<String, Object> body) {
    validate(schemas.get(name), body, name);
    return body;
  }

  private void validate(Map<String, Object> s, Object value, String path) {
    if (s.containsKey("$ref")) {
      validate(
          schemas.get(s.get("$ref").toString().replace("#/components/schemas/", "")), value, path);
      return;
    }
    if (value == null) {
      if (!Boolean.TRUE.equals(s.get("nullable"))) fail(path);
      return;
    }
    if (s.containsKey("enum") && !((List<?>) s.get("enum")).contains(value)) fail(path);
    switch ((String) s.getOrDefault("type", "object")) {
      case "object" -> {
        if (!(value instanceof Map)) fail(path);
        var map = (Map<String, Object>) value;
        var fields = (Map<String, Map<String, Object>>) s.getOrDefault("properties", Map.of());
        for (String key : (List<String>) s.getOrDefault("required", List.of()))
          if (!map.containsKey(key)) fail(path + "." + key);
        for (var e : map.entrySet()) {
          if (!fields.containsKey(e.getKey())) {
            if (Boolean.FALSE.equals(s.get("additionalProperties"))) fail(path + "." + e.getKey());
          } else validate(fields.get(e.getKey()), e.getValue(), path + "." + e.getKey());
        }
      }
      case "array" -> {
        if (!(value instanceof List)) fail(path);
        var list = (List<?>) value;
        if (list.size() < ((Number) s.getOrDefault("minItems", 0)).intValue()
            || list.size() > ((Number) s.getOrDefault("maxItems", Integer.MAX_VALUE)).intValue())
          fail(path);
        for (Object item : list) validate((Map<String, Object>) s.get("items"), item, path + "[]");
      }
      case "string" -> {
        if (!(value instanceof String)) fail(path);
        var str = (String) value;
        if (str.length() < ((Number) s.getOrDefault("minLength", 0)).intValue()
            || str.length() > ((Number) s.getOrDefault("maxLength", 100000)).intValue()) fail(path);
        if (s.containsKey("pattern") && !str.matches((String) s.get("pattern"))) fail(path);
        if ("uuid".equals(s.get("format"))) {
          try {
            if (!UUID.fromString(str).toString().equalsIgnoreCase(str)) fail(path);
          } catch (Exception e) {
            fail(path);
          }
        }
        if ("date-time".equals(s.get("format"))) Values.instant(str);
      }
      case "integer", "number" -> {
        if (!(value instanceof Number)) fail(path);
        if ("integer".equals(s.get("type"))
            && !(value instanceof Integer || value instanceof Long || value instanceof BigInteger))
          fail(path);
        double n = ((Number) value).doubleValue();
        if (!Double.isFinite(n)) fail(path);
        if (s.containsKey("minimum")) {
          double min = ((Number) s.get("minimum")).doubleValue();
          if (n < min || (Boolean.TRUE.equals(s.get("exclusiveMinimum")) && n == min)) fail(path);
        }
        if (s.containsKey("maximum")) {
          double max = ((Number) s.get("maximum")).doubleValue();
          if (n > max || (Boolean.TRUE.equals(s.get("exclusiveMaximum")) && n == max)) fail(path);
        }
      }
      case "boolean" -> {
        if (!(value instanceof Boolean)) fail(path);
      }
      default -> throw new IllegalStateException("Unsupported schema type");
    }
  }

  private void fail(String path) {
    throw new ApiException(400, "Invalid field: " + path);
  }
}
