package me.gv0id.arbalests.client.property.select;

//? if >=1.21.4 {
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
//?}
import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.item.ItemVariation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import org.jetbrains.annotations.Nullable;

//? if >=1.21.4 {
public class CopperDiscSecondProjectileVariationTypeProperty implements SelectItemModelProperty<ItemVariation> {
//?} else {
/*public class CopperDiscSecondProjectileVariationTypeProperty {
*///?}
    //? if >=1.21.4 {
    public static final Type<CopperDiscSecondProjectileVariationTypeProperty, ItemVariation> TYPE = Type.create(
            MapCodec.unit(new CopperDiscSecondProjectileVariationTypeProperty()), ItemVariation.CODEC
    );
    //?}

    public ItemVariation get(
            ItemStack itemStack, @Nullable ClientLevel clientWorld, @Nullable LivingEntity livingEntity, int i, ItemDisplayContext modelTransformationMode
    ) {
        ChargedProjectiles chargedProjectilesComponent = (ChargedProjectiles)itemStack.get(DataComponents.CHARGED_PROJECTILES);
        if (chargedProjectilesComponent == null || chargedProjectilesComponent.isEmpty()) {
            return ItemVariation.NONE;
        } else {
            ItemStack temp = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent).get(1).copy();
            if (temp == null) return ItemVariation.NONE;

            ChargedProjectiles chargedProjectilesComponent1 = temp.get(DataComponents.CHARGED_PROJECTILES);
            if (chargedProjectilesComponent1 == null || chargedProjectilesComponent1.isEmpty()){
                return ItemVariation.NONE;
            }
            temp = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent1).getFirst();

            return ItemVariation.getItemVariation(temp);
        }
    }

    //? if >=1.21.4 {
    @Override
    public Type<CopperDiscSecondProjectileVariationTypeProperty, ItemVariation> type() {
        return TYPE;
    }
    //?}
    //? if >=1.21.5 {
    /*@Override
    public com.mojang.serialization.Codec<ItemVariation> valueCodec() {
        return ItemVariation.CODEC;
    }
    *///?}
}
