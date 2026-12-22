package me.gv0id.arbalests.datagen.models;
//? if >=1.21.2 {

//? if fabric {

import java.util.Optional;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.resources.ResourceLocation;

public class ModModels {
    public static final ModelTemplate DEADBEAT_CROSSBOW;
    public static final ModelTemplate DEADBEAT_CROSSBOW_CHARGE;
    public static final ModelTemplate DEADBEAT_CROSSBOW_MAIN_CHARGE;
    public static final ModelTemplate COPPER_DISC;



    public ModModels() {
    }

    private static ModelTemplate item(String parent, TextureSlot... requiredTextureKeys) {
        return new ModelTemplate(Optional.of(ResourceLocation.fromNamespaceAndPath("arbalests","item/" + parent)), Optional.empty(), requiredTextureKeys);
    }

    static {
        DEADBEAT_CROSSBOW = item("deadbeat_crossbow", TextureSlot.LAYER0);
        DEADBEAT_CROSSBOW_CHARGE = item("deadbeat_charge",  TextureSlot.LAYER0);
        DEADBEAT_CROSSBOW_MAIN_CHARGE = item("deadbeat_main_charge",  TextureSlot.LAYER0);
        COPPER_DISC = item("copper_disc",  TextureSlot.LAYER0);
    }
}
//?}
//?} else {
/*/// Item models are generated with the 1.21.4 node and shared by 1.21.1 (see build.fabric.gradle.kts).
public class ModModels {
}
*///?}
