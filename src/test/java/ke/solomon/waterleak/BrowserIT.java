package ke.solomon.waterleak;

import static ke.solomon.waterleak.api.Values.*;
import static org.junit.jupiter.api.Assertions.*;

import java.net.*;
import java.net.http.*;
import java.sql.DriverManager;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.core.env.MapPropertySource;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

class BrowserIT {
  private final ObjectMapper json = new ObjectMapper();
  private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
  private final HttpClient browser = HttpClient.newBuilder().cookieHandler(cookies).build();
  private String base;
  private String token;

  private Map<String, Object> object(String raw) {
    return json.readValue(raw, new TypeReference<Map<String, Object>>() {});
  }

  private HttpResponse<String> call(String method, String path, Object body, boolean csrf)
      throws Exception {
    var b = HttpRequest.newBuilder(URI.create(base + path));
    if (csrf) b.header("X-CSRF-TOKEN", token);
    b.header("Content-Type", "application/json");
    return browser.send(
        b.method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  private void csrf() throws Exception {
    var r = call("GET", "/api/v1/auth/csrf", null, false);
    assertEquals(200, r.statusCode());
    token = (String) object(r.body()).get("token");
  }

  private HttpResponse<String> ingest(Object body, String key) throws Exception {
    return HttpClient.newHttpClient()
        .send(
            HttpRequest.newBuilder(URI.create(base + "/api/v1/telemetry/batches"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + key)
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build(),
            HttpResponse.BodyHandlers.ofString());
  }

  @Test
  void sessionsCsrfRolesAndRegistry() throws Exception {
    String url = System.getenv("MYSQL_TEST_URL"),
        user = System.getenv("MYSQL_TEST_USERNAME"),
        pass = System.getenv("MYSQL_TEST_PASSWORD");
    assertNotNull(url, "mysql-it requires MYSQL_TEST_URL");
    assertTrue(
        url.matches("jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/water_leak_foundation_test(?:\\?.*)?"));
    try (var ctx =
        new SpringApplicationBuilder(WaterLeakApplication.class)
            .initializers(
                c ->
                    c.getEnvironment()
                        .getPropertySources()
                        .addFirst(
                            new MapPropertySource(
                                "test",
                                map(
                                    "spring.datasource.url",
                                    url,
                                    "spring.datasource.username",
                                    user,
                                    "spring.datasource.password",
                                    pass,
                                    "server.port",
                                    0))))
            .run()) {
      base = "http://127.0.0.1:" + ((WebServerApplicationContext) ctx).getWebServer().getPort();
      try (var c = DriverManager.getConnection(url, user, pass);
          var st =
              c.prepareStatement(
                  "INSERT INTO users(username,password_hash,role,enabled,created_at)"
                      + " VALUES(?,?,?,TRUE,UTC_TIMESTAMP(3))")) {
        st.setString(1, "integration-admin");
        st.setString(
            2,
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(12)
                .encode("isolated-test-password"));
        st.setString(3, "ADMIN");
        st.executeUpdate();
      }
      assertEquals(401, call("GET", "/api/v1/auth/me", null, false).statusCode());
      assertEquals(
          403,
          call(
                  "POST",
                  "/api/v1/auth/login",
                  map("username", "integration-admin", "password", "isolated-test-password"),
                  false)
              .statusCode());
      csrf();
      assertEquals(
          200,
          call(
                  "POST",
                  "/api/v1/auth/login",
                  map("username", "integration-admin", "password", "isolated-test-password"),
                  true)
              .statusCode());
      csrf();
      var connected = new java.util.concurrent.CompletableFuture<String>();
      var listener =
          new java.net.http.WebSocket.Listener() {
            private final StringBuilder frame = new StringBuilder();

            public void onOpen(java.net.http.WebSocket socket) {
              socket.request(1);
            }

            public java.util.concurrent.CompletionStage<?> onText(
                java.net.http.WebSocket socket, CharSequence text, boolean last) {
              frame.append(text);
              if (last) connected.complete(frame.toString());
              socket.request(1);
              return null;
            }

            public java.util.concurrent.CompletionStage<?> onClose(
                java.net.http.WebSocket socket, int code, String reason) {
              connected.complete("CLOSED " + code + " " + reason);
              return null;
            }

            public void onError(java.net.http.WebSocket socket, Throwable error) {
              connected.completeExceptionally(error);
            }
          };
      String cookieHeader =
          cookies.getCookieStore().getCookies().stream()
              .map(c -> c.getName() + "=" + c.getValue())
              .collect(java.util.stream.Collectors.joining("; "));
      var websocket =
          HttpClient.newHttpClient()
              .newWebSocketBuilder()
              .header("Cookie", cookieHeader)
              .header("Origin", base)
              .buildAsync(URI.create(base.replace("http:", "ws:") + "/ws"), listener)
              .join();
      websocket
          .sendText(
              "CONNECT\naccept-version:1.2\nhost:127.0.0.1\nX-CSRF-TOKEN:" + token + "\n\n\0", true)
          .join();
      String connectionFrame = connected.get(10, java.util.concurrent.TimeUnit.SECONDS);
      assertTrue(connectionFrame.startsWith("CONNECTED"), connectionFrame);
      websocket.sendClose(java.net.http.WebSocket.NORMAL_CLOSURE, "Test complete").join();
      var me = call("GET", "/api/v1/auth/me", null, false);
      assertEquals(200, me.statusCode());
      assertFalse(me.body().contains("password"));
      var viewer =
          call(
              "POST",
              "/api/v1/admin/users",
              map(
                  "username",
                  "integration-viewer",
                  "password",
                  "viewer-test-password",
                  "role",
                  "VIEWER"),
              true);
      assertEquals(201, viewer.statusCode(), viewer.body());
      String viewerId = text(object(viewer.body()), "id");
      var d =
          call(
              "POST",
              "/api/v1/admin/devices",
              map(
                  "deviceId",
                  "integration-simulator",
                  "sectionId",
                  "1",
                  "sourceType",
                  "SIMULATOR",
                  "inletModel",
                  "synthetic",
                  "outletModel",
                  "synthetic",
                  "timeSourceValidated",
                  true),
              true);
      assertEquals(201, d.statusCode(), d.body());
      assertTrue(d.body().contains("deviceSecret"));
      var list = call("GET", "/api/v1/admin/devices", null, false);
      assertFalse(list.body().contains("credential_hash"));
      assertFalse(list.body().contains("deviceSecret"));
      @SuppressWarnings("unchecked")
      var device = (Map<String, Object>) object(d.body()).get("device");
      String did = text(device, "id");
      var calibration =
          call(
              "POST",
              "/api/v1/admin/calibrations",
              map(
                  "sensorId",
                  device.get("inletSensorId"),
                  "pulsesPerLitre",
                  450,
                  "effectiveFrom",
                  time(java.time.Instant.now().plusSeconds(3)),
                  "synthetic",
                  true,
                  "notes",
                  "Synthetic test factor"),
              true);
      assertEquals(201, calibration.statusCode(), calibration.body());
      var outletCalibration =
          call(
              "POST",
              "/api/v1/admin/calibrations",
              map(
                  "sensorId",
                  device.get("outletSensorId"),
                  "pulsesPerLitre",
                  450,
                  "effectiveFrom",
                  time(java.time.Instant.now().plusSeconds(1)),
                  "synthetic",
                  true,
                  "notes",
                  "Synthetic test factor"),
              true);
      assertEquals(201, outletCalibration.statusCode(), outletCalibration.body());
      var cfg =
          call(
              "POST",
              "/api/v1/admin/detection-configs",
              map(
                  "sectionId",
                  "1",
                  "absoluteLpm",
                  .5,
                  "relativeFraction",
                  .1,
                  "windowMs",
                  1000,
                  "stabilisationMs",
                  1000,
                  "triggerMs",
                  1000,
                  "recoveryMs",
                  1000,
                  "staleMs",
                  10000,
                  "clearingRatio",
                  .7,
                  "minValidLpm",
                  1,
                  "effectiveFrom",
                  time(java.time.Instant.now().plusSeconds(1)),
                  "synthetic",
                  true),
              true);
      assertEquals(201, cfg.statusCode(), cfg.body());
      assertEquals(
          204,
          call(
                  "PUT",
                  "/api/v1/pipeline-sections/1/active-source",
                  map("deviceId", "integration-simulator"),
                  true)
              .statusCode());
      Thread.sleep(
          4200); // Both interval start and end must follow all effective version boundaries.
      var contract = ctx.getBean(ke.solomon.waterleak.api.Contracts.class);
      String boot = UUID.randomUUID().toString(), key = text(object(d.body()), "deviceSecret");
      long inCount = 0, outCount = 0;
      java.time.Instant first = null, last = null;
      Map<String, Object> firstBatch = null;
      for (int seq = 0; seq < 5; seq++) {
        java.time.Instant end =
            java.time.Instant.now()
                .minusMillis(200)
                .truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
        if (first == null) first = end.minusMillis(1000);
        last = end;
        int outDelta = seq == 1 || seq == 2 ? 30 : 45;
        var sample =
            map(
                "sequence",
                seq,
                "intervalStartMs",
                seq * 1000,
                "intervalEndMs",
                (seq + 1) * 1000,
                "inletStartCount",
                inCount,
                "inletEndCount",
                inCount + 45,
                "outletStartCount",
                outCount,
                "outletEndCount",
                outCount + outDelta,
                "deviceTime",
                time(end),
                "clockSynchronized",
                true,
                "clockUncertaintyMs",
                100);
        var batch =
            map(
                "schemaVersion",
                1,
                "deviceId",
                "integration-simulator",
                "bootId",
                boot,
                "sourceType",
                "SIMULATOR",
                "deliveryMode",
                "LIVE",
                "samples",
                List.of(sample));
        if (seq == 0) firstBatch = batch;
        var accepted = ingest(batch, key);
        assertEquals(200, accepted.statusCode(), accepted.body());
        contract.check("BatchResult", object(accepted.body()));
        assertEquals(1, number(object(accepted.body()), "acceptedCount"));
        inCount += 45;
        outCount += outDelta;
        var snapshot = call("GET", "/api/v1/pipeline-sections/1/overview", null, false);
        assertEquals(200, snapshot.statusCode(), snapshot.body());
        contract.check("Overview", object(snapshot.body()));
        if (seq == 1) assertNotNull(object(snapshot.body()).get("activeAlertId"), snapshot.body());
        if (seq < 4) Thread.sleep(1000);
      }
      var duplicate = ingest(firstBatch, key);
      assertEquals(200, duplicate.statusCode());
      assertEquals(0, number(object(duplicate.body()), "acceptedCount"));
      assertEquals(1, number(object(duplicate.body()), "duplicateCount"));
      long rowsBefore =
          ctx.getBean(ke.solomon.waterleak.storage.Db.class)
              .count("SELECT COUNT(*) FROM telemetry_samples");
      long eventsBefore =
          ctx.getBean(ke.solomon.waterleak.storage.Db.class)
              .count("SELECT commit_event_sequence FROM pipeline_sections WHERE id=1");
      @SuppressWarnings("unchecked")
      var firstRaw = (Map<String, Object>) ((List<?>) firstBatch.get("samples")).get(0);
      var invalidRaw = new LinkedHashMap<>(firstRaw);
      invalidRaw.put("sequence", 1);
      invalidRaw.put("intervalStartMs", 1000);
      invalidRaw.put("intervalEndMs", 2000);
      invalidRaw.put("inletStartCount", 45);
      invalidRaw.put("inletEndCount", 44);
      var atomicBatch = new LinkedHashMap<>(firstBatch);
      atomicBatch.put("bootId", UUID.randomUUID().toString());
      atomicBatch.put("deliveryMode", "BACKLOG");
      atomicBatch.put("samples", List.of(firstRaw, invalidRaw));
      assertEquals(400, ingest(atomicBatch, key).statusCode());
      assertEquals(
          rowsBefore,
          ctx.getBean(ke.solomon.waterleak.storage.Db.class)
              .count("SELECT COUNT(*) FROM telemetry_samples"));
      assertEquals(
          eventsBefore,
          ctx.getBean(ke.solomon.waterleak.storage.Db.class)
              .count("SELECT commit_event_sequence FROM pipeline_sections WHERE id=1"));
      var wrongSource = new LinkedHashMap<>(firstBatch);
      wrongSource.put("sourceType", "PHYSICAL");
      assertEquals(403, ingest(wrongSource, key).statusCode());
      var extraField = new LinkedHashMap<>(firstBatch);
      extraField.put("pressure", 2);
      assertEquals(400, ingest(extraField, key).statusCode());
      var conflicting = new LinkedHashMap<>(firstBatch);
      conflicting.put("deliveryMode", "BACKLOG");
      assertEquals(409, ingest(conflicting, key).statusCode());
      var alerts = call("GET", "/api/v1/alerts?sectionId=1", null, false);
      assertEquals(200, alerts.statusCode());
      @SuppressWarnings("unchecked")
      var alertItems = (List<Map<String, Object>>) object(alerts.body()).get("items");
      var loss =
          alertItems.stream()
              .filter(x -> x.get("category").equals("SUSPECTED_LOSS"))
              .findFirst()
              .orElseThrow();
      contract.check("Alert", loss);
      assertEquals("RECOVERED", loss.get("conditionState"));
      var ack = call("POST", "/api/v1/alerts/" + loss.get("id") + "/acknowledgement", null, true);
      assertEquals(200, ack.statusCode());
      assertNotNull(object(ack.body()).get("acknowledgedAt"));
      assertEquals("RECOVERED", object(ack.body()).get("conditionState"));
      String query =
          "sectionId=1&deviceId=integration-simulator&sourceType=SIMULATOR&from="
              + time(first)
              + "&to="
              + time(last);
      var report = call("GET", "/api/v1/reports/volume?" + query, null, false);
      assertEquals(200, report.statusCode(), report.body());
      contract.check("VolumeReport", object(report.body()));
      var jobs = call("GET", "/api/v1/admin/notification-jobs", null, false);
      assertEquals(200, jobs.statusCode());
      assertTrue(jobs.body().contains("SIMULATED"), jobs.body());
      var experiment =
          call(
              "POST",
              "/api/v1/test-runs",
              map(
                  "sectionId",
                  "1",
                  "deviceId",
                  "integration-simulator",
                  "sourceType",
                  "SIMULATOR",
                  "scenario",
                  "Integration",
                  "seed",
                  7,
                  "notes",
                  "Synthetic only"),
              true);
      assertEquals(201, experiment.statusCode(), experiment.body());
      contract.check("TestRun", object(experiment.body()));
      String runId = text(object(experiment.body()), "id");
      var finish =
          call(
              "PATCH",
              "/api/v1/test-runs/" + runId,
              map("notes", "Complete", "endedAt", time(java.time.Instant.now())),
              true);
      assertEquals(200, finish.statusCode(), finish.body());
      assertEquals(
          409,
          call(
                  "PATCH",
                  "/api/v1/test-runs/" + runId,
                  map("notes", "Duplicate finish", "endedAt", time(java.time.Instant.now())),
                  true)
              .statusCode());
      assertEquals(204, call("POST", "/api/v1/auth/logout", null, true).statusCode());
      csrf();
      assertEquals(
          200,
          call(
                  "POST",
                  "/api/v1/auth/login",
                  map("username", "integration-viewer", "password", "viewer-test-password"),
                  true)
              .statusCode());
      csrf();
      assertEquals(403, call("GET", "/api/v1/admin/users", null, false).statusCode());
      assertEquals(403, call("POST", "/api/v1/test-runs", map(), true).statusCode());
      assertEquals(401, call("POST", "/api/v1/telemetry/batches", map(), true).statusCode());
      // Revocation takes effect even though the browser retains its old session cookie.
      try (var c = DriverManager.getConnection(url, user, pass);
          var st = c.prepareStatement("UPDATE users SET enabled=FALSE WHERE id=?")) {
        st.setLong(1, Long.parseLong(viewerId));
        st.executeUpdate();
      }
      assertEquals(401, call("GET", "/api/v1/auth/me", null, false).statusCode());
    }
  }
}
