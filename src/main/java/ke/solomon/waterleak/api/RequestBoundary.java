package ke.solomon.waterleak.api;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Enforce the body cap even for chunked requests, before JSON deserialisation. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestBoundary extends OncePerRequestFilter {
  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws IOException, ServletException {
    res.setHeader("Cache-Control", "no-store");
    String origin = req.getHeader("Origin");
    if (origin != null) {
      String expected =
          req.getScheme()
              + "://"
              + req.getServerName()
              + ((req.getServerPort() == 80 && req.getScheme().equals("http"))
                      || (req.getServerPort() == 443 && req.getScheme().equals("https"))
                  ? ""
                  : ":" + req.getServerPort());
      if (!origin.equals(expected)) {
        Problems.send(res, 403, "Same-origin requests required");
        return;
      }
    }
    if (!req.getRequestURI().startsWith("/api/") || req.getMethod().equals("GET")) {
      chain.doFilter(req, res);
      return;
    }
    byte[] body = req.getInputStream().readNBytes(131073);
    if (body.length > 131072) {
      Problems.send(res, 413, "Request body exceeds 128 KiB");
      return;
    }
    var wrapped =
        new HttpServletRequestWrapper(req) {
          @Override
          public ServletInputStream getInputStream() {
            var in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
              public int read() {
                return in.read();
              }

              public boolean isFinished() {
                return in.available() == 0;
              }

              public boolean isReady() {
                return true;
              }

              public void setReadListener(ReadListener listener) {
                throw new UnsupportedOperationException();
              }
            };
          }

          @Override
          public BufferedReader getReader() {
            return new BufferedReader(
                new InputStreamReader(getInputStream(), java.nio.charset.StandardCharsets.UTF_8));
          }
        };
    chain.doFilter(wrapped, res);
  }
}
