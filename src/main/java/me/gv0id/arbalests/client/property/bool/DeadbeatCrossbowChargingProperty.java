package me.gv0id.arbalests.client.property.bool;

//? if >=1.21.2 {
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
//?}
import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.item.custom.DeadbeatCrossbowItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

//? if >=1.21.2 {
public class DeadbeatCrossbowChargingProperty implements ConditionalItemModelProperty {
//?} else {
/*public class DeadbeatCrossbowChargingProperty {
*///?}

    public static final MapCodec<DeadbeatCrossbowChargingProperty> CODEC = MapCodec.unit(new DeadbeatCrossbowChargingProperty());

    public boolean get(ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity user, int seed, ItemDisplayContext modelTransformationMode) {
        return DeadbeatCrossbowItem.isCharging(stack) || DeadbeatCrossbowItem.isCharged(stack);

    }

    //? if >=1.21.2 {
    public MapCodec<DeadbeatCrossbowChargingProperty> type() {
        return CODEC;
    }
    //?}
}
