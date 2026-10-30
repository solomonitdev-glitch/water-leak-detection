package ke.solomon.waterleak.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/** Closed-by-default foundation: later identity work must explicitly grant routes. */
@Configuration
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain browserSecurity(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health/liveness", "/actuator/health/readiness").permitAll()
                .anyRequest().denyAll())
            .requestCache(cache -> cache.disable())
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .build();
    }

    @Bean
    UserDetailsService noDefaultAccounts() {
        // Prevent auto-configuration from generating a default user/password.
        return username -> { throw new UsernameNotFoundException("No accounts provisioned"); };
    }
}
