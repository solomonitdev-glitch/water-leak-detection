package ke.solomon.waterleak.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import ke.solomon.waterleak.api.Problems;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Recheck database status and role on every request; old sessions cannot retain revoked rights. */
public class BrowserIdentityFilter extends OncePerRequestFilter {
  private final Accounts accounts;

  public BrowserIdentityFilter(Accounts accounts) {
    this.accounts = accounts;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
      java.util.Map<String, Object> user;
      try {
        user = accounts.enabled(auth.getName());
      } catch (org.springframework.dao.DataAccessException e) {
        Problems.send(res, 503, "Storage is unavailable");
        return;
      }
      if (user == null) {
        SecurityContextHolder.clearContext();
        if (req.getSession(false) != null) req.getSession(false).invalidate();
        Problems.send(res, 401, "Session is no longer valid");
        return;
      }
      SecurityContextHolder.getContext()
          .setAuthentication(
              new UsernamePasswordAuthenticationToken(
                  auth.getName(),
                  null,
                  List.of(new SimpleGrantedAuthority("ROLE_" + user.get("role")))));
    }
    chain.doFilter(req, res);
  }
}
