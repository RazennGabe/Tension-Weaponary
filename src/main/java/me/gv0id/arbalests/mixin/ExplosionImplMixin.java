package me.gv0id.arbalests.mixin;

import me.gv0id.arbalests.util.Compat;
//? if >=1.21.2 {

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.registry.tag.ModEntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerExplosion.class)
public class ExplosionImplMixin {

    @Shadow @Final private @Nullable Entity source;

    @ModifyVariable(
            method = "shouldAffectBlocklikeEntities",
            at = @At("STORE"),
            //? if >=1.21.11 {
            /*ordinal = 1
            *///?} else {
            ordinal = 2
            //?}
    )
    public boolean thing(boolean value){
        // Vanilla: false for wind charges, so items, armor stands and item frames are immune to them.
        // Extend that to every entity in the WIND_EXPLOSIVES tag. (The check used to be inverted, which made
        // decorative entities immune to creepers, TNT and every other entity explosion.)
        return value && (this.source == null || !Compat.isType(this.source, ModEntityTypeTags.WIND_EXPLOSIVES));
    }
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

/// Nothing to change on this version.
@Mixin(net.minecraft.world.level.Explosion.class)
public class ExplosionImplMixin {
}
*///?}
