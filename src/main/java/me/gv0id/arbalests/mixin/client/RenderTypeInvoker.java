package me.gv0id.arbalests.mixin.client;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 && <26.2 {
/*import org.spongepowered.asm.mixin.gen.Invoker;

/// RenderType's factory is package private from 1.21.11; the cosmic render type needs it.
@Mixin(net.minecraft.client.renderer.rendertype.RenderType.class)
public interface RenderTypeInvoker {
    @Invoker("create")
    static net.minecraft.client.renderer.rendertype.RenderType arbalests$create(String name, net.minecraft.client.renderer.rendertype.RenderSetup setup) {
        throw new AssertionError();
    }
}
*///?} else {
/// (only needed from 1.21.11)
@Mixin(net.minecraft.client.Minecraft.class)
public interface RenderTypeInvoker {
}
//?}
