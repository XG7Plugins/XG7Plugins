package com.xg7plugins.api.utils.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

@AllArgsConstructor
@Getter
public class HTTPResponse {

    private final String content;
    private final byte[] contentBytes;
    private final int statusCode;
    private final String statusMessage;

    public JsonObject getJson() {
        return JsonParser.parseString(content).getAsJsonObject();
    }

    public InputStream getInputStream() {
        return new ByteArrayInputStream(contentBytes);
    }

    public <T> T getObject(Class<T> clazz) {
        return new Gson().fromJson(content, clazz);
    }

}
