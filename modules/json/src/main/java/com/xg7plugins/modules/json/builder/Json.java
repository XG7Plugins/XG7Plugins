package com.xg7plugins.modules.json.builder;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Json {

    private static final Gson GSON = new GsonBuilder()
            .disableHtmlEscaping()
            .serializeNulls()
            .create();

    private Json() {
    }

    public static JsonObjectBuilder object() {
        return new JsonObjectBuilder();
    }

    public static JsonArrayBuilder array() {
        return new JsonArrayBuilder();
    }

    public static String escape(String value) {
        if (value == null) return "null";
        return GSON.toJson(value);
    }

    public static final class JsonObjectBuilder {
        private final Map<String, Object> entries = new LinkedHashMap<>();

        public JsonObjectBuilder add(String key, String value) {
            entries.put(key, value);
            return this;
        }

        public JsonObjectBuilder add(String key, Number value) {
            entries.put(key, value);
            return this;
        }

        public JsonObjectBuilder add(String key, Boolean value) {
            entries.put(key, value);
            return this;
        }

        public JsonObjectBuilder add(String key, JsonArrayBuilder value) {
            entries.put(key, value);
            return this;
        }

        public JsonObjectBuilder add(String key, JsonObjectBuilder value) {
            entries.put(key, value);
            return this;
        }

        public JsonObjectBuilder addNull(String key) {
            entries.put(key, null);
            return this;
        }

        public JsonObjectBuilder remove(String key) {
            entries.remove(key);
            return this;
        }

        public boolean containsKey(String key) {
            return entries.containsKey(key);
        }

        public Map<String, Object> entries() {
            return entries;
        }

        public String toJson() {
            return GSON.toJson(toMap());
        }

        Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : entries.entrySet()) {
                map.put(entry.getKey(), unwrap(entry.getValue()));
            }
            return map;
        }
    }

    public static final class JsonArrayBuilder {
        private final List<Object> elements = new ArrayList<>();

        public JsonArrayBuilder add(String value) {
            elements.add(value);
            return this;
        }

        public JsonArrayBuilder add(Number value) {
            elements.add(value);
            return this;
        }

        public JsonArrayBuilder add(Boolean value) {
            elements.add(value);
            return this;
        }

        public JsonArrayBuilder add(JsonObjectBuilder value) {
            elements.add(value);
            return this;
        }

        public JsonArrayBuilder add(JsonArrayBuilder value) {
            elements.add(value);
            return this;
        }

        public JsonArrayBuilder addNull() {
            elements.add(null);
            return this;
        }

        public int size() {
            return elements.size();
        }

        public List<Object> elements() {
            return elements;
        }

        public String toJson() {
            return GSON.toJson(toList());
        }

        List<Object> toList() {
            List<Object> list = new ArrayList<>();
            for (Object element : elements) {
                list.add(unwrap(element));
            }
            return list;
        }
    }

    private static Object unwrap(Object value) {
        if (value instanceof JsonObjectBuilder) {
            return ((JsonObjectBuilder) value).toMap();
        }
        if (value instanceof JsonArrayBuilder) {
            return ((JsonArrayBuilder) value).toList();
        }
        return value;
    }
}
