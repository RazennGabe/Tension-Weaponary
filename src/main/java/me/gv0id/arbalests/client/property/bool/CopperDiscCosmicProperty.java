package me.gv0id.arbalests.client.property.bool;

//? if >=1.21.4 {
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
//?}
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/// Whether a Copper Disc stack is drawn as the cosmic disc: the stacks a cosmic disc's renderer draws (see `mark`).
//? if >=1.21.4 {
public class CopperDiscCosmicProperty implements ConditionalItemModelProperty {
//?} else {
/*public class CopperDiscCosmicProperty {
*///?}

    public static final MapCodec<CopperDiscCosmicProperty> CODEC = MapCodec.unit(new CopperDiscCosmicProperty());

    /// Stacks drawn as the cosmic disc (by identity; weak, so they go with whoever holds them).
    private static final Set<ItemStack> COSMIC = Collections.newSetFromMap(new WeakHashMap<>());

    /// A copy of the stack that draws as the cosmic disc.
    public static ItemStack mark(ItemStack stack) {
        ItemStack copy = stack.copy();
        COSMIC.add(copy);
        return copy;
    }

    public boolean get(ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity user, int seed, ItemDisplayContext modelTransformationMode) {
        // (a Cosmic Disc always is)
        return COSMIC.contains(stack) || me.gv0id.arbalests.entity.projectile.CosmicDiscs.is(stack);
    }

    //? if >=1.21.4 {
    public MapCodec<CopperDiscCosmicProperty> type() {
        return CODEC;
    }
    //?}
}
