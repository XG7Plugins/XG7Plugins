package com.xg7plugins.api.utils.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.time.Time;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HTTPTest {

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        HTTP.setDefaultTimeout(Time.seconds(10));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (server != null) server.stop(0);
        HTTP.setDefaultTimeout(Time.seconds(10));
    }

    @Test
    void sendsGetWithHeadersAndParsesJson() throws Exception {
        server.createContext("/get", exchange -> {
            assertEquals("value", exchange.getRequestHeaders().getFirst("X-Test"));
            respond(exchange, 200, "{\"ok\":true}");
        });

        HTTPResponse response = HTTP.get(baseUrl + "/get",
                Collections.singletonList(new Pair<>("X-Test", "value")));

        assertEquals(200, response.getStatusCode());
        assertEquals("{\"ok\":true}", response.getContent());
        assertEquals(true, response.getJson().get("ok").getAsBoolean());
    }

    @Test
    void sendsPostBody() throws Exception {
        server.createContext("/post", exchange -> {
            assertEquals("POST", exchange.getRequestMethod());
            respond(exchange, 201, readBody(exchange));
        });

        HTTPResponse response = HTTP.post(baseUrl + "/post", "body", Arrays.asList(new Pair<>("X-Test", "1")));

        assertEquals(201, response.getStatusCode());
        assertEquals("body", response.getContent());
    }

    @Test
    void readsErrorResponseContent() throws Exception {
        server.createContext("/error", exchange -> respond(exchange, 404, "missing"));

        HTTPResponse response = HTTP.delete(baseUrl + "/error");

        assertEquals(404, response.getStatusCode());
        assertEquals("missing", response.getContent());
    }

    @Test
    void rejectsInvalidRequest() {
        assertThrows(IllegalArgumentException.class, () -> HTTPRequest.builder().url("http://localhost").build());
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = exchange.getRequestBody()) {
            byte[] buffer = new byte[1024];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

}
