package me.gv0id.arbalests.client.property.bool;

//? if >=1.21.2 {
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
//?}
import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.item.custom.CopperDiscItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

//? if >=1.21.2 {
public class CopperDiscChargedProperty implements ConditionalItemModelProperty {
//?} else {
/*public class CopperDiscChargedProperty {
*///?}

    public static final MapCodec<CopperDiscChargedProperty> CODEC = MapCodec.unit(new CopperDiscChargedProperty());

    public boolean get(ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity user, int seed, ItemDisplayContext modelTransformationMode) {
        return CopperDiscItem.isCharged(stack);
    }

    //? if >=1.21.2 {
    public MapCodec<CopperDiscChargedProperty> type() {
        return CODEC;
    }
    //?}
}
