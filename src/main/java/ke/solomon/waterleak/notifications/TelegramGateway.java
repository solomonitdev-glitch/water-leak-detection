package ke.solomon.waterleak.notifications;

import static ke.solomon.waterleak.api.Values.map;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** Sanitised provider boundary with an injectable transport for deterministic failure tests. */
@Component
public class TelegramGateway {
  public record Response(int status, String body) {}

  public record Delivery(boolean permanentFailure, Long retryAfter, String safeError) {}

  @FunctionalInterface
  public interface Sender {
    Response send(HttpRequest request) throws Exception;
  }

  private final Environment env;
  private final Sender sender;
  private final ObjectMapper json = new ObjectMapper();

  @Autowired
  public TelegramGateway(Environment env) {
    this(
        env,
        request -> {
          var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
          var r = client.send(request, HttpResponse.BodyHandlers.ofString());
          return new Response(r.statusCode(), r.body());
        });
  }

  public TelegramGateway(Environment env, Sender sender) {
    this.env = env;
    this.sender = sender;
  }

  public Delivery deliver(String text, long backoff) {
    try {
      String body =
          json.writeValueAsString(
              map("chat_id", env.getProperty("TELEGRAM_CHAT_ID"), "text", text));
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
      Response response = sender.send(request);
      if (response.status() == 429) {
        long delay = 60;
        try {
          var data = json.readValue(response.body(), Map.class);
          var params = (Map<?, ?>) data.get("parameters");
          delay = Math.max(1, ((Number) params.get("retry_after")).longValue());
        } catch (Exception ignored) {
        }
        return new Delivery(false, delay, "Provider rate limit");
      }
      if (response.status() >= 500)
        return new Delivery(false, backoff, "Provider temporarily unavailable");
      if (response.status() != 200) return new Delivery(true, null, "Provider rejected request");
      var result = json.readValue(response.body(), Map.class);
      return Boolean.TRUE.equals(result.get("ok"))
          ? new Delivery(false, null, null)
          : new Delivery(true, null, "Provider rejected request");
    } catch (Exception e) {
      return new Delivery(false, backoff, "Notification transport unavailable");
    }
  }
}
