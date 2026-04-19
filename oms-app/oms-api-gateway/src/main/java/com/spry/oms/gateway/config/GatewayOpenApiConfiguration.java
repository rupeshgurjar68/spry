package com.spry.oms.gateway.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayOpenApiConfiguration {

    @Bean
    public OpenAPI gatewayOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("OMS API Gateway")
                        .description("Aggregated OpenAPI entrypoint; downstream specs are proxied under /swagger/{service}/")
                        .version("v1"));
    }
}
