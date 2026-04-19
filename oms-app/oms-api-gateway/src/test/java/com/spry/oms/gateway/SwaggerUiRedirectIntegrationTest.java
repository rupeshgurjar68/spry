package com.spry.oms.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.hamcrest.Matchers.containsString;

/**
 * Aggregated Swagger UI is served at {@code /swagger-ui/index.html} (springdoc WebFlux; assets under {@code /swagger-ui/webjars/**}).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@TestPropertySource(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
class SwaggerUiRedirectIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void swaggerUiIndexEntryDoesNotRedirectLoop() {
        webTestClient.get().uri("/swagger-ui/index.html")
                .exchange()
                .expectStatus().isFound()
                .expectHeader().value("Location", containsString("/swagger-ui/webjars/"));
    }

    @Test
    void legacySwaggerUiHtmlIsNotTheGatewayEntrypoint() {
        webTestClient.get().uri("/swagger-ui.html")
                .exchange()
                .expectStatus().isNotFound();
    }
}
