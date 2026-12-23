package me.gv0id.arbalests.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.gv0id.arbalests.client.render.QuakingGround;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/// This client's player walks slower round a waiting Cosmic Disc (see QuakingGround). Not by their speed attribute: that
/// would pull their view in as well.
@Mixin(Player.class)
public class PlayerSpeedMixin {
    @ModifyReturnValue(method = "getSpeed", at = @At("RETURN"))
    private float arbalests$slowed(float speed) {
        Player player = (Player) (Object) this;
        return player.level().isClientSide() ? speed * QuakingGround.speedLeft(player) : speed;
    }
}
