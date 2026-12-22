package me.gv0id.arbalests.client.render;

//? if >=1.21.2 && <1.21.11 {
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.mixin.client.ShaderProgramKeysMixin;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Function;

import static net.minecraft.client.renderer.RenderStateShard.*;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
//?}

/// Custom end-portal style render type used by the "cosmic" particles (only up to 1.21.4).
public class RenderLayer {
    //? if >=1.21.2 && <1.21.11 {


    public static final ResourceLocation STARS = Arbalests.identifierOf("textures/particle/white_stars.png");

    public static final ShaderProgram END_CUTOUT_KEY =
            new ShaderProgram(
                    Arbalests.identifierOf("core/" + "rendertype_end_cutout"), DefaultVertexFormat.POSITION_TEX, ShaderDefines.EMPTY
            );
    public static final RenderStateShard.ShaderStateShard END_CUTOUT_PROGRAM = new RenderStateShard.ShaderStateShard(END_CUTOUT_KEY);


    public static final Function<ResourceLocation, net.minecraft.client.renderer.RenderType> END_CUTOUT = Util.memoize(
            (texture) ->
                    net.minecraft.client.renderer.RenderType.create(
                            "end_portal",
                            DefaultVertexFormat.POSITION_TEX,
                            VertexFormat.Mode.QUADS,
                            1536,
                            false,
                            false,
                            net.minecraft.client.renderer.RenderType.CompositeState.builder()
                                    .setShaderState(END_CUTOUT_PROGRAM)
                                    .setTextureState(
                                            RenderStateShard.MultiTextureStateShard.builder()
                                                    .add(texture, false, false)
                                                    .add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
                                                    .add(STARS, false, false)
                                                    .build()
                                    )
                                    .setTexturingState(DEFAULT_TEXTURING)
                                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                                    .setOutputState(PARTICLES_TARGET)
                                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                                    .createCompositeState(false)
                    )
    );
    //?}
}
