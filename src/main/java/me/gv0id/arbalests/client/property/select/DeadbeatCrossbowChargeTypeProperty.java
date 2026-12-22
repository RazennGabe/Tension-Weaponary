package me.gv0id.arbalests.client.property.select;

//? if >=1.21.4 {
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
//?}
import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.item.custom.DeadbeatCrossbowItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import org.jetbrains.annotations.Nullable;

//? if >=1.21.4 {
public class DeadbeatCrossbowChargeTypeProperty implements SelectItemModelProperty<DeadbeatCrossbowItem.Projectiles> {
//?} else {
/*public class DeadbeatCrossbowChargeTypeProperty {
*///?}
    //? if >=1.21.4 {
    public static final Type<DeadbeatCrossbowChargeTypeProperty, DeadbeatCrossbowItem.Projectiles> TYPE = Type.create(
            MapCodec.unit(new DeadbeatCrossbowChargeTypeProperty()), DeadbeatCrossbowItem.Projectiles.CODEC
    );
    //?}

    public DeadbeatCrossbowItem.Projectiles get(
            ItemStack itemStack, @Nullable ClientLevel clientWorld, @Nullable LivingEntity livingEntity, int i, ItemDisplayContext modelTransformationMode
    ) {
        ChargedProjectiles chargedProjectilesComponent = (ChargedProjectiles)itemStack.get(DataComponents.CHARGED_PROJECTILES);
        if (chargedProjectilesComponent == null || chargedProjectilesComponent.isEmpty()) {
            return DeadbeatCrossbowItem.Projectiles.NONE;
        } else {
            ItemStack temp = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent).getFirst();
            return DeadbeatCrossbowItem.getProjectileData(temp);
        }
    }

    //? if >=1.21.4 {
    @Override
    public Type<DeadbeatCrossbowChargeTypeProperty, DeadbeatCrossbowItem.Projectiles> type() {
        return TYPE;
    }
    //?}
    //? if >=1.21.5 {
    /*@Override
    public com.mojang.serialization.Codec<DeadbeatCrossbowItem.Projectiles> valueCodec() {
        return DeadbeatCrossbowItem.Projectiles.CODEC;
    }
    *///?}
}
