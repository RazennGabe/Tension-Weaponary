package me.gv0id.arbalests.client.property.select;
//? if >=1.21.2 {

import me.gv0id.arbalests.Arbalests;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.resources.ResourceLocation;

public class ModSelectProperties {

    public ModSelectProperties() {
    }

    /// The registrar is the vanilla ID mapper on Fabric and the matching registration event on NeoForge.
    public static void initialization(java.util.function.BiConsumer<ResourceLocation, net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty.Type<?, ?>> registrar){
        registrar.accept(ResourceLocation.fromNamespaceAndPath("arbalests","deadbeat_crossbow/charge_type"), DeadbeatCrossbowChargeTypeProperty.TYPE);
        registrar.accept(ResourceLocation.fromNamespaceAndPath("arbalests","deadbeat_crossbow/second_charge_type"), DeadbeatCrossbowSecondChargeTypeProperty.TYPE);
        registrar.accept(ResourceLocation.fromNamespaceAndPath("arbalests","deadbeat_crossbow/third_charge_type"), DeadbeatCrossbowThirdChargeTypeProperty.TYPE);
        registrar.accept(Arbalests.identifierOf("copper_disc/music"), CopperDiscVariationTypeProperty.TYPE);
        registrar.accept(Arbalests.identifierOf("deadbeat_crossbow/copper_disc_music"), CopperDiscProjectileVariationTypeProperty.TYPE);
        registrar.accept(Arbalests.identifierOf("deadbeat_crossbow/copper_disc_second_music"), CopperDiscSecondProjectileVariationTypeProperty.TYPE);
        registrar.accept(Arbalests.identifierOf("deadbeat_crossbow/copper_disc_third_music"), CopperDiscThirdProjectileVariationTypeProperty.TYPE);
    }
}
//?} else {
/*/// Item model properties are registered with vanilla from 1.21.2 on; 1.21.1 uses LegacyItemModels instead.
public class ModSelectProperties {
}
*///?}
