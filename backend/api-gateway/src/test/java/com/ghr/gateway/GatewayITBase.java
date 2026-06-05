package com.ghr.gateway;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Base for gateway integration tests. Starts a singleton JDK {@link HttpServer} as the downstream
 * (tracker stand-in): it records every proxied request and returns a canned 200 with cache headers.
 * The {@code ghr.gateway.tracker-uri} route target is pointed at this stub. No WireMock dependency.
 */
public abstract class GatewayITBase {

    public record RecordedRequest(String method, String path, Headers headers) { }

    protected static final List<RecordedRequest> RECEIVED = new CopyOnWriteArrayList<>();
    static final HttpServer DOWNSTREAM;
    static final String BODY = "stub-ok";

    static {
        try {
            DOWNSTREAM = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            DOWNSTREAM.createContext("/", exchange -> {
                exchange.getRequestBody().readAllBytes();
                RECEIVED.add(new RecordedRequest(
                        exchange.getRequestMethod(),
                        exchange.getRequestURI().toString(),
                        exchange.getRequestHeaders()));
                byte[] bytes = BODY.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Cache-Control", "public, max-age=300");
                exchange.getResponseHeaders().add("ETag", "\"stub-etag\"");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            });
            DOWNSTREAM.start();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void downstreamRoute(DynamicPropertyRegistry registry) {
        registry.add("ghr.gateway.tracker-uri",
                () -> "http://127.0.0.1:" + DOWNSTREAM.getAddress().getPort());
        registry.add("ghr.gateway.watchlist-uri",
                () -> "http://127.0.0.1:" + DOWNSTREAM.getAddress().getPort());
    }

    @BeforeEach
    void clearReceived() {
        RECEIVED.clear();
    }
}
