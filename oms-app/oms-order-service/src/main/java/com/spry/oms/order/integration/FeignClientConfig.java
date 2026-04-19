package com.spry.oms.order.integration;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Propagates end-user JWT to downstream services (BFF-style trust boundary).
 */
@Configuration
public class FeignClientConfig {

    @Bean
    public RequestInterceptor authorizationPropagatingInterceptor() {
        return requestTemplate -> {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                String auth = attrs.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (auth != null) {
                    requestTemplate.header(HttpHeaders.AUTHORIZATION, auth);
                }
            }
        };
    }
}
