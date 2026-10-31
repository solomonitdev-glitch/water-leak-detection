package ke.solomon.waterleak.security;

import static ke.solomon.waterleak.api.Values.*;

import jakarta.servlet.http.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import ke.solomon.waterleak.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
  private final Accounts accounts;
  private final Contracts contracts;

  private record Attempts(long started, int count) {}

  private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

  public AuthController(Accounts a, Contracts c) {
    accounts = a;
    contracts = c;
  }

  @GetMapping("/csrf")
  Map<String, Object> csrf(CsrfToken token) {
    return map("headerName", token.getHeaderName(), "token", token.getToken());
  }

  @PostMapping("/login")
  Map<String, Object> login(
      @RequestBody Map<String, Object> body, HttpServletRequest req, HttpServletResponse res) {
    contracts.check("Login", body);
    long now = System.currentTimeMillis();
    synchronized (attempts) {
      attempts.entrySet().removeIf(e -> now - e.getValue().started() > 900000);
      if (attempts.size() >= 4096 && !attempts.containsKey(req.getRemoteAddr()))
        throw new ApiException(429, "Login rate limit reached");
      var a =
          attempts.compute(
              req.getRemoteAddr(),
              (k, v) ->
                  v == null ? new Attempts(now, 1) : new Attempts(v.started(), v.count() + 1));
      if (a.count() > 20) throw new ApiException(429, "Login rate limit reached; retry later");
    }
    var user = accounts.login(text(body, "username"), text(body, "password"));
    req.getSession();
    req.changeSessionId();
    var ctx = SecurityContextHolder.createEmptyContext();
    ctx.setAuthentication(
        new UsernamePasswordAuthenticationToken(
            user.get("username"),
            null,
            List.of(new SimpleGrantedAuthority("ROLE_" + user.get("role")))));
    SecurityContextHolder.setContext(ctx);
    new HttpSessionSecurityContextRepository().saveContext(ctx, req, res);
    new HttpSessionCsrfTokenRepository().saveToken(null, req, res);
    return user;
  }

  @GetMapping("/me")
  Map<String, Object> me(java.security.Principal principal) {
    return accounts.publicUser(accounts.enabled(principal.getName()));
  }

  @PostMapping("/logout")
  @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
  void logout(HttpServletRequest req, HttpServletResponse res) {
    if (req.getSession(false) != null) req.getSession(false).invalidate();
    SecurityContextHolder.clearContext();
    var cookie = new Cookie("JSESSIONID", "");
    cookie.setPath("/");
    cookie.setMaxAge(0);
    cookie.setHttpOnly(true);
    res.addCookie(cookie);
  }
}
