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
//? if <26.4 {
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
//?}
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class ArbalestsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // No item model definitions on 1.21.1: load the layer models they use and draw them ourselves
        //? if >=1.21.4 {
        //? if >=26.4 {
        /*// From 26.4 these are client registries, which Fabric API keeps open until the client is set up
        ModNumericProperties.initialization((id, codec) -> net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, id, codec));
        ModBoolProperties.initialization((id, codec) -> net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, id, codec));
        ModSelectProperties.initialization((id, type) -> net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, id, type));
        ModTintSource.initialization((id, codec) -> net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, id, codec));
        *///?} else {
        // Fabric API widens the vanilla ID mappers, so register into them directly
        ModNumericProperties.initialization(net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties.ID_MAPPER::put);
        ModBoolProperties.initialization(net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties.ID_MAPPER::put);
        ModSelectProperties.initialization(net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties.ID_MAPPER::put);
        ModTintSource.initialization(net.minecraft.client.color.item.ItemTintSources.ID_MAPPER::put);
        //?}
        //?} else {
        /*net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin.register(
                (resources, executor) -> java.util.concurrent.CompletableFuture.supplyAsync(
                        () -> me.gv0id.arbalests.client.render.item.LegacyItemModels.reload(resources), executor),
                (models, context) -> context.addModels(models));
        me.gv0id.arbalests.client.render.item.LegacyItemModels.modelLookup =
                id -> net.minecraft.client.Minecraft.getInstance().getModelManager().getModel(id);
        *///?}
        //? if <1.21.2 {
        /*// The cosmic shader (from 1.21.2 on it is loaded through its render type)
        net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.EVENT.register(context -> context.register(
                me.gv0id.arbalests.client.render.RenderLayer.END_CUTOUT_SHADER_ID, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX,
                shader -> me.gv0id.arbalests.client.render.RenderLayer.endCutoutShader = shader));
        net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.EVENT.register(context -> context.register(
                me.gv0id.arbalests.client.render.RenderLayer.STARFIELD_SHADER_ID, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION,
                shader -> me.gv0id.arbalests.client.render.RenderLayer.starfieldShader = shader));
        net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.EVENT.register(context -> context.register(
                me.gv0id.arbalests.client.render.RenderLayer.CLAIM_BEND_SHADER_ID, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION,
                shader -> me.gv0id.arbalests.client.render.RenderLayer.claimBendShader = shader));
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
                //? if >=26.4 {
                /*net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
                *///?} else {
                EntityRendererRegistry.register(type, provider);
                //?}
            }
        });
    }
}
//?}
