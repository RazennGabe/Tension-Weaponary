package me.gv0id.arbalests.client.property.numeric;

//? if >=1.21.2 {
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
//?}
import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.item.custom.DeadbeatCrossbowItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

//? if >=1.21.2 {
public class DeadbeatCrossbowPullProperty implements RangeSelectItemModelProperty{
//?} else {
/*public class DeadbeatCrossbowPullProperty {
*///?}

    public static final MapCodec<DeadbeatCrossbowPullProperty> CODEC = MapCodec.unit(new DeadbeatCrossbowPullProperty());

    public DeadbeatCrossbowPullProperty() {
    }

    //? if >=1.21.11 {
    /*public float get(ItemStack stack, @Nullable ClientLevel world, @Nullable net.minecraft.world.entity.ItemOwner owner, int seed) {
        LivingEntity holder = owner == null ? null : owner.asLivingEntity();
    *///?} else {
    public float get(ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity holder, int seed) {
    //?}
        if (DeadbeatCrossbowItem.isFullyCharged(stack)){
            return 1.0F;
        }
        if (holder == null) {
            if (DeadbeatCrossbowItem.isCharged(stack))
                return 1.0F;
            return 0.0F;
        }
        if (DeadbeatCrossbowItem.isNotLoaded(stack) && !DeadbeatCrossbowItem.isCharging(stack) && !DeadbeatCrossbowItem.isCharged(stack) )
            return 0.0F;
        int i = DeadbeatCrossbowItem.getPullTime(stack, holder);
        return (float) (stack.getUseDuration(holder) - holder.getUseItemRemainingTicks()) / (float)i;

    }

    //? if >=1.21.2 {
    public MapCodec<DeadbeatCrossbowPullProperty> type() {
        return CODEC;
    }
    //?}

}
