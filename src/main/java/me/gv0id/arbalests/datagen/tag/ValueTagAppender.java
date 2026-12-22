package me.gv0id.arbalests.datagen.tag;

//? if fabric {

import net.minecraft.tags.TagKey;
import java.util.function.Consumer;

/// Adds tag entries by value on every version. From 26.1 on the tag builders only take registry keys, so the
/// providers convert values to keys behind this.
public record ValueTagAppender<T>(Consumer<T> valueAdder, Consumer<TagKey<T>> tagAdder) {
    @SafeVarargs
    public final ValueTagAppender<T> add(T... values) {
        for (T value : values) {
            this.valueAdder.accept(value);
        }
        return this;
    }

    public ValueTagAppender<T> addTag(TagKey<T> tag) {
        this.tagAdder.accept(tag);
        return this;
    }
}
//?}
