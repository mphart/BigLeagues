package coms309;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

@Component
class RequestIdFilter implements Filter {

  public static final String rid_header = "X-Request-ID";

  @Override
  public void doFilter(ServletRequest sreq, ServletResponse sres, FilterChain fc) throws ServletException, IOException {
    HttpServletRequest req = (HttpServletRequest) sreq;
    HttpServletResponse res = (HttpServletResponse) sres;

    String rid = req.getHeader(rid_header);
    if (rid == null || rid.isEmpty()) {
      rid = UUID.randomUUID().toString();
    }

    try {
      MDC.put("rid", rid);

      res.setHeader(rid_header, rid);

      fc.doFilter(sreq, sres);
    } finally {
      MDC.remove("rid");
    }
  }
}
