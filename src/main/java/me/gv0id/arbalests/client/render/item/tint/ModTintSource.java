package me.gv0id.arbalests.client.render.item.tint;
//? if >=1.21.2 {

import net.minecraft.resources.ResourceLocation;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.client.color.item.ItemTintSources;

public class ModTintSource {

    /// The registrar is the vanilla ID mapper on Fabric and the matching registration event on NeoForge.
    public static void initialization(java.util.function.BiConsumer<ResourceLocation, com.mojang.serialization.MapCodec<? extends net.minecraft.client.color.item.ItemTintSource>> registrar){
        registrar.accept(Arbalests.identifierOf("main_charge_potion"), MainChargePotionTintSource.CODEC);
        registrar.accept(Arbalests.identifierOf("second_charge_potion"), SecondChargePotionTintSource.CODEC);
        registrar.accept(Arbalests.identifierOf("third_charge_potion"), ThirdChargePotionTintSource.CODEC);
    }
}
//?} else {
/*/// Item model properties are registered with vanilla from 1.21.2 on; 1.21.1 uses LegacyItemModels instead.
public class ModTintSource {
}
*///?}
