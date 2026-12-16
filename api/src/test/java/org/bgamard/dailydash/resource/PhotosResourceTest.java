package org.bgamard.dailydash.resource;

import com.sun.net.httpserver.HttpServer;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import io.quarkus.test.common.http.TestHTTPResource;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@QuarkusTestResource(PhotosResourceTest.ImmichStub.class)
class PhotosResourceTest {
    private static final String ID = "01234567-89ab-cdef-0123-456789abcdef";

    @TestHTTPResource
    URI base;

    @Test
    void startsBeforeDownloadCompletes() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(base.resolve("/photos/" + ID + "/video")).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (var stream = response.body()) {
                org.junit.jupiter.api.Assertions.assertEquals(1, stream.read());
                ImmichStub.release.countDown();
                org.junit.jupiter.api.Assertions.assertEquals(65536, stream.readAllBytes().length);
            }
        }
    }

    @Test
    void showsTodaysMemoriesOnceWithoutPrivateMetadata() {
        given().get("/photos/memories").then().statusCode(200)
                .body("id", contains("photo", ID)).body("type", contains("IMAGE", "VIDEO"))
                .body("[0].localDateTime", equalTo("2020-12-16T11:00:00Z"))
                .body("[0]", not(hasKey("originalPath")));
    }

    @Test
    void includesVideosInOrder() {
        given().get("/photos/latest").then().statusCode(200)
                .body("type", contains("IMAGE", "VIDEO")).body("[1].id", equalTo(ID));
    }

    @Test
    void streamsRequestedBytes() {
        given().header("Range", "bytes=2-5").get("/photos/" + ID + "/video").then()
                .statusCode(206).contentType("video/mp4")
                .header("Content-Range", "bytes 2-5/10").header("Accept-Ranges", "bytes")
                .header("Content-Length", "4").body(equalTo("2345"));
    }

    public static class ImmichStub implements QuarkusTestResourceLifecycleManager {
        private HttpServer server;
        static final CountDownLatch release = new CountDownLatch(1);

        public Map<String, String> start() {
            try {
                server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            server.createContext("/api/memories", exchange -> {
                try (exchange) {
                    var today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Paris"));
                    if (!("for=" + today).equals(exchange.getRequestURI().getQuery())
                            || !"test".equals(exchange.getRequestHeaders().getFirst("x-api-key"))) {
                        exchange.sendResponseHeaders(400, -1);
                        return;
                    }
                    byte[] data = """
                            [{"assets":[{"id":"photo","type":"IMAGE","originalPath":"private","localDateTime":"2020-12-16T11:00:00Z"},
                                        {"id":"%s","type":"VIDEO"}]},
                             {"assets":[{"id":"%s","type":"VIDEO"},{"id":"other","type":"OTHER"}]}]
                            """.formatted(ID, ID).getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, data.length);
                    exchange.getResponseBody().write(data);
                }
            });
            server.createContext("/api/search/metadata", exchange -> {
                try (exchange) {
                    if (new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).contains("\"type\"")) {
                        exchange.sendResponseHeaders(400, -1);
                        return;
                    }
                    byte[] data = """
                            {"assets":{"items":[{"id":"photo","type":"IMAGE"},{"id":"%s","type":"VIDEO"}]}}
                            """.formatted(ID).getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, data.length);
                    exchange.getResponseBody().write(data);
                }
            });
            server.createContext("/api/assets/" + ID + "/video/playback", exchange -> {
                try (exchange) {
                    var headers = exchange.getRequestHeaders();
                    if (headers.getFirst("Range") == null) {
                        exchange.getResponseHeaders().set("Content-Type", "video/mp4");
                        exchange.sendResponseHeaders(200, 0);
                        var out = exchange.getResponseBody();
                        out.write(1);
                        out.write(new byte[65535]);
                        out.flush();
                        try {
                            if (release.await(5, TimeUnit.SECONDS)) out.write(2);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        return;
                    }
                    if (!"test".equals(headers.getFirst("x-api-key")) || !"bytes=2-5".equals(headers.getFirst("Range"))) {
                        exchange.sendResponseHeaders(400, -1);
                        return;
                    }
                    exchange.getResponseHeaders().set("Content-Type", "video/mp4");
                    exchange.getResponseHeaders().set("Content-Range", "bytes 2-5/10");
                    exchange.getResponseHeaders().set("Accept-Ranges", "bytes");
                    exchange.sendResponseHeaders(206, 4);
                    exchange.getResponseBody().write("2345".getBytes(StandardCharsets.US_ASCII));
                }
            });
            server.start();
            return Map.of("quarkus.rest-client.immich.url", "http://127.0.0.1:" + server.getAddress().getPort(),
                    "dailydash.immich.key", "test", "dailydash.calendar.url", "http://localhost",
                    "dailydash.homeassistant.token", "test", "dailydash.googlekeep.master-token", "test",
                    "dailydash.googlekeep.node-id", "test", "dailydash.googlekeep.session-id", "test");
        }

        public void stop() {
            if (server != null) server.stop(0);
        }
    }
}
