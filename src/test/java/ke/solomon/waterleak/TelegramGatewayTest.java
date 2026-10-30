package ke.solomon.waterleak;

import static org.junit.jupiter.api.Assertions.*;

import ke.solomon.waterleak.notifications.TelegramGateway;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class TelegramGatewayTest {
  private MockEnvironment env() {
    return new MockEnvironment()
        .withProperty("TELEGRAM_BOT_TOKEN", "test-only-not-a-live-token")
        .withProperty("TELEGRAM_CHAT_ID", "123");
  }

  @Test
  void acceptedAndPermanentFailure() {
    var accepted =
        new TelegramGateway(env(), r -> new TelegramGateway.Response(200, "{\"ok\":true}"))
            .deliver("test", 2);
    assertFalse(accepted.permanentFailure());
    assertNull(accepted.retryAfter());
    assertNull(accepted.safeError());
    var rejected =
        new TelegramGateway(
                env(), r -> new TelegramGateway.Response(400, "private provider detail"))
            .deliver("test", 2);
    assertTrue(rejected.permanentFailure());
    assertEquals("Provider rejected request", rejected.safeError());
  }

  @Test
  void rateLimitHonoursDelayAboveBackoffCap() {
    var result =
        new TelegramGateway(
                env(),
                r -> new TelegramGateway.Response(429, "{\"parameters\":{\"retry_after\":120}}"))
            .deliver("test", 2);
    assertEquals(120L, result.retryAfter());
    assertFalse(result.permanentFailure());
  }

  @Test
  void transientAndTransportErrorsAreSanitised() {
    var unavailable =
        new TelegramGateway(env(), r -> new TelegramGateway.Response(503, "sensitive response"))
            .deliver("test", 8);
    assertEquals(8L, unavailable.retryAfter());
    var transport =
        new TelegramGateway(
                env(),
                r -> {
                  throw new java.io.IOException("secret-token-in-url");
                })
            .deliver("test", 4);
    assertEquals(4L, transport.retryAfter());
    assertFalse(transport.safeError().contains("secret"));
  }
}
