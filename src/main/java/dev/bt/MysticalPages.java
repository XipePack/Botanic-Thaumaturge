package dev.bt;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class MysticalPages {
    private MysticalPages() {}

    public static JsonObject extend(JsonObject entry) {
        if (!new JsonPrimitive("botania.entry.flowers").equals(entry.get("name"))
                || !new JsonPrimitive("botania:basics").equals(entry.get("category"))) return entry;
        var pages = entry.getAsJsonArray("pages");
        for (var page : pages) {
            if (page.isJsonObject() && new JsonPrimitive("botanic_thaumaturge:diamond_reed")
                    .equals(page.getAsJsonObject().get("item"))) return entry;
        }
        try (var stream = MysticalPages.class.getResourceAsStream("/bt_mystical_pages.json")) {
            if (stream == null) throw new FileNotFoundException("bt_mystical_pages.json");
            var copy = entry.deepCopy();
            var reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            copy.getAsJsonArray("pages").addAll(JsonParser.parseReader(reader).getAsJsonArray());
            return copy;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
