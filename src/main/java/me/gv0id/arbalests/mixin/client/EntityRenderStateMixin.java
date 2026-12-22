package me.gv0id.arbalests.mixin.client;
//? if >=1.21.2 {

import me.gv0id.arbalests.helper.EntityRenderStateInterface;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateMixin implements EntityRenderStateInterface {

    @Unique
    boolean tagged;

    @Override
    public void arbalests$setTag(boolean b) {
        this.tagged = b;
    }

    @Override
    public boolean arbalests$isTagged() {
        return this.tagged;
    }
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

/// Nothing to change on this version.
@Mixin(net.minecraft.client.Minecraft.class)
public class EntityRenderStateMixin {
}
*///?}
