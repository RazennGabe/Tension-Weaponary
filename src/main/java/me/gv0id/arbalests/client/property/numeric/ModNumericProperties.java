package me.gv0id.arbalests.client.property.numeric;
//? if >=1.21.2 {

import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.resources.ResourceLocation;

public class ModNumericProperties {

    public ModNumericProperties() {
    }

    /// The registrar is the vanilla ID mapper on Fabric and the matching registration event on NeoForge.
    public static void initialization(java.util.function.BiConsumer<ResourceLocation, com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty>> registrar){
        registrar.accept(ResourceLocation.fromNamespaceAndPath("arbalests","deadbeat_crossbow/pull"), DeadbeatCrossbowPullProperty.CODEC);
    }
}
//?} else {
/*/// Item model properties are registered with vanilla from 1.21.2 on; 1.21.1 uses LegacyItemModels instead.
public class ModNumericProperties {
}
*///?}
