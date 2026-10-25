package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.common.json.Json;
import io.github.mcseere.mcpackage.common.json.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonTest {

    @Test
    void readsNestedDocuments() {
        JsonNode json = Json.parse("{\"a\": [1, 2.5, \"x\\n\\u0041\"], \"b\": {\"c\": true, \"d\": null}}");
        assertEquals(1L, json.get("a").at(0).asLong(-1));
        assertEquals("2.5", json.get("a").at(1).text());
        assertEquals("x\nA", json.get("a").at(2).text());
        assertTrue(json.get("b").get("c").asBoolean(false));
        assertTrue(json.get("b").get("d").isMissing());
        assertTrue(json.get("missing").get("deeper").at(3).isMissing());
        assertEquals("", json.get("missing").text());
    }

    @Test
    void writesWhatItReads() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("name", "q\"uote\\");
        value.put("list", List.of(1L, true, "two"));
        String text = Json.write(value);
        assertEquals("{\"name\":\"q\\\"uote\\\\\",\"list\":[1,true,\"two\"]}", text);
        assertEquals(value, Json.parse(Json.writePretty(value)).raw());
    }

    @Test
    void rejectsInvalidJson() {
        assertThrows(IllegalArgumentException.class, () -> Json.parse("{\"a\": }"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("[1, 2] trailing"));
        assertThrows(IllegalArgumentException.class, () -> Json.parse("\"open"));
    }
}
