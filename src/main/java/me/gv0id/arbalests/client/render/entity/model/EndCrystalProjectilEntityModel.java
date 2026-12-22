package me.gv0id.arbalests.client.render.entity.model;

import com.mojang.math.Axis;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.client.render.entity.state.EndCrystalProjectileEntityRenderState;
import me.gv0id.arbalests.entity.projectile.EndCrystalProjectileEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import me.gv0id.arbalests.client.render.ClientCompat;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class EndCrystalProjectilEntityModel extends EntityModel<EndCrystalProjectileEntityRenderState> {
    private static final String OUTER_GLASS = "outer_glass";
    private static final String INNER_GLASS = "inner_glass";
    private static final String BASE = "base";
    private static final float field_52906 = (float)Math.sin(Math.PI / 4);
    public final ModelPart base;
    public final ModelPart outerGlass;
    public final ModelPart innerGlass;
    public final ModelPart cube;

    public EndCrystalProjectilEntityModel(ModelPart modelPart) {
        super(modelPart);
        this.base = modelPart.getChild("base");
        this.outerGlass = modelPart.getChild("outer_glass");
        this.innerGlass = this.outerGlass.getChild("inner_glass");
        this.cube = this.innerGlass.getChild(PartNames.CUBE);
    }

    private static final float INNER_GLASS_SCALE = 0.875F;
    private static final float CUBE_SCALE = 0.765625F;

    /// Part poses carry a scale from 1.21.2 on; on 1.21.1 setupAnim applies it instead.
    private static PartPose scaled(float scale) {
        //? if >=1.21.2 {
        return PartPose.ZERO.withScale(scale);
        //?} else {
        /*return PartPose.ZERO;
        *///?}
    }

    public static LayerDefinition getTexturedModelData() {
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition modelPartData = modelData.getRoot();
        float f = 0.875F;
        CubeListBuilder modelPartBuilder = CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F);
        PartDefinition modelPartData2 = modelPartData.addOrReplaceChild("outer_glass", modelPartBuilder, PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition modelPartData3 = modelPartData2.addOrReplaceChild("inner_glass", modelPartBuilder, scaled(INNER_GLASS_SCALE));
        modelPartData3.addOrReplaceChild(
                PartNames.CUBE, CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), scaled(CUBE_SCALE)
        );
        modelPartData.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 16).addBox(-6.0F, 0.0F, -6.0F, 12.0F, 4.0F, 12.0F), PartPose.ZERO);
        return LayerDefinition.create(modelData, 64, 32);
    }

    private static final float MAX_FUSE = EndCrystalProjectileEntity.MAX_FUSE_TIMER;
    /// Pulse frequency at spawn and at detonation, in pulses per tick.
    private static final float START_FREQUENCY = 1F / 40F;
    private static final float END_FREQUENCY = 1F / 4F;
    private static final float SWELL_TICKS = 20F;

    /// Extra scale (added to the base 1.0) for the "about to blow" heartbeat.
    /// The frequency rises linearly with elapsed time, so the phase is its integral:
    /// phase(t) = 2pi * (f0 * t + (f1 - f0) * t^2 / (2 * T)). The old version used sin(fuse * f(fuse)),
    /// whose effective speed went negative, stalled half-way through the fuse and then sped up again.
    public static float pulseScale(float fuse) {
        float clampedFuse = Mth.clamp(fuse, 0F, MAX_FUSE);
        float t = MAX_FUSE - clampedFuse;
        float progress = t / MAX_FUSE;

        double phase = 2.0 * Math.PI * (START_FREQUENCY * t + (END_FREQUENCY - START_FREQUENCY) * t * t / (2.0 * MAX_FUSE));
        float amplitude = Mth.lerp(progress, 0.05F, 0.15F);
        float pulse = (float) Math.sin(phase) * amplitude;

        // Final second: swell up smoothly (ease-in) right before the explosion.
        float swell = 0F;
        if (clampedFuse < SWELL_TICKS) {
            float k = 1F - clampedFuse / SWELL_TICKS;
            swell = k * k * 0.6F;
        }
        return pulse + swell;
    }

    @Override
    public void setupAnim(EndCrystalProjectileEntityRenderState endCrystalProjectileEntityRenderState) {
        super.setupAnim(endCrystalProjectileEntityRenderState);
        //? if <1.21.2 {
        /*this.innerGlass.xScale = this.innerGlass.yScale = this.innerGlass.zScale = INNER_GLASS_SCALE;
        this.cube.xScale = this.cube.yScale = this.cube.zScale = CUBE_SCALE;
        *///?}
        this.base.visible = endCrystalProjectileEntityRenderState.showsBottom;
        this.cube.visible = !endCrystalProjectileEntityRenderState.invisible;
        this.outerGlass.visible = !endCrystalProjectileEntityRenderState.invisible;
        this.innerGlass.visible = !endCrystalProjectileEntityRenderState.invisible;
        float f = endCrystalProjectileEntityRenderState.ageInTicks * 3.0F;
        //this.outerGlass.pivotY += g / 2.0F;
        ClientCompat.rotateBy(this.outerGlass, Axis.YP.rotationDegrees(f).rotateAxis((float) (Math.PI / 3), field_52906, 0.0F, field_52906));
        ClientCompat.rotateBy(this.innerGlass, new Quaternionf().setAngleAxis((float) (Math.PI / 3), field_52906, 0.0F, field_52906).rotateY(f * (float) (Math.PI / 180.0)));
        ClientCompat.rotateBy(this.cube, new Quaternionf().setAngleAxis((float) (Math.PI / 3), field_52906, 0.0F, field_52906).rotateY(f * (float) (Math.PI / 180.0)));

        float scale = pulseScale(endCrystalProjectileEntityRenderState.fuse);
        this.innerGlass.offsetScale(new Vector3f(scale, scale, scale));
        float outer = scale * 0.5F;
        this.outerGlass.offsetScale(new Vector3f(outer, outer, outer));
    }
}