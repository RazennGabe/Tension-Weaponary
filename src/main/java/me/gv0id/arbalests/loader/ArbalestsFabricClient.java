package me.gv0id.arbalests.loader;

//? if fabric {
import me.gv0id.arbalests.client.particles.ModParticles;
import me.gv0id.arbalests.client.property.bool.ModBoolProperties;
import me.gv0id.arbalests.client.property.numeric.ModNumericProperties;
import me.gv0id.arbalests.client.property.select.ModSelectProperties;
import me.gv0id.arbalests.client.render.item.tint.ModTintSource;
import me.gv0id.arbalests.client.render.entity.ModEntityRenderers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class ArbalestsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        //? if >=1.21.2 {
        // Fabric API widens the vanilla ID mappers, so register into them directly
        ModNumericProperties.initialization(net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties.ID_MAPPER::put);
        ModBoolProperties.initialization(net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties.ID_MAPPER::put);
        ModSelectProperties.initialization(net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties.ID_MAPPER::put);
        ModTintSource.initialization(net.minecraft.client.color.item.ItemTintSources.ID_MAPPER::put);
        //?} else {
        /*// No item model definitions on 1.21.1: load the layer models they use and draw them ourselves
        net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin.register(
                (resources, executor) -> java.util.concurrent.CompletableFuture.supplyAsync(
                        () -> me.gv0id.arbalests.client.render.item.LegacyItemModels.reload(resources), executor),
                (models, context) -> context.addModels(models));
        me.gv0id.arbalests.client.render.item.LegacyItemModels.modelLookup =
                id -> net.minecraft.client.Minecraft.getInstance().getModelManager().getModel(id);
        *///?}

        ModParticles.register(new ModParticles.Registrar() {
            @Override
            public <T extends ParticleOptions> void register(ParticleType<T> type, ModParticles.SpriteFactory<T> factory) {
                ParticleFactoryRegistry.getInstance().register(type, factory::create);
            }

            @Override
            public <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider) {
                ParticleFactoryRegistry.getInstance().register(type, provider);
            }
        });

        ModEntityRenderers.register(new ModEntityRenderers.Registrar() {
            @Override
            public <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
                EntityRendererRegistry.register(type, provider);
            }
        });
    }
}
//?}
