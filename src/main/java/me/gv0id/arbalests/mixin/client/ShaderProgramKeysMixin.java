package me.gv0id.arbalests.mixin.client;

//? if >=1.21.11 || <1.21.2 {
/*import org.spongepowered.asm.mixin.Mixin;

@Mixin(net.minecraft.client.Minecraft.class)
public class ShaderProgramKeysMixin {
}
*///?} else {
import com.mojang.blaze3d.systems.RenderSystem;
import me.gv0id.arbalests.client.render.RenderLayer;
import net.minecraft.client.renderer.CoreShaders;
import net.minecraft.client.renderer.ShaderProgram;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(CoreShaders.class)
public class ShaderProgramKeysMixin {

    @Shadow @Final private static List<ShaderProgram> PROGRAMS;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void addCustomKeys(CallbackInfo ci){
        PROGRAMS.add(RenderLayer.END_CUTOUT_KEY);
    }

}
//?}
