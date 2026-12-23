package me.gv0id.arbalests.mixin;

import me.gv0id.arbalests.util.TimeDilation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Things somewhere time is slowed tick slower (see TimeDilation).
@Mixin(ServerLevel.class)
public class ServerLevelTimeMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void arbalests$slowed(Entity entity, CallbackInfo ci) {
        if (TimeDilation.skips((ServerLevel) (Object) this, entity)) ci.cancel();
    }
}
