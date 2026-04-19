package com.spry.oms.common.logging;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;

import java.util.EnumSet;

/**
 * Servlet: correlation id in MDC + response header for grep-friendly distributed logs (with Zipkin trace/span).
 */
@AutoConfiguration
@AutoConfigureOrder(Ordered.HIGHEST_PRECEDENCE)
@EnableConfigurationProperties(OmsLoggingProperties.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class OmsDistributedLoggingAutoConfiguration {

    @Bean
    public FilterRegistrationBean<CorrelationIdFilter> correlationIdFilterRegistration(
            OmsLoggingProperties properties,
            Environment environment) {
        String appName = environment.getProperty("spring.application.name", "unknown");
        CorrelationIdFilter filter = new CorrelationIdFilter(properties, appName);
        FilterRegistrationBean<CorrelationIdFilter> reg = new FilterRegistrationBean<>();
        reg.setFilter(filter);
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE);
        reg.setName("omsCorrelationIdFilter");
        reg.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST, DispatcherType.ASYNC, DispatcherType.ERROR));
        reg.addUrlPatterns("/*");
        return reg;
    }
}
