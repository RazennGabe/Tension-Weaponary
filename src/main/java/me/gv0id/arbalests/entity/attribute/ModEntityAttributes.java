package me.gv0id.arbalests.entity.attribute;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

public class ModEntityAttributes {
    public static final Holder<Attribute> STRAFE_JUMP = register(
            "strafe_jump", new RangedAttribute("attribute.name.strafe_jump", 0.0, 0.0, 1.0).setSyncable(true)
    );

    private static Holder<Attribute> register(String id, Attribute attribute) {
        return Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, ResourceLocation.fromNamespaceAndPath("arbalets",id), attribute);
    }

    /// Forces class loading so every entry is registered during mod init (before registries freeze).
    public static void init() {
    }
}
