package me.gv0id.arbalests.client.property.bool;

//? if >=1.21.4 {
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
//?}
import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.client.particles.CosmicParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/// Whether cosmic item models use their baked texture (the starfield painted in) rather than the cosmic shader: in
/// baked mode, and on versions where the item can't be drawn with the shader.
//? if >=1.21.4 {
public class CosmicBakedProperty implements ConditionalItemModelProperty {
//?} else {
/*public class CosmicBakedProperty {
*///?}

    public static final MapCodec<CosmicBakedProperty> CODEC = MapCodec.unit(new CosmicBakedProperty());

    public static boolean baked() {
        //? if >=1.21.2 && <1.21.9 {
        return !CosmicParticles.useShader();
        //?} else {
        /*return true;
        *///?}
    }

    public boolean get(ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity user, int seed, ItemDisplayContext modelTransformationMode) {
        return baked();
    }

    //? if >=1.21.4 {
    public MapCodec<CosmicBakedProperty> type() {
        return CODEC;
    }
    //?}
}
