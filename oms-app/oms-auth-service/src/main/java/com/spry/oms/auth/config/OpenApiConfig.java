package com.spry.oms.auth.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * When the OpenAPI document is fetched through the API gateway, Spring would otherwise infer
 * {@code servers} from the proxied request (e.g. {@code http://auth-service:8090}), which the
 * browser cannot call. Pin the public base URL so Swagger &quot;Try it out&quot; hits the gateway.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI authOpenApi(
            @Value("${oms.open-api.server-url:http://localhost:8080}") String serverUrl) {
        return new OpenAPI()
                .servers(
                    List.of(
                        new Server()
                        .url(serverUrl)
                        .description("Public base URL (use gateway when aggregating Swagger)")));
    }
}
