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
    /// How unstable the disc is (0 to 1), and whether its halo has broken.
    public float instability;
    public boolean broken;
    public boolean special;
    /// The cosmic trail's points, relative to the disc as drawn, oldest first, ending at the disc (empty if none).
    public java.util.List<Vec3> cosmicTrail = java.util.List.of();
}