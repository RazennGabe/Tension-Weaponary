package me.gv0id.arbalests.client.render.entity;

import me.gv0id.arbalests.entity.projectile.SonicBoomProjectile;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class SonicBoomProjectileRenderer extends EntityRenderer<SonicBoomProjectile,EntityRenderState> {
    protected SonicBoomProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }
}
