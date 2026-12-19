package com.xg7plugins.api.utils.http;

import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.time.Time;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class HTTPRequest {

    private static final int BUFFER_SIZE = 8192;
    private static final String USER_AGENT = "XG7Plugins/2.0 (https://github.com/XG7Plugins)";

    private final String url;
    private final HTTPMethod method;
    private final List<Pair<String, String>> headers;
    private final String body;

    public HTTPRequest(String url, HTTPMethod method, List<Pair<String, String>> headers, String body) {
        this.url = url;
        this.method = method;
        this.headers = headers == null ? new ArrayList<>() : new ArrayList<>(headers);
        this.body = body;
    }

    public HTTPResponse send() throws IOException {
        HttpURLConnection connection = openConnection();
        try {
            int statusCode = connection.getResponseCode();
            String statusMessage = connection.getResponseMessage();
            InputStream input = statusCode >= 400 ? connection.getErrorStream() : connection.getInputStream();

            byte[] bytes = readAll(input);
            String content = new String(bytes, StandardCharsets.UTF_8);

            return new HTTPResponse(content, bytes, statusCode, statusMessage);
        } finally {
            connection.disconnect();
        }
    }

    private HttpURLConnection openConnection() throws IOException {
        URL target = new URL(this.url);
        HttpURLConnection connection = (HttpURLConnection) target.openConnection();
        connection.setRequestMethod(method.name());
        connection.setRequestProperty("User-Agent", USER_AGENT);
        connection.setRequestProperty("Accept", "*/*");

        int timeout = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, HTTP.getDefaultTimeout().toMilliseconds()));
        connection.setConnectTimeout(timeout);
        connection.setReadTimeout(timeout);

        for (Pair<String, String> header : headers) {
            if (header != null) connection.setRequestProperty(header.getFirst(), header.getSecond());
        }

        if (body != null && !body.isEmpty()) {
            connection.setDoOutput(true);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }

        return connection;
    }

    private byte[] readAll(InputStream input) throws IOException {
        if (input == null) return new byte[0];

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream in = input) {
            byte[] data = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(data)) != -1) {
                buffer.write(data, 0, read);
            }
        }
        return buffer.toByteArray();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {

        private String url;
        private HTTPMethod method;
        private List<Pair<String, String>> headers = new ArrayList<>();
        private String body = "";

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder method(HTTPMethod method) {
            this.method = method;
            return this;
        }

        public Builder headers(List<Pair<String, String>> headers) {
            this.headers = headers;
            return this;
        }

        public Builder body(String body) {
            this.body = body;
            return this;
        }

        public HTTPRequest build() {
            if (url == null || method == null) {
                throw new IllegalArgumentException("URL and method must be set");
            }
            return new HTTPRequest(url, method, headers, body);
        }

    }

}
