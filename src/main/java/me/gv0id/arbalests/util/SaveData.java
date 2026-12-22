package me.gv0id.arbalests.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.11 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?} else {
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
//?}

/// Entity save data that works with raw NBT (up to 1.21.5) and ValueInput/ValueOutput (1.21.6+).
public final class SaveData {
    //? if >=1.21.11 {
    /*private final ValueInput in;
    private final ValueOutput out;

    private SaveData(ValueInput in, ValueOutput out) {
        this.in = in;
        this.out = out;
    }

    public static SaveData of(ValueInput in) {
        return new SaveData(in, null);
    }

    public static SaveData of(ValueOutput out) {
        return new SaveData(null, out);
    }

    public float getFloat(String key, float fallback) {
        return in.getFloatOr(key, fallback);
    }

    public int getInt(String key, int fallback) {
        return in.getIntOr(key, fallback);
    }

    public boolean getBoolean(String key, boolean fallback) {
        return in.getBooleanOr(key, fallback);
    }

    public ItemStack getStack(String key) {
        return in.read(key, ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    public void putFloat(String key, float value) {
        out.putFloat(key, value);
    }

    public void putInt(String key, int value) {
        out.putInt(key, value);
    }

    public void putBoolean(String key, boolean value) {
        out.putBoolean(key, value);
    }

    public void putStack(String key, ItemStack stack) {
        if (!stack.isEmpty()) out.store(key, ItemStack.CODEC, stack);
    }
    *///?} else {
    private final CompoundTag tag;
    private final HolderLookup.Provider lookup;

    private SaveData(CompoundTag tag, HolderLookup.Provider lookup) {
        this.tag = tag;
        this.lookup = lookup;
    }

    public static SaveData of(CompoundTag tag, HolderLookup.Provider lookup) {
        return new SaveData(tag, lookup);
    }

    public float getFloat(String key, float fallback) {
        //? if >=1.21.5 {
        /*return tag.getFloatOr(key, fallback);
        *///?} else {
        return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getFloat(key) : fallback;
        //?}
    }

    public int getInt(String key, int fallback) {
        //? if >=1.21.5 {
        /*return tag.getIntOr(key, fallback);
        *///?} else {
        return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getInt(key) : fallback;
        //?}
    }

    public boolean getBoolean(String key, boolean fallback) {
        //? if >=1.21.5 {
        /*return tag.getBooleanOr(key, fallback);
        *///?} else {
        return tag.contains(key, Tag.TAG_BYTE) ? tag.getBoolean(key) : fallback;
        //?}
    }

    public ItemStack getStack(String key) {
        //? if >=1.21.5 {
        /*return tag.getCompound(key).flatMap(compound -> ItemStack.parse(lookup, compound)).orElse(ItemStack.EMPTY);
        *///?} else {
        return tag.contains(key, Tag.TAG_COMPOUND)
                ? ItemStack.parse(lookup, tag.getCompound(key)).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        //?}
    }

    public void putFloat(String key, float value) {
        tag.putFloat(key, value);
    }

    public void putInt(String key, int value) {
        tag.putInt(key, value);
    }

    public void putBoolean(String key, boolean value) {
        tag.putBoolean(key, value);
    }

    public void putStack(String key, ItemStack stack) {
        if (!stack.isEmpty()) tag.put(key, stack.save(lookup));
    }
    //?}
}
