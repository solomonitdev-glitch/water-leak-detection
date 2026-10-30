package ke.solomon.waterleak.config;

import org.springframework.context.annotation.*;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.socket.EnableWebSocketSecurity;
import org.springframework.security.messaging.access.intercept.MessageMatcherDelegatingAuthorizationManager;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
@EnableWebSocketSecurity
@EnableScheduling
public class LiveConfiguration implements WebSocketMessageBrokerConfigurer {
  private final ke.solomon.waterleak.live.SocketSessions sessions;

  public LiveConfiguration(ke.solomon.waterleak.live.SocketSessions sessions) {
    this.sessions = sessions;
  }

  @Override
  public void registerStompEndpoints(StompEndpointRegistry endpoints) {
    endpoints
        .addEndpoint("/ws")
        .addInterceptors(
            new org.springframework.web.socket.server.HandshakeInterceptor() {
              public boolean beforeHandshake(
                  org.springframework.http.server.ServerHttpRequest req,
                  org.springframework.http.server.ServerHttpResponse res,
                  org.springframework.web.socket.WebSocketHandler handler,
                  java.util.Map<String, Object> attributes) {
                if (req
                    instanceof org.springframework.http.server.ServletServerHttpRequest servlet) {
                  var session = servlet.getServletRequest().getSession(false);
                  if (session != null) {
                    attributes.put("browserSession", session);
                    return true;
                  }
                }
                return false;
              }

              public void afterHandshake(
                  org.springframework.http.server.ServerHttpRequest req,
                  org.springframework.http.server.ServerHttpResponse res,
                  org.springframework.web.socket.WebSocketHandler handler,
                  Exception failure) {}
            });
  }

  @Override
  public void configureMessageBroker(MessageBrokerRegistry registry) {
    registry.enableSimpleBroker("/topic");
    registry.setPreservePublishOrder(true);
  }

  @Override
  public void configureWebSocketTransport(WebSocketTransportRegistration r) {
    r.addDecoratorFactory(sessions::wrap);
    r.setMessageSizeLimit(8192).setSendBufferSizeLimit(131072).setSendTimeLimit(10000);
  }

  @Bean
  AuthorizationManager<Message<?>> messageAuthorizationManager(
      MessageMatcherDelegatingAuthorizationManager.Builder messages) {
    messages
        .simpTypeMatchers(
            SimpMessageType.CONNECT,
            SimpMessageType.DISCONNECT,
            SimpMessageType.UNSUBSCRIBE,
            SimpMessageType.HEARTBEAT)
        .authenticated()
        .simpSubscribeDestMatchers(
            "/topic/sections/1/measurements",
            "/topic/sections/1/status",
            "/topic/sections/1/alerts")
        .hasAnyRole("ADMIN", "OPERATOR", "VIEWER")
        .anyMessage()
        .denyAll();
    return messages.build();
  }
}
