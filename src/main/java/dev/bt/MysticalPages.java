package dev.bt;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public final class MysticalPages {
   private MysticalPages() {
   }

   public static JsonObject extend(JsonObject var0) {
      if (new JsonPrimitive("botania.entry.flowers").equals(var0.get("name")) && new JsonPrimitive("botania:basics").equals(var0.get("category"))) {
         for (JsonElement var3 : var0.getAsJsonArray("pages")) {
            if (var3.isJsonObject() && new JsonPrimitive("botanic_thaumaturge:diamond_reed").equals(var3.getAsJsonObject().get("item"))) {
               return var0;
            }
         }

         try {
            JsonObject var5;
            try (InputStream var9 = MysticalPages.class.getResourceAsStream("/bt_mystical_pages.json")) {
               if (var9 == null) {
                  throw new FileNotFoundException("bt_mystical_pages.json");
               }

               JsonObject var10 = var0.deepCopy();
               InputStreamReader var4 = new InputStreamReader(var9, StandardCharsets.UTF_8);
               var10.getAsJsonArray("pages").addAll(JsonParser.parseReader(var4).getAsJsonArray());
               var5 = var10;
            }

            return var5;
         } catch (IOException var8) {
            throw new UncheckedIOException(var8);
         }
      } else {
         return var0;
      }
   }
}
