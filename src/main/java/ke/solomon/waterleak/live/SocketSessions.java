package ke.solomon.waterleak.live;

import jakarta.servlet.http.HttpSession;
import java.util.concurrent.ConcurrentHashMap;
import ke.solomon.waterleak.security.Accounts;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.*;

/** Close existing sockets after account/session revocation, not just future HTTP requests. */
@Component
public class SocketSessions {
  private final Accounts accounts;
  private final ConcurrentHashMap<String, WebSocketSession> connections = new ConcurrentHashMap<>();

  public SocketSessions(Accounts a) {
    accounts = a;
  }

  private boolean valid(WebSocketSession s) {
    try {
      if (s.getPrincipal() == null || accounts.enabled(s.getPrincipal().getName()) == null)
        return false;
      var session = (HttpSession) s.getAttributes().get("browserSession");
      return session != null
          && (session.getMaxInactiveInterval() <= 0
              || System.currentTimeMillis() - session.getLastAccessedTime()
                  < session.getMaxInactiveInterval() * 1000L);
    } catch (Exception e) {
      return false;
    }
  }

  public WebSocketHandler wrap(WebSocketHandler delegate) {
    return new WebSocketHandlerDecorator(delegate) {
      @Override
      public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        if (!valid(session)) {
          session.close(CloseStatus.POLICY_VIOLATION);
          return;
        }
        var guarded =
            new WebSocketSessionDecorator(session) {
              @Override
              public void sendMessage(WebSocketMessage<?> message) throws java.io.IOException {
                if (!valid(this)) {
                  close(CloseStatus.POLICY_VIOLATION);
                  return;
                }
                super.sendMessage(message);
              }
            };
        connections.put(session.getId(), guarded);
        super.afterConnectionEstablished(guarded);
      }

      @Override
      public void handleMessage(WebSocketSession session, WebSocketMessage<?> message)
          throws Exception {
        if (!valid(session)) {
          session.close(CloseStatus.POLICY_VIOLATION);
          return;
        }
        super.handleMessage(session, message);
      }

      @Override
      public void afterConnectionClosed(WebSocketSession session, CloseStatus status)
          throws Exception {
        connections.remove(session.getId());
        super.afterConnectionClosed(session, status);
      }
    };
  }

  @Scheduled(fixedDelay = 1000)
  public void expire() {
    connections
        .values()
        .forEach(
            s -> {
              if (!valid(s))
                try {
                  s.close(CloseStatus.POLICY_VIOLATION);
                } catch (Exception ignored) {
                }
            });
  }
}
