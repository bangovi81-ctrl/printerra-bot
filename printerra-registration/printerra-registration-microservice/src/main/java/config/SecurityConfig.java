package config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import security.InternalRequestFilter;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {
    @Bean
    public FilterRegistrationBean<InternalRequestFilter> internalRequestFilter(
            @Value("${app.security.authorization-token}") String authorizationToken,
            @Value("${app.security.orders-token}") String ordersToken
    ) {
        var registration = new FilterRegistrationBean<InternalRequestFilter>();
        registration.setFilter(new InternalRequestFilter(authorizationToken, ordersToken));
        registration.addUrlPatterns("/internal/*");
        registration.setOrder(1);
        return registration;
    }
}
