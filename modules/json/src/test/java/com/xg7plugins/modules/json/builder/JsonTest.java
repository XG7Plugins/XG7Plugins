package com.xg7plugins.modules.json.builder;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonTest {

    @Test
    void buildsFlatObjectWithEscapedStrings() {
        String json = Json.object()
                .add("name", "hello \"world\"")
                .add("count", 42)
                .add("active", true)
                .addNull("missing")
                .toJson();

        assertEquals("{\"name\":\"hello \\\"world\\\"\",\"count\":42,\"active\":true,\"missing\":null}", json);
    }

    @Test
    void buildsNestedObjectsAndArrays() {
        String json = Json.object()
                .add("tags", Json.array().add("a").add("b").add(3))
                .add("nested", Json.object().add("inner", Json.array().add("x")))
                .toJson();

        assertEquals("{\"tags\":[\"a\",\"b\",3],\"nested\":{\"inner\":[\"x\"]}}", json);
    }

    @Test
    void buildsDiscordWebhookBodyLikeCommentCommand() {
        String json = Json.object()
                .add("content", "Uma mensagem do nosso maravilhoso Teste chegou! \uD83C\uDF1F")
                .add("embeds", Json.array().add(Json.object()
                        .add("title", "\uD83D\uDE80 Mensagem de: Teste Plugin: Demo v1.0")
                        .add("description", "**IP | PORTA:** 127.0.0.1:25565\nMensagem: Oi")
                        .add("color", 65535)
                        .add("footer", Json.object().add("text", "<3"))))
                .add("attachments", Json.array())
                .toJson();

        assertTrue(json.startsWith("{\"content\":\"Uma mensagem"));
        assertTrue(json.contains("\\uD83C\\uDF1F") || json.contains("🌟"));
        assertTrue(json.contains("\"embeds\":[{"));
        assertTrue(json.contains("\"title\""));
        assertTrue(json.contains("\"color\":65535"));
        assertTrue(json.contains("\"footer\":{\"text\":\"<3\"}"));
        assertTrue(json.contains("\"attachments\":[]"));
        assertTrue(json.contains("\\n") || json.contains("\n"));
    }

    @Test
    void escapeQuotesAndBackslashes() {
        assertEquals("\"a\\\"b\"", Json.escape("a\"b"));
        assertEquals("\"c\\\\d\"", Json.escape("c\\d"));
        assertEquals("null", Json.escape(null));
    }

    @Test
    void arrayBuilderTracksSizeAndElements() {
        Json.JsonArrayBuilder array = Json.array().add("one").add(2).add(false).addNull();
        assertEquals(4, array.size());
        assertEquals("[\"one\",2,false,null]", array.toJson());
    }

    @Test
    void objectBuilderSupportsRemoveAndContainsKey() {
        Json.JsonObjectBuilder object = Json.object().add("keep", "1").add("drop", "2");
        assertTrue(object.containsKey("keep"));
        object.remove("drop");
        assertEquals("{\"keep\":\"1\"}", object.toJson());
    }
}
