package me.gv0id.arbalests.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if <26.2 {
import org.spongepowered.asm.mixin.injection.At;
//?}

/// The game's terrain shader, changed as it is loaded to write down its texture's own pixels too (see TerrainPixels, which
/// also does without: none of this has to work).
//? if >=26.2 {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class TerrainShaderMixin {
}
*///?} else if >=1.21.5 {
/*//? if >=26.1 {
/^@Mixin(targets = "com.mojang.blaze3d.opengl.GlDevice")
^///?} else {
@Mixin(com.mojang.blaze3d.opengl.GlDevice.class)
//?}
public class TerrainShaderMixin {
    //? if >=1.21.11 {
    /^@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "compileShader", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/shaders/ShaderSource;get(Lnet/minecraft/resources/Identifier;Lcom/mojang/blaze3d/shaders/ShaderType;)Ljava/lang/String;"))
    private String arbalests$terrain(com.mojang.blaze3d.shaders.ShaderSource sources, net.minecraft.resources.Identifier id, com.mojang.blaze3d.shaders.ShaderType type,
                                     com.llamalad7.mixinextras.injector.wrapoperation.Operation<String> original) {
        return me.gv0id.arbalests.client.render.TerrainPixels.change(id.toString(), type == com.mojang.blaze3d.shaders.ShaderType.VERTEX, original.call(sources, id, type));
    }
    ^///?} else {
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "compileShader", require = 0, at = @At(value = "INVOKE",
            target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object arbalests$terrain(java.util.function.BiFunction<?, ?, ?> sources, Object id, Object type, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Object> original) {
        Object source = original.call(sources, id, type);
        return source instanceof String shader ? me.gv0id.arbalests.client.render.TerrainPixels.change(id.toString(), type == com.mojang.blaze3d.shaders.ShaderType.VERTEX, shader) : source;
    }
    //?}
}
*///?} else if >=1.21.2 {
@Mixin(com.mojang.blaze3d.shaders.CompiledShader.class)
public class TerrainShaderMixin {
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "compile", at = @At("HEAD"), argsOnly = true, require = 0)
    private static String arbalests$terrain(String source, net.minecraft.resources.ResourceLocation id, com.mojang.blaze3d.shaders.CompiledShader.Type type, String same) {
        return me.gv0id.arbalests.client.render.TerrainPixels.change(id.toString(), type == com.mojang.blaze3d.shaders.CompiledShader.Type.VERTEX, source);
    }
}
//?} else {
/*@Mixin(com.mojang.blaze3d.shaders.Program.class)
public class TerrainShaderMixin {
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "compileShaderInternal", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/preprocessor/GlslPreprocessor;process(Ljava/lang/String;)Ljava/util/List;"))
    private static java.util.List<String> arbalests$terrain(com.mojang.blaze3d.preprocessor.GlslPreprocessor preprocessor, String source, com.llamalad7.mixinextras.injector.wrapoperation.Operation<java.util.List<String>> original,
                                                            @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) com.mojang.blaze3d.shaders.Program.Type type,
                                                            @com.llamalad7.mixinextras.sugar.Local(argsOnly = true, ordinal = 0) String name) {
        java.util.List<String> parts = original.call(preprocessor, source);
        String whole = String.join("", parts), changed = me.gv0id.arbalests.client.render.TerrainPixels.change(name, type == com.mojang.blaze3d.shaders.Program.Type.VERTEX, whole);
        return changed.equals(whole) ? parts : java.util.List.of(changed);
    }
}
*///?}
