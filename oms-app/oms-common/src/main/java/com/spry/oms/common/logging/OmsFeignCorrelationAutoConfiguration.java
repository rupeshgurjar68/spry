package com.spry.oms.common.logging;

import feign.RequestInterceptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Forwards {@link CorrelationIdConstants#HEADER} on Feign calls (e.g. order/catalog → customer) when OpenFeign is present.
 */
@AutoConfiguration
@ConditionalOnClass(name = "org.springframework.cloud.openfeign.FeignClient")
@EnableConfigurationProperties(OmsLoggingProperties.class)
public class OmsFeignCorrelationAutoConfiguration {

    @Bean
    public RequestInterceptor omsCorrelationIdFeignRequestInterceptor(OmsLoggingProperties properties) {
        return requestTemplate -> {
            if (!properties.getCorrelation().isEnabled()) {
                return;
            }
            var c = properties.getCorrelation();
            String mdcKey = c.getMdcKey();
            String headerName = c.getHeader();
            String cid = org.slf4j.MDC.get(mdcKey);
            if (cid == null || cid.isBlank()) {
                var attrs = RequestContextHolder.getRequestAttributes();
                if (attrs instanceof ServletRequestAttributes servletAttrs) {
                    String h = servletAttrs.getRequest().getHeader(headerName);
                    if (h != null && !h.isBlank()) {
                        cid = h.trim();
                    }
                }
            }
            if (cid != null && !cid.isBlank()) {
                requestTemplate.header(headerName, cid);
            }
        };
    }
}
