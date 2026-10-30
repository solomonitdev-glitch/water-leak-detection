package ke.solomon.waterleak.config;

import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.security.config.annotation.web.socket.EnableWebSocketSecurity;
import org.springframework.security.messaging.access.intercept.MessageMatcherDelegatingAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;

@Configuration @EnableWebSocketMessageBroker @EnableWebSocketSecurity @EnableScheduling
public class LiveConfiguration implements WebSocketMessageBrokerConfigurer {
    @Override public void registerStompEndpoints(StompEndpointRegistry endpoints){endpoints.addEndpoint("/ws");}
    @Override public void configureMessageBroker(MessageBrokerRegistry registry){registry.enableSimpleBroker("/topic");registry.setPreservePublishOrder(true);}
    @Override public void configureWebSocketTransport(WebSocketTransportRegistration r){r.setMessageSizeLimit(8192).setSendBufferSizeLimit(131072).setSendTimeLimit(10000);}
    @Bean AuthorizationManager<Message<?>> messageAuthorizationManager(MessageMatcherDelegatingAuthorizationManager.Builder messages){
        messages.simpTypeMatchers(SimpMessageType.CONNECT,SimpMessageType.DISCONNECT,SimpMessageType.UNSUBSCRIBE,SimpMessageType.HEARTBEAT).authenticated()
            .simpSubscribeDestMatchers("/topic/sections/1/measurements","/topic/sections/1/status","/topic/sections/1/alerts").hasAnyRole("ADMIN","OPERATOR","VIEWER")
            .anyMessage().denyAll();return messages.build();
    }
}
