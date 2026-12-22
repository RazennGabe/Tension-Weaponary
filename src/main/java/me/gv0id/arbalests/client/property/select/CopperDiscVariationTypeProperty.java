package me.gv0id.arbalests.client.property.select;

//? if >=1.21.4 {
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
//?}
import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.item.custom.CopperDiscItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import org.jetbrains.annotations.Nullable;

//? if >=1.21.4 {
public class CopperDiscVariationTypeProperty implements SelectItemModelProperty<CopperDiscItem.Music> {
//?} else {
/*public class CopperDiscVariationTypeProperty {
*///?}
    //? if >=1.21.4 {
    public static final Type<CopperDiscVariationTypeProperty, CopperDiscItem.Music> TYPE = Type.create(
            MapCodec.unit(new CopperDiscVariationTypeProperty()), CopperDiscItem.Music.CODEC
    );
    //?}

    public CopperDiscItem.Music get(
            ItemStack itemStack, @Nullable ClientLevel clientWorld, @Nullable LivingEntity livingEntity, int i, ItemDisplayContext modelTransformationMode
    ) {
        ChargedProjectiles chargedProjectilesComponent = (ChargedProjectiles)itemStack.get(DataComponents.CHARGED_PROJECTILES);
        if (chargedProjectilesComponent == null || chargedProjectilesComponent.isEmpty()) {
            return CopperDiscItem.Music.NONE;
        } else {
            ItemStack temp = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent).getFirst();
            return CopperDiscItem.getMusic(temp);
        }
    }

    //? if >=1.21.4 {
    @Override
    public Type<CopperDiscVariationTypeProperty, CopperDiscItem.Music> type() {
        return TYPE;
    }
    //?}
    //? if >=1.21.5 {
    /*@Override
    public com.mojang.serialization.Codec<CopperDiscItem.Music> valueCodec() {
        return CopperDiscItem.Music.CODEC;
    }
    *///?}
}
