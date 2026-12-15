package dev.bt.mixin;

import com.google.gson.JsonObject;
import dev.bt.MysticalPages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Patchouli parses pages before building item bookmarks and its search index.
@Mixin(targets="vazkii.patchouli.client.book.BookEntry", remap=false)
abstract class MysticalFlowersMixin {
    @ModifyArg(method="<init>", at=@At(value="INVOKE",
        target="Lnet/minecraft/util/GsonHelper;getAsJsonArray(Lcom/google/gson/JsonObject;Ljava/lang/String;)Lcom/google/gson/JsonArray;"),
        index=0, remap=false, require=1)
    private static JsonObject bt$extendFlowers(JsonObject entry) {
        return MysticalPages.extend(entry);
    }
}
