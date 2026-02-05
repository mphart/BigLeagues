package coms309;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterConfig {
  @Bean
  public FilterRegistrationBean<RequestIdFilter> requestIdFilterRegistration() {
    FilterRegistrationBean<RequestIdFilter> reg = new FilterRegistrationBean<>();
    reg.setFilter(new RequestIdFilter());
    reg.addUrlPatterns("/*");
    reg.setOrder(1);
    return reg;
  }

  @Bean
  public FilterRegistrationBean<AuthFilter> authFilterRegistration() {
    FilterRegistrationBean<AuthFilter> reg = new FilterRegistrationBean<>();
    reg.setFilter(new AuthFilter());
    reg.addUrlPatterns("/admin/*");
    reg.addUrlPatterns("/auth/session/*");
    reg.setOrder(2);
    return reg;
  }
}
