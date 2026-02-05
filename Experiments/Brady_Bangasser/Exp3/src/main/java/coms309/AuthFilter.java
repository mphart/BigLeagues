package coms309;

import coms309.admin.requests.Request;
import coms309.auth.session.Session;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;

import java.io.IOException;
import java.time.LocalDateTime;

public class AuthFilter implements Filter {

  public static final String auth_header = "Authorization";

  @Override
  public void doFilter(ServletRequest sreq, ServletResponse sres, FilterChain fc) throws ServletException, IOException {
    HttpServletRequest req = (HttpServletRequest) sreq;
    HttpServletResponse res = (HttpServletResponse) sres;

    String auth_hdr = req.getHeader(auth_header);

    if (auth_hdr != null && auth_hdr.startsWith("Bearer ") && Session.get(auth_hdr.substring(7)) != null) {
      try {
        fc.doFilter(sreq, sres);
      } finally {
      }

      return;
    }

    res.setStatus(401);
  }
}
