package ke.solomon.waterleak;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.DriverManager;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;

/** Real MySQL only. Explicit opt-in; never points at a normal development database. */
class FoundationIT {
  private final String url = required("MYSQL_TEST_URL");
  private final String username = required("MYSQL_TEST_USERNAME");
  private final String password = required("MYSQL_TEST_PASSWORD");

  private static String required(String key) {
    String value = System.getenv(key);
    if (value == null || value.isBlank())
      throw new IllegalStateException(key + " is required for mysql-it");
    return value;
  }

  private ConfigurableApplicationContext start() {
    if (!url.matches("jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/water_leak_foundation_test(?:\\?.*)?"))
      throw new IllegalArgumentException(
          "mysql-it requires loopback and water_leak_foundation_test");
    return new SpringApplicationBuilder(WaterLeakApplication.class)
        .initializers(
            context ->
                context
                    .getEnvironment()
                    .getPropertySources()
                    .addFirst(
                        new MapPropertySource(
                            "isolated-foundation-test",
                            Map.of(
                                "spring.datasource.url",
                                url,
                                "spring.datasource.username",
                                username,
                                "spring.datasource.password",
                                password,
                                "server.port",
                                "0",
                                "server.address",
                                "127.0.0.1"))))
        .run();
  }

  @Test
  void migrationRestartAndRestrictedHealth() throws Exception {
    for (int restart = 0; restart < 2; restart++) {
      try (var context = start()) {
        int port = ((WebServerApplicationContext) context).getWebServer().getPort();
        assertResponse(port, "/actuator/health/liveness", 200, "UP");
        assertResponse(port, "/actuator/health/readiness", 200, "UP");
        assertResponse(port, "/actuator/env", 401, null);
        assertResponse(port, "/api/v1/pipeline-sections", 401, null);
        try (var connection = DriverManager.getConnection(url, username, password);
            var statement = connection.createStatement()) {
          assertTrue(
              connection.getMetaData().getDatabaseProductVersion().startsWith("8.4.13"),
              "Acceptance requires the pinned MySQL 8.4.13 runtime");
          try (var rows =
              statement.executeQuery(
                  "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1")) {
            assertTrue(rows.next());
            assertEquals(3, rows.getInt(1));
          }
          try (var rows =
              statement.executeQuery(
                  "SELECT schema_generation FROM application_metadata WHERE id = 1")) {
            assertTrue(rows.next());
            assertEquals(1, rows.getInt(1));
          }
        }
      }
    }
  }

  @Test
  void schemaDriftPreventsStartup() throws Exception {
    try (var context = start()) {
      assertTrue(context.isActive());
    }
    try (var connection = DriverManager.getConnection(url, username, password);
        var statement = connection.createStatement()) {
      statement.execute("ALTER TABLE application_metadata DROP COLUMN schema_generation");
      try {
        Exception failure = assertThrows(Exception.class, this::start);
        StringBuilder causes = new StringBuilder();
        for (Throwable cause = failure; cause != null; cause = cause.getCause())
          causes.append(cause.getMessage()).append('\n');
        assertTrue(
            causes.toString().contains("missing column [schema_generation]"),
            "Hibernate must reject the missing mapped column");
      } finally {
        statement.execute(
            "ALTER TABLE application_metadata ADD COLUMN schema_generation INT NOT NULL DEFAULT 1");
        statement.execute(
            "ALTER TABLE application_metadata ALTER COLUMN schema_generation DROP DEFAULT");
        statement.execute(
            "ALTER TABLE application_metadata ADD CONSTRAINT ck_schema_generation_positive CHECK"
                + " (schema_generation > 0)");
      }
    }
    try (var context = start()) {
      assertTrue(context.isActive());
    }
  }

  private void assertResponse(int port, String path, int status, String body) throws Exception {
    var response =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    assertEquals(status, response.statusCode(), path);
    if (body != null) {
      assertTrue(response.body().contains("\"status\":\"" + body + "\""));
      assertFalse(response.body().contains("components"), "Health details must stay private");
    }
  }
}
