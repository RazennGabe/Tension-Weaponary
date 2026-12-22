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

/// Whether a Copper Disc stack is a Revengeful Disc (drawn dark).
//? if >=1.21.4 {
public class CopperDiscRevengefulProperty implements ConditionalItemModelProperty {
//?} else {
/*public class CopperDiscRevengefulProperty {
*///?}

    public static final MapCodec<CopperDiscRevengefulProperty> CODEC = MapCodec.unit(new CopperDiscRevengefulProperty());

    public boolean get(ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity user, int seed, ItemDisplayContext modelTransformationMode) {
        return me.gv0id.arbalests.entity.projectile.CosmicDiscs.isRevengeful(stack);
    }

    //? if >=1.21.4 {
    public MapCodec<CopperDiscRevengefulProperty> type() {
        return CODEC;
    }
    //?}
}
