package ke.solomon.waterleak.notifications;

import static ke.solomon.waterleak.api.Values.*;

import java.net.URI;
import java.net.http.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import ke.solomon.waterleak.api.*;
import ke.solomon.waterleak.devices.Registry;
import ke.solomon.waterleak.storage.Db;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Durable leased jobs. Remote calls happen outside transactions; external delivery is
 * at-least-once.
 */
@Service
public class Outbox {
  private final Db db;
  private final Environment env;
  private final TransactionTemplate tx;
  private final Registry registry;
  private final HttpClient http =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

  public Outbox(Db d, Environment e, PlatformTransactionManager tm, Registry r) {
    db = d;
    env = e;
    tx = new TransactionTemplate(tm);
    registry = r;
  }

  private boolean configured() {
    return Boolean.parseBoolean(env.getProperty("NOTIFICATIONS_ENABLED", "false"))
        && env.getProperty("TELEGRAM_BOT_TOKEN") != null
        && env.getProperty("TELEGRAM_CHAT_ID") != null;
  }

  public Map<String, Object> settings() {
    var s = db.one("SELECT * FROM notification_settings WHERE id=1");
    return map(
        "enabled",
        bool(s, "enabled"),
        "mode",
        s.get("mode"),
        "destinationConfigured",
        configured());
  }

  @Transactional
  public Map<String, Object> settings(Map<String, Object> b, long actor) {
    registry.lock(1);
    if ("TELEGRAM".equals(b.get("mode")) && !configured())
      throw new ApiException(
          409,
          "Live Telegram requires private server configuration and NOTIFICATIONS_ENABLED=true");
    db.update(
        "UPDATE notification_settings SET enabled=?,mode=? WHERE id=1",
        b.get("enabled"),
        b.get("mode"));
    db.audit(actor, "NOTIFICATIONS_UPDATED", "SETTINGS", "1");
    return settings();
  }

  public Map<String, Object> dto(Map<String, Object> r) {
    return map(
        "id",
        Db.sid(r, "id"),
        "alertId",
        Db.sid(r, "alert_id"),
        "eventType",
        r.get("event_type"),
        "channel",
        r.get("channel"),
        "status",
        r.get("status"),
        "attempts",
        r.get("attempts"),
        "nextAttemptAt",
        time(Db.time(r, "next_attempt_at")),
        "safeLastError",
        r.get("safe_last_error"));
  }

  @Transactional
  public Map<String, Object> retry(long id, long actor) {
    registry.lock(1);
    var r = db.one("SELECT * FROM notification_jobs WHERE id=? FOR UPDATE", id);
    if (!"FAILED".equals(r.get("status")))
      throw new ApiException(409, "Only failed jobs can be retried");
    db.update(
        "UPDATE notification_jobs SET"
            + " status='PENDING',attempts=0,next_attempt_at=?,lease_expiry=NULL,safe_last_error=NULL"
            + " WHERE id=?",
        Timestamp.from(Instant.now()),
        id);
    db.audit(actor, "NOTIFICATION_RETRIED", "JOB", Long.toString(id));
    return dto(db.one("SELECT * FROM notification_jobs WHERE id=?", id));
  }

  @Scheduled(fixedDelay = 1000)
  public void deliver() {
    Map<String, Object> job =
        tx.execute(
            status -> {
              db.update(
                  "UPDATE notification_jobs SET status='FAILED',safe_last_error='Attempt budget"
                      + " exhausted',lease_expiry=NULL WHERE status='IN_PROGRESS' AND"
                      + " lease_expiry<=UTC_TIMESTAMP(3) AND attempts>=5");
              var row =
                  db.optional(
                      "SELECT * FROM notification_jobs WHERE attempts<5 AND ((status='PENDING' AND"
                          + " next_attempt_at<=UTC_TIMESTAMP(3)) OR (status='IN_PROGRESS' AND"
                          + " lease_expiry<=UTC_TIMESTAMP(3))) ORDER BY id LIMIT 1 FOR UPDATE SKIP"
                          + " LOCKED");
              if (row == null) return null;
              db.update(
                  "UPDATE notification_jobs SET"
                      + " status='IN_PROGRESS',attempts=attempts+1,lease_expiry=? WHERE id=?",
                  Timestamp.from(Instant.now().plusSeconds(30)),
                  row.get("id"));
              row.put("attempts", number(row, "attempts") + 1);
              return row;
            });
    if (job == null) return;
    var settings = settings();
    String state = "SENT", error = null;
    Long retrySeconds = null;
    if ("FAKE".equals(settings.get("mode"))) state = "SIMULATED";
    else if (!bool(settings, "enabled") || !configured()) {
      state = "FAILED";
      error = "Live notification configuration unavailable";
    } else {
      try {
        var alert =
            db.one(
                "SELECT category,condition_state,source_type FROM alerts WHERE id=?",
                job.get("alert_id"));
        String text =
            "Water monitoring: "
                + alert.get("source_type")
                + " / "
                + alert.get("category")
                + " / "
                + job.get("event_type")
                + ". Alert #"
                + job.get("alert_id")
                + ". Suspected loss is not a confirmed leak.";
        String body = db.json(map("chat_id", env.getProperty("TELEGRAM_CHAT_ID"), "text", text));
        var request =
            HttpRequest.newBuilder(
                    URI.create(
                        "https://api.telegram.org/bot"
                            + env.getProperty("TELEGRAM_BOT_TOKEN")
                            + "/sendMessage"))
                .timeout(Duration.ofSeconds(7))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 429) {
          retrySeconds = 60L;
          try {
            var data = db.object(response.body());
            var params = (Map<?, ?>) data.get("parameters");
            retrySeconds = Math.max(1, ((Number) params.get("retry_after")).longValue());
          } catch (Exception ignored) {
          }
          error = "Provider rate limit";
        } else if (response.statusCode() >= 500) {
          retrySeconds = backoff(number(job, "attempts"));
          error = "Provider temporarily unavailable";
        } else if (response.statusCode() != 200
            || !Boolean.TRUE.equals(db.object(response.body()).get("ok"))) {
          state = "FAILED";
          error = "Provider rejected request";
        }
      } catch (Exception e) {
        retrySeconds = backoff(number(job, "attempts"));
        error = "Notification transport unavailable";
      }
    }
    if (retrySeconds != null) state = number(job, "attempts") >= 5 ? "FAILED" : "PENDING";
    String result = state, safeError = error;
    Long delay = retrySeconds;
    tx.executeWithoutResult(
        status ->
            db.update(
                "UPDATE notification_jobs SET"
                    + " status=?,safe_last_error=?,lease_expiry=NULL,next_attempt_at=? WHERE id=?"
                    + " AND status='IN_PROGRESS' AND attempts=?",
                result,
                safeError,
                result.equals("PENDING") ? Timestamp.from(Instant.now().plusSeconds(delay)) : null,
                job.get("id"),
                job.get("attempts")));
  }

  private long backoff(long attempts) {
    return Math.min(60, 1L << Math.min(attempts, 6))
        + java.util.concurrent.ThreadLocalRandom.current().nextLong(2);
  }
}
