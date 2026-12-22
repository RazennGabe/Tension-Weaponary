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
public class DeadbeatCrossbowSecondChargeTypeProperty implements SelectItemModelProperty<DeadbeatCrossbowItem.Projectiles> {
//?} else {
/*public class DeadbeatCrossbowSecondChargeTypeProperty {
*///?}
    //? if >=1.21.4 {
    public static final Type<DeadbeatCrossbowSecondChargeTypeProperty, DeadbeatCrossbowItem.Projectiles> TYPE = Type.create(
            MapCodec.unit(new DeadbeatCrossbowSecondChargeTypeProperty()), DeadbeatCrossbowItem.Projectiles.CODEC
    );
    //?}

    public DeadbeatCrossbowItem.Projectiles get(
            ItemStack itemStack, @Nullable ClientLevel clientWorld, @Nullable LivingEntity livingEntity, int i, ItemDisplayContext modelTransformationMode
    ) {
        ChargedProjectiles chargedProjectilesComponent = (ChargedProjectiles)itemStack.get(DataComponents.CHARGED_PROJECTILES);
        if (chargedProjectilesComponent == null || chargedProjectilesComponent.isEmpty()) {
            return DeadbeatCrossbowItem.Projectiles.NONE;
        } else {
            if (me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent).size() >= 2) {
                ItemStack temp = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent).get(1);
                return DeadbeatCrossbowItem.getProjectileData(temp);
            }
            return DeadbeatCrossbowItem.Projectiles.NONE;
        }
    }

    //? if >=1.21.4 {
    @Override
    public Type<DeadbeatCrossbowSecondChargeTypeProperty, DeadbeatCrossbowItem.Projectiles> type() {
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
