package me.gv0id.arbalests.client.render.entity.state;

import me.gv0id.arbalests.entity.projectile.EndCrystalProjectileEntity;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;

public class EndCrystalProjectileEntityRenderState extends EndCrystalRenderState {
    public boolean invisible = false;
    // Per-entity values. These used to be static, so every crystal on screen shared the last one's fuse/owner.
    public boolean ownedByLocalPlayer = false;
    public float fuse = EndCrystalProjectileEntity.MAX_FUSE_TIMER;
}
