package me.gv0id.arbalests.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
//? if >=1.21.9 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.Util;
import java.util.function.Function;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
//?}

/// Client rendering helpers for code shared between the old (MultiBufferSource) and new (SubmitNodeCollector) render APIs.
/// Draw methods are overloaded on the buffer type, so callers stay identical and only their method signatures change.
public final class ClientCompat {
    private ClientCompat() {
    }

    public static Camera camera() {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
    }

    public static float yRot(Camera camera) {
        //? if >=1.21.11 {
        /*return camera.yRot();
        *///?} else {
        return camera.getYRot();
        //?}
    }

    public static float xRot(Camera camera) {
        //? if >=1.21.11 {
        /*return camera.xRot();
        *///?} else {
        return camera.getXRot();
        //?}
    }

    public static Vec3 position(Camera camera) {
        //? if >=1.21.9 {
        /*return camera.position();
        *///?} else {
        return camera.getPosition();
        //?}
    }

    //? if >=1.21.11 {
    /*private static final Function<ResourceLocation, RenderType> TRANSLUCENT_BILLBOARD = Util.memoize(texture -> RenderType.create(
            "arbalests_translucent_billboard",
            net.minecraft.client.renderer.rendertype.RenderSetup.builder(RenderPipelines.TRANSLUCENT_PARTICLE).withTexture("Sampler0", texture).useLightmap().sortOnUpload().createRenderSetup()
    ));
    *///?}

    /// Vanilla's lightning: flat colour, added on (position and colour).
    public static RenderType lightning() {
        //? if >=1.21.11 {
        /*return net.minecraft.client.renderer.rendertype.RenderTypes.lightning();
        *///?} else {
        return RenderType.lightning();
        //?}
    }

    /// Flat colour, blended in (position and colour): for darkening.
    public static RenderType darkQuads() {
        //? if >=1.21.11 {
        /*return net.minecraft.client.renderer.rendertype.RenderTypes.debugQuads();
        *///?} else if >=1.21.6 {
        /*return RenderType.debugQuads();
        *///?} else {
        return RenderType.gui();
        //?}
    }

    /// Vanilla's end portal: the moving starfield (position-only vertices).
    public static RenderType endPortal() {
        //? if >=1.21.11 {
        /*return net.minecraft.client.renderer.rendertype.RenderTypes.endPortal();
        *///?} else {
        return RenderType.endPortal();
        //?}
    }

    /// Full-bright, translucent, unlit texture (what RenderType.translucentParticle used to be).
    public static RenderType translucent(ResourceLocation texture) {
        //? if >=1.21.11 {
        /*return TRANSLUCENT_BILLBOARD.apply(texture);
        *///?} else if >=1.21.9 {
        /*return RenderLayer.TRANSLUCENT.apply(texture);
        *///?} else if >=1.21.4 {
        return RenderType.translucentParticle(texture);
        //?} else {
        /*return TRANSLUCENT_CULL.apply(texture);
        *///?}
    }

    // Before 1.21.4: like vanilla's entityTranslucentEmissive, but one sided as translucentParticle is from 1.21.4 on: the
    // highlights are flat boxes, and drawing their back face too shows a second, offset ring.
    //? if <1.21.4 {
    /*private static final java.util.function.Function<ResourceLocation, RenderType> TRANSLUCENT_CULL = net.minecraft.Util.memoize(
            texture -> RenderType.create("arbalests_translucent_cull", com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY,
                    com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 1536, true, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(net.minecraft.client.renderer.RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            //? if >=1.21.2 {
                            /^.setTextureState(new net.minecraft.client.renderer.RenderStateShard.TextureStateShard(texture, net.minecraft.util.TriState.FALSE, false))
                            ^///?} else {
                            .setTextureState(new net.minecraft.client.renderer.RenderStateShard.TextureStateShard(texture, false, false))
                            //?}
                            .setTransparencyState(net.minecraft.client.renderer.RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                            .setCullState(net.minecraft.client.renderer.RenderStateShard.CULL)
                            .setWriteMaskState(net.minecraft.client.renderer.RenderStateShard.COLOR_WRITE)
                            .setOverlayState(net.minecraft.client.renderer.RenderStateShard.OVERLAY)
                            .createCompositeState(true)));
    *///?}

    /// The end-portal style type of the cosmic particles (see RenderLayer); the plain translucent one where the custom shader isn't ported yet.
    public static RenderType endCutout(ResourceLocation texture) {
        return RenderLayer.END_CUTOUT.apply(texture);
    }

    public static RenderType entityCutoutNoCull(ResourceLocation texture) {
        // 26.1 made plain entity cutout double sided (the culled one is entityCutoutCull)
        //? if >=26.1 {
        /*return net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(texture);
        *///?} else if >=1.21.11 {
        /*return net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutNoCull(texture);
        *///?} else {
        return RenderType.entityCutoutNoCull(texture);
        //?}
    }

    //? if >=1.21.9 {
    /*public static void part(SubmitNodeCollector out, ModelPart part, PoseStack poseStack, RenderType renderType, int light, int color) {
        //? if >=26.2 {
        /^out.submitModelPart(part, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, null, color, null, 0);
        ^///?} else {
        out.submitModelPart(part, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, null, false, false, color, null, 0);
        //?}
    }

    public static <S> void model(SubmitNodeCollector out, Model<? super S> model, S state, PoseStack poseStack, RenderType renderType, int light) {
        out.submitModel(model, state, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, 0, null);
    }

    public static void item(SubmitNodeCollector out, ItemStackRenderState item, PoseStack poseStack, int light) {
        item.submit(poseStack, out, light, OverlayTexture.NO_OVERLAY, 0);
    }
    *///?} else {
    public static void part(MultiBufferSource out, ModelPart part, PoseStack poseStack, RenderType renderType, int light, int color) {
        part.render(poseStack, out.getBuffer(renderType), light, OverlayTexture.NO_OVERLAY, color);
    }

    public static <S> void model(MultiBufferSource out, Model model, S state, PoseStack poseStack, RenderType renderType, int light) {
        //? if >=1.21.2 {
        if (model instanceof net.minecraft.client.model.EntityModel<?> entityModel) {
            setup(entityModel, state);
        }
        //?} else {
        /*if (model instanceof me.gv0id.arbalests.client.render.legacy.EntityModel<?> entityModel) {
            setup(entityModel, state);
        } else if (model instanceof net.minecraft.client.model.EntityModel<?> vanillaModel) {
            // Vanilla 1.21.1 models animate from the entity; the ones used here only read the age.
            // (EntityRenderState is the 1.21.1 shim here: the build swaps the vanilla name for it.)
            float age = ((net.minecraft.client.renderer.entity.state.EntityRenderState) state).ageInTicks;
            ((net.minecraft.client.model.EntityModel<net.minecraft.world.entity.Entity>) vanillaModel).setupAnim(null, 0.0F, 0.0F, age, 0.0F, 0.0F);
        }
        *///?}
        model.renderToBuffer(poseStack, out.getBuffer(renderType), light, OverlayTexture.NO_OVERLAY);
    }

    @SuppressWarnings("unchecked")
    //? if >=1.21.2 {
    private static <S> void setup(net.minecraft.client.model.EntityModel<?> model, S state) {
        ((net.minecraft.client.model.EntityModel<net.minecraft.client.renderer.entity.state.EntityRenderState>) model)
                .setupAnim((net.minecraft.client.renderer.entity.state.EntityRenderState) state);
    }
    //?} else {
    /*private static <S> void setup(me.gv0id.arbalests.client.render.legacy.EntityModel<?> model, S state) {
        ((me.gv0id.arbalests.client.render.legacy.EntityModel<net.minecraft.client.renderer.entity.state.EntityRenderState>) model)
                .setupAnim((net.minecraft.client.renderer.entity.state.EntityRenderState) state);
    }
    *///?}


    public static void item(MultiBufferSource out, ItemStackRenderState item, PoseStack poseStack, int light) {
        item.render(poseStack, out, light, OverlayTexture.NO_OVERLAY);
    }
    //?}

    /// ModelPart#rotateBy (1.21.2+): applies a rotation on top of the part's current one.
    public static void rotateBy(ModelPart part, org.joml.Quaternionf rotation) {
        //? if >=1.21.2 {
        part.rotateBy(rotation);
        //?} else {
        /*org.joml.Vector3f euler = new org.joml.Matrix3f().rotationZYX(part.zRot, part.yRot, part.xRot).rotate(rotation)
                .getEulerAnglesZYX(new org.joml.Vector3f());
        part.setRotation(euler.x, euler.y, euler.z);
        *///?}
    }

    /// How far off to draw something this far off (blocks), to be seen from anywhere yet behind all that is nearer: right
    /// where it is, past any ground there is; beyond, what is further is still drawn further, but all of it short of where
    /// drawing stops (four times as far as the chunks go).
    public static double drawnAt(double distance) {
        double chunks = net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
        double plain = chunks * 2.5, room = chunks * 1.1;
        return distance <= plain ? distance : plain + room * (distance - plain) / (distance - plain + room);
    }

    /// What the camera can see this frame, from (x, y, z): to leave out what is off the screen or turned away.
    public record Sight(double x, double y, double z, double lookX, double lookY, double lookZ, double cos) {
        /// Whether a block with its middle here could be on the screen (a little more than is).
        public boolean shows(double bx, double by, double bz) {
            double dx = bx - this.x, dy = by - this.y, dz = bz - this.z;
            return dx * this.lookX + dy * this.lookY + dz * this.lookZ > this.cos * Math.sqrt(dx * dx + dy * dy + dz * dz) - 1.5;
        }

        public double distance(double bx, double by, double bz) {
            double dx = bx - this.x, dy = by - this.y, dz = bz - this.z;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    /// The camera's sight, measured from (ox, oy, oz).
    public static Sight sight(double ox, double oy, double oz) {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.client.Camera camera = minecraft.gameRenderer.getMainCamera();
        //? if >=1.21.11 {
        /*net.minecraft.world.phys.Vec3 eye = camera.position();
        org.joml.Vector3fc look = camera.forwardVector();
        *///?} else {
        net.minecraft.world.phys.Vec3 eye = camera.getPosition();
        org.joml.Vector3fc look = camera.getLookVector();
        //?}
        // (half as wide again, for sprinting and speed widening the view)
        double tan = Math.tan(Math.toRadians(minecraft.options.fov().get()) / 2.0) * 1.5;
        double aspect = minecraft.getWindow().getWidth() / (double) Math.max(1, minecraft.getWindow().getHeight());
        double cos = 1.0 / Math.sqrt(1.0 + tan * tan * (1.0 + aspect * aspect));
        return new Sight(eye.x - ox, eye.y - oy, eye.z - oz, look.x(), look.y(), look.z(), cos);
    }
}
