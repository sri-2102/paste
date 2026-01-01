package com.pastebin;

import com.pastebin.dto.*;
import com.pastebin.entity.Paste;
import com.pastebin.repository.PasteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"test.mode=1"}
)
class PastebinApplicationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private PasteRepository pasteRepository;

    private String baseUrl;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port;
        pasteRepository.deleteAll();
    }

    @Test
    void healthCheckReturnsCorrectStatusAndJson() {
        ResponseEntity<HealthResponse> response = restTemplate.getForEntity(
                baseUrl + "/api/healthz",
                HealthResponse.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isOk());
    }

    @Test
    void createPasteReturnsValidJson() {
        CreatePasteRequest request = new CreatePasteRequest();
        request.setContent("Test content");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-test-now-ms", String.valueOf(System.currentTimeMillis()));

        HttpEntity<CreatePasteRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<CreatePasteResponse> response = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity,
                CreatePasteResponse.class
        );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getId());
        assertTrue(response.getBody().getUrl().startsWith("/p/"));
    }

    @Test
    void createAndRetrievePaste() {
        CreatePasteRequest request = new CreatePasteRequest();
        request.setContent("Hello World");

        long currentTime = System.currentTimeMillis();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-test-now-ms", String.valueOf(currentTime));

        HttpEntity<CreatePasteRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<CreatePasteResponse> createResponse = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity,
                CreatePasteResponse.class
        );

        assertEquals(HttpStatus.CREATED, createResponse.getStatusCode());
        String pasteId = createResponse.getBody().getId();

        HttpHeaders getHeaders = new HttpHeaders();
        getHeaders.set("x-test-now-ms", String.valueOf(currentTime));
        HttpEntity<Void> getEntity = new HttpEntity<>(getHeaders);

        ResponseEntity<PasteResponse> getResponse = restTemplate.exchange(
                baseUrl + "/api/pastes/" + pasteId,
                HttpMethod.GET,
                getEntity,
                PasteResponse.class
        );

        assertEquals(HttpStatus.OK, getResponse.getStatusCode());
        assertEquals("Hello World", getResponse.getBody().getContent());
        assertNull(getResponse.getBody().getRemaining_views());
        assertNull(getResponse.getBody().getExpires_at());
    }

    @Test
    void viewLimitEnforced() {
        CreatePasteRequest request = new CreatePasteRequest();
        request.setContent("Limited views");
        request.setMax_views(2);

        long currentTime = System.currentTimeMillis();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-test-now-ms", String.valueOf(currentTime));

        HttpEntity<CreatePasteRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<CreatePasteResponse> createResponse = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity,
                CreatePasteResponse.class
        );

        String pasteId = createResponse.getBody().getId();

        HttpHeaders getHeaders = new HttpHeaders();
        getHeaders.set("x-test-now-ms", String.valueOf(currentTime));
        HttpEntity<Void> getEntity = new HttpEntity<>(getHeaders);

        // First view
        ResponseEntity<PasteResponse> response1 = restTemplate.exchange(
                baseUrl + "/api/pastes/" + pasteId,
                HttpMethod.GET,
                getEntity,
                PasteResponse.class
        );
        assertEquals(HttpStatus.OK, response1.getStatusCode());
        assertEquals(1, response1.getBody().getRemaining_views());

        // Second view
        ResponseEntity<PasteResponse> response2 = restTemplate.exchange(
                baseUrl + "/api/pastes/" + pasteId,
                HttpMethod.GET,
                getEntity,
                PasteResponse.class
        );
        assertEquals(HttpStatus.OK, response2.getStatusCode());
        assertEquals(0, response2.getBody().getRemaining_views());

        // Third view should fail
        ResponseEntity<ErrorResponse> response3 = restTemplate.exchange(
                baseUrl + "/api/pastes/" + pasteId,
                HttpMethod.GET,
                getEntity,
                ErrorResponse.class
        );
        assertEquals(HttpStatus.NOT_FOUND, response3.getStatusCode());
    }

    @Test
    void ttlEnforced() {
        CreatePasteRequest request = new CreatePasteRequest();
        request.setContent("Expires soon");
        request.setTtl_seconds(5);

        long currentTime = System.currentTimeMillis();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-test-now-ms", String.valueOf(currentTime));

        HttpEntity<CreatePasteRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<CreatePasteResponse> createResponse = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity,
                CreatePasteResponse.class
        );

        String pasteId = createResponse.getBody().getId();

        // Access before expiration
        HttpHeaders getHeaders1 = new HttpHeaders();
        getHeaders1.set("x-test-now-ms", String.valueOf(currentTime + 2000));
        HttpEntity<Void> getEntity1 = new HttpEntity<>(getHeaders1);

        ResponseEntity<PasteResponse> response1 = restTemplate.exchange(
                baseUrl + "/api/pastes/" + pasteId,
                HttpMethod.GET,
                getEntity1,
                PasteResponse.class
        );
        assertEquals(HttpStatus.OK, response1.getStatusCode());

        // Access after expiration
        HttpHeaders getHeaders2 = new HttpHeaders();
        getHeaders2.set("x-test-now-ms", String.valueOf(currentTime + 6000));
        HttpEntity<Void> getEntity2 = new HttpEntity<>(getHeaders2);

        ResponseEntity<ErrorResponse> response2 = restTemplate.exchange(
                baseUrl + "/api/pastes/" + pasteId,
                HttpMethod.GET,
                getEntity2,
                ErrorResponse.class
        );
        assertEquals(HttpStatus.NOT_FOUND, response2.getStatusCode());
    }

    @Test
    void combinedConstraintsFirstTriggers() {
        CreatePasteRequest request = new CreatePasteRequest();
        request.setContent("Combined constraints");
        request.setTtl_seconds(10);
        request.setMax_views(5);

        long currentTime = System.currentTimeMillis();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-test-now-ms", String.valueOf(currentTime));

        HttpEntity<CreatePasteRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<CreatePasteResponse> createResponse = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity,
                CreatePasteResponse.class
        );

        String pasteId = createResponse.getBody().getId();

        // Trigger TTL first (before reaching max views)
        HttpHeaders getHeaders = new HttpHeaders();
        getHeaders.set("x-test-now-ms", String.valueOf(currentTime + 11000));
        HttpEntity<Void> getEntity = new HttpEntity<>(getHeaders);

        ResponseEntity<ErrorResponse> response = restTemplate.exchange(
                baseUrl + "/api/pastes/" + pasteId,
                HttpMethod.GET,
                getEntity,
                ErrorResponse.class
        );
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void invalidInputReturns400() {
        // Empty content
        CreatePasteRequest request1 = new CreatePasteRequest();
        request1.setContent("");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<CreatePasteRequest> entity1 = new HttpEntity<>(request1, headers);

        ResponseEntity<ErrorResponse> response1 = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity1,
                ErrorResponse.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, response1.getStatusCode());

        // Invalid TTL
        CreatePasteRequest request2 = new CreatePasteRequest();
        request2.setContent("Valid content");
        request2.setTtl_seconds(0);

        HttpEntity<CreatePasteRequest> entity2 = new HttpEntity<>(request2, headers);

        ResponseEntity<ErrorResponse> response2 = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity2,
                ErrorResponse.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, response2.getStatusCode());

        // Invalid max views
        CreatePasteRequest request3 = new CreatePasteRequest();
        request3.setContent("Valid content");
        request3.setMax_views(0);

        HttpEntity<CreatePasteRequest> entity3 = new HttpEntity<>(request3, headers);

        ResponseEntity<ErrorResponse> response3 = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity3,
                ErrorResponse.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, response3.getStatusCode());
    }

    @Test
    void nonExistentPasteReturns404() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("x-test-now-ms", String.valueOf(System.currentTimeMillis()));
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<ErrorResponse> response = restTemplate.exchange(
                baseUrl + "/api/pastes/nonexistent",
                HttpMethod.GET,
                entity,
                ErrorResponse.class
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
    }

    @Test
    void htmlEndpointReturnsHtml() {
        CreatePasteRequest request = new CreatePasteRequest();
        request.setContent("HTML test");

        long currentTime = System.currentTimeMillis();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-test-now-ms", String.valueOf(currentTime));

        HttpEntity<CreatePasteRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<CreatePasteResponse> createResponse = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity,
                CreatePasteResponse.class
        );

        String pasteId = createResponse.getBody().getId();

        HttpHeaders getHeaders = new HttpHeaders();
        getHeaders.set("x-test-now-ms", String.valueOf(currentTime));
        HttpEntity<Void> getEntity = new HttpEntity<>(getHeaders);

        ResponseEntity<String> htmlResponse = restTemplate.exchange(
                baseUrl + "/p/" + pasteId,
                HttpMethod.GET,
                getEntity,
                String.class
        );

        assertEquals(HttpStatus.OK, htmlResponse.getStatusCode());
        assertTrue(htmlResponse.getHeaders().getContentType().includes(MediaType.TEXT_HTML));
        assertTrue(htmlResponse.getBody().contains("HTML test"));
    }

    @Test
    void htmlEndpointEscapesContent() {
        CreatePasteRequest request = new CreatePasteRequest();
        request.setContent("<script>alert('XSS')</script>");

        long currentTime = System.currentTimeMillis();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-test-now-ms", String.valueOf(currentTime));

        HttpEntity<CreatePasteRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<CreatePasteResponse> createResponse = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity,
                CreatePasteResponse.class
        );

        String pasteId = createResponse.getBody().getId();

        HttpHeaders getHeaders = new HttpHeaders();
        getHeaders.set("x-test-now-ms", String.valueOf(currentTime));
        HttpEntity<Void> getEntity = new HttpEntity<>(getHeaders);

        ResponseEntity<String> htmlResponse = restTemplate.exchange(
                baseUrl + "/p/" + pasteId,
                HttpMethod.GET,
                getEntity,
                String.class
        );

        assertEquals(HttpStatus.OK, htmlResponse.getStatusCode());
        assertTrue(htmlResponse.getBody().contains("&lt;script&gt;"));
        assertFalse(htmlResponse.getBody().contains("<script>alert"));
    }

    @Test
    void concurrentViewsNoNegativeCount() throws InterruptedException {
        CreatePasteRequest request = new CreatePasteRequest();
        request.setContent("Concurrent test");
        request.setMax_views(10);

        long currentTime = System.currentTimeMillis();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-test-now-ms", String.valueOf(currentTime));

        HttpEntity<CreatePasteRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<CreatePasteResponse> createResponse = restTemplate.postForEntity(
                baseUrl + "/api/pastes",
                entity,
                CreatePasteResponse.class
        );

        String pasteId = createResponse.getBody().getId();

        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    HttpHeaders getHeaders = new HttpHeaders();
                    getHeaders.set("x-test-now-ms", String.valueOf(currentTime));
                    HttpEntity<Void> getEntity = new HttpEntity<>(getHeaders);

                    ResponseEntity<PasteResponse> response = restTemplate.exchange(
                            baseUrl + "/api/pastes/" + pasteId,
                            HttpMethod.GET,
                            getEntity,
                            PasteResponse.class
                    );

                    if (response.getStatusCode() == HttpStatus.OK) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Expected for some threads
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        // Should have exactly 10 successful views
        assertEquals(10, successCount.get());

        // Verify the paste is now expired
        Paste paste = pasteRepository.findById(pasteId).orElse(null);
        assertNotNull(paste);
        assertEquals(10, paste.getViewCount());
    }
}
