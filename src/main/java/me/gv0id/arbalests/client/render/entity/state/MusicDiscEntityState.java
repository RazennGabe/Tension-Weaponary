package me.gv0id.arbalests.client.render.entity.state;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class MusicDiscEntityState extends EntityRenderState {
    public final ItemStackRenderState itemRenderState = new ItemStackRenderState();
    public float rotation;
    public boolean glow;
    public float pitch;
    public float yaw;
    public Vec3 direction;
    public Vec3 normal;
    public Entity owner;
    public boolean onGround;
    /// Its owner has it already: only its effects are left here.
    public boolean given;
    /// How unstable the disc is (0 to 1), and whether its halo has broken.
    public float instability;
    public boolean broken;
    public boolean special;
    /// Its trails that are in water, drawn by the renderer so they show through the water's surface.
    public java.util.List<me.gv0id.arbalests.client.particles.RibbonTrailParticle> wetTrails = java.util.List.of();
    public float partialTick;
    /// The quaking ground round a waiting Cosmic Disc, and where the disc is drawn from (to place it).
    public java.util.List<me.gv0id.arbalests.client.render.QuakingGround.Drawn> quake = java.util.List.of();
    public net.minecraft.world.phys.Vec3 at = net.minecraft.world.phys.Vec3.ZERO;
    /// How high a waiting Cosmic Disc floats off the ground (blocks).
    public float floatUp;
    /// Where the quaking ground shows the starfield.
    public me.gv0id.arbalests.client.render.QuakingGround.Starfield starfield;
    public java.util.List<me.gv0id.arbalests.client.render.QuakingGround.Open> open = java.util.List.of();
    /// Drawn as the cosmic disc through the cosmic shader.
    public boolean cosmicShader;
    /// A Cosmic Disc: a plain green shadow in place of the halo.
    public boolean cosmicDisc;
}