package ke.solomon.waterleak.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import ke.solomon.waterleak.api.*;
import ke.solomon.waterleak.devices.Registry;
import ke.solomon.waterleak.security.*;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.*;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfiguration {
  @Bean
  org.springframework.security.core.userdetails.UserDetailsService noDefaultAccounts() {
    return username -> {
      throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
          "Explicit accounts only");
    };
  }

  @Bean
  @Order(1)
  SecurityFilterChain device(HttpSecurity http, Registry registry) throws Exception {
    return http.securityMatcher("/api/v1/telemetry/batches")
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(c -> c.disable())
        .requestCache(c -> c.disable())
        .addFilterBefore(
            new OncePerRequestFilter() {
              @Override
              protected void doFilterInternal(
                  HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                  throws IOException, ServletException {
                try {
                  String auth = req.getHeader("Authorization");
                  var device =
                      registry.authenticate(
                          auth != null && auth.startsWith("Bearer ") ? auth.substring(7) : null);
                  req.setAttribute("device", device);
                  SecurityContextHolder.getContext()
                      .setAuthentication(
                          new UsernamePasswordAuthenticationToken(
                              device.get("public_device_id"), null, List.of()));
                  chain.doFilter(req, res);
                } catch (ApiException e) {
                  Problems.send(res, e.status, e.getMessage());
                }
              }
            },
            AuthorizationFilter.class)
        .authorizeHttpRequests(
            a ->
                a.requestMatchers(HttpMethod.POST, "/api/v1/telemetry/batches")
                    .authenticated()
                    .anyRequest()
                    .denyAll())
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(
                    (q, r, x) -> Problems.send(r, 401, "Device credential required")))
        .build();
  }

  @Bean
  @Order(2)
  SecurityFilterChain browser(HttpSecurity http, Accounts accounts) throws Exception {
    return http.csrf(c -> c.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
        .requestCache(c -> c.disable())
        .formLogin(c -> c.disable())
        .httpBasic(c -> c.disable())
        .logout(c -> c.disable())
        .addFilterBefore(new BrowserIdentityFilter(accounts), AuthorizationFilter.class)
        .authorizeHttpRequests(
            a ->
                a.requestMatchers("/actuator/health/liveness", "/actuator/health/readiness")
                    .permitAll()
                    .requestMatchers("/actuator/**")
                    .denyAll()
                    .requestMatchers(
                        HttpMethod.GET, "/", "/index.html", "/assets/**", "/api/v1/auth/csrf")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/auth/login")
                    .permitAll()
                    .requestMatchers("/api/v1/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.PUT, "/api/v1/pipeline-sections/*/active-source")
                    .hasRole("ADMIN")
                    .requestMatchers(
                        HttpMethod.POST, "/api/v1/alerts/*/acknowledgement", "/api/v1/test-runs")
                    .hasAnyRole("ADMIN", "OPERATOR")
                    .requestMatchers(HttpMethod.PATCH, "/api/v1/test-runs/*")
                    .hasAnyRole("ADMIN", "OPERATOR")
                    .requestMatchers("/api/v1/**", "/ws")
                    .authenticated()
                    .anyRequest()
                    .denyAll())
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint((q, r, x) -> Problems.send(r, 401, "Login required"))
                    .accessDeniedHandler(
                        (q, r, x) -> Problems.send(r, 403, "Permission or CSRF check failed")))
        .headers(
            h ->
                h.contentSecurityPolicy(
                    c ->
                        c.policyDirectives(
                            "default-src 'self'; script-src 'self'; style-src 'self'; connect-src"
                                + " 'self'; img-src 'self' data:; frame-ancestors 'none'; base-uri"
                                + " 'none'; form-action 'self'")))
        .build();
  }
}
