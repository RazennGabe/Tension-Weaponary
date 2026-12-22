package me.gv0id.arbalests.client.property.bool;
// Item model properties are registered with vanilla from 1.21.2 on; 1.21.1 uses LegacyItemModels instead.
//? if >=1.21.4 {

import me.gv0id.arbalests.Arbalests;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.resources.ResourceLocation;

public class ModBoolProperties {

    public ModBoolProperties() {
    }


    /// The registrar is the vanilla ID mapper on Fabric and the matching registration event on NeoForge.
    public static void initialization(java.util.function.BiConsumer<ResourceLocation, com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty>> registrar){
        registrar.accept(ResourceLocation.fromNamespaceAndPath("arbalests","deadbeat_crossbow/charging"), DeadbeatCrossbowChargingProperty.CODEC);
        registrar.accept(Arbalests.identifierOf("copper_disc/charged"), CopperDiscChargedProperty.CODEC);
        registrar.accept(Arbalests.identifierOf("copper_disc/cosmic"), CopperDiscCosmicProperty.CODEC);
        registrar.accept(Arbalests.identifierOf("copper_disc/revengeful"), CopperDiscRevengefulProperty.CODEC);
        registrar.accept(Arbalests.identifierOf("cosmic_baked"), CosmicBakedProperty.CODEC);
    }


}
//?} else {
/*public class ModBoolProperties {
}
*///?}
