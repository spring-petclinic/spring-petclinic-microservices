package org.springframework.samples.petclinic.api;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.cloud.config.enabled=false"
)
@AutoConfigureWebTestClient
class GatewayRetryAndCircuitBreakerTest {

    private static MockWebServer mockServer;
    private static int unreachablePort;

    @Autowired
    private WebTestClient webTestClient;

    @BeforeAll
    static void startServer() throws IOException {
        mockServer = new MockWebServer();
        mockServer.start();
        try (ServerSocket socket = new ServerSocket(0)) {
            unreachablePort = socket.getLocalPort();
        }
    }

    @AfterAll
    static void stopServer() throws IOException {
        if (mockServer != null) {
            mockServer.close();
        }
    }

    @DynamicPropertySource
    static void overrideRoutes(DynamicPropertyRegistry registry) {
        String baseUrl = mockServer.url("/").toString();
        registry.add("spring.cloud.gateway.server.webflux.routes[0].id", () -> "customers-test");
        registry.add("spring.cloud.gateway.server.webflux.routes[0].uri", () -> baseUrl);
        registry.add("spring.cloud.gateway.server.webflux.routes[0].predicates[0]", () -> "Path=/api/customer/**");
        registry.add("spring.cloud.gateway.server.webflux.routes[0].filters[0]", () -> "StripPrefix=2");

        registry.add("spring.cloud.gateway.server.webflux.routes[1].id", () -> "unreachable-test");
        registry.add("spring.cloud.gateway.server.webflux.routes[1].uri", () -> "http://127.0.0.1:" + unreachablePort);
        registry.add("spring.cloud.gateway.server.webflux.routes[1].predicates[0]", () -> "Path=/api/vet/**");
        registry.add("spring.cloud.gateway.server.webflux.routes[1].filters[0]", () -> "StripPrefix=2");
    }

    @Test
    void retriesPostRequestOnServiceUnavailable() throws InterruptedException {
        int initialCount = mockServer.getRequestCount();
        mockServer.enqueue(new MockResponse.Builder().code(HttpStatus.SERVICE_UNAVAILABLE.value()).build());
        mockServer.enqueue(new MockResponse.Builder()
            .code(HttpStatus.OK.value())
            .addHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .body("{\"id\":1}")
            .build());

        webTestClient.post()
            .uri("/api/customer/owners")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{\"firstName\":\"Jane\"}")
            .exchange()
            .expectStatus().isOk()
            .expectBody().jsonPath("$.id").isEqualTo(1);

        assertEquals(2, mockServer.getRequestCount() - initialCount);
        RecordedRequest first = mockServer.takeRequest(1, TimeUnit.SECONDS);
        RecordedRequest second = mockServer.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(first);
        assertNotNull(second);
        assertEquals("POST", first.getMethod());
        assertEquals("/owners", first.getPath());
        assertEquals("{\"firstName\":\"Jane\"}", first.getBody().readUtf8());
        assertEquals("POST", second.getMethod());
        assertEquals("/owners", second.getPath());
        assertEquals("{\"firstName\":\"Jane\"}", second.getBody().readUtf8());
    }

    @Test
    void doesNotRetryPostBeyondConfiguredLimit() throws InterruptedException {
        int initialCount = mockServer.getRequestCount();
        mockServer.enqueue(new MockResponse.Builder().code(HttpStatus.SERVICE_UNAVAILABLE.value()).build());
        mockServer.enqueue(new MockResponse.Builder().code(HttpStatus.SERVICE_UNAVAILABLE.value()).build());

        webTestClient.post()
            .uri("/api/customer/owners")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{\"firstName\":\"Jane\"}")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        assertEquals(2, mockServer.getRequestCount() - initialCount);
        assertNotNull(mockServer.takeRequest(1, TimeUnit.SECONDS));
        assertNotNull(mockServer.takeRequest(1, TimeUnit.SECONDS));
    }

    @Test
    void doesNotRetryGetRequestOnServiceUnavailable() throws InterruptedException {
        int initialCount = mockServer.getRequestCount();
        mockServer.enqueue(new MockResponse.Builder().code(HttpStatus.SERVICE_UNAVAILABLE.value()).build());

        webTestClient.get()
            .uri("/api/customer/owners")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        assertEquals(1, mockServer.getRequestCount() - initialCount);
        RecordedRequest request = mockServer.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(request);
        assertEquals("GET", request.getMethod());
        assertEquals("/owners", request.getPath());
    }

    @Test
    void forwardsToFallbackWhenDownstreamIsUnreachable() {
        webTestClient.get()
            .uri("/api/vet/vets")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
            .expectBody(String.class)
            .isEqualTo("The requested service is currently unavailable. Please try again later.");
    }
}
