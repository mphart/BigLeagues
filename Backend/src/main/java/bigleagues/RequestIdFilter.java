package bigleagues;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import bigleagues.admin.requests.Request;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

@Component
class RequestIdFilter implements Filter {

  public static final String rid_header = "X-Request-ID";

  @Override
  public void doFilter(ServletRequest sreq, ServletResponse sres, FilterChain fc) throws ServletException, IOException {
    HttpServletRequest req = (HttpServletRequest) sreq;
    HttpServletResponse res = (HttpServletResponse) sres;

    Request r = new Request(req.getMethod(), req.getServletPath());

    try {
      MDC.put("rid", r.getId());

      res.setHeader(rid_header, r.getId());

      fc.doFilter(sreq, sres);
    } finally {
      r.setStatus(res.getStatus());
      r.setEndTime(LocalDateTime.now());
      MDC.remove("rid");
    }
  }
}
