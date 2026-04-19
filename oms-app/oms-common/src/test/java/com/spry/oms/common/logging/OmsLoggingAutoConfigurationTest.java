package com.spry.oms.common.logging;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = OmsLoggingAutoConfigurationTest.MinConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = "spring.application.name=oms-common-test"
)
class OmsLoggingAutoConfigurationTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void correlationFilterBean_registered() {
        @SuppressWarnings("unchecked")
        FilterRegistrationBean<?> reg = context.getBean("correlationIdFilterRegistration", FilterRegistrationBean.class);
        assertThat(reg.getFilter()).isInstanceOf(CorrelationIdFilter.class);
    }

    @Test
    void feignInterceptor_registered() {
        RequestInterceptor ri = context.getBean("omsCorrelationIdFeignRequestInterceptor", RequestInterceptor.class);
        ri.apply(new RequestTemplate());
    }

    @Configuration
    @Import({
            OmsDistributedLoggingAutoConfiguration.class,
            OmsFeignCorrelationAutoConfiguration.class
    })
    static class MinConfig {
    }
}
