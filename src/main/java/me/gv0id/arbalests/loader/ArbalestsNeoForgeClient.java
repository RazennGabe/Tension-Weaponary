package me.gv0id.arbalests.loader;

//? if neoforge {
/*import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.client.particles.ModParticles;
import me.gv0id.arbalests.client.property.bool.ModBoolProperties;
import me.gv0id.arbalests.client.property.numeric.ModNumericProperties;
import me.gv0id.arbalests.client.property.select.ModSelectProperties;
import me.gv0id.arbalests.client.render.entity.ModEntityRenderers;
import me.gv0id.arbalests.client.render.item.tint.ModTintSource;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
//? if <26.4 {
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
//?} else {
/^import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
^///?}

@Mod(value = Arbalests.MOD_ID, dist = Dist.CLIENT)
public class ArbalestsNeoForgeClient {
    public ArbalestsNeoForgeClient(IEventBus modBus, ModContainer container) {
        //? if >=26.4 {
        /^// From 26.4 entity renderers, particle providers and item model properties are client registries, which
        // NeoForge fills through the usual RegisterEvent
        modBus.addListener(net.neoforged.neoforge.registries.RegisterEvent.class, ArbalestsNeoForgeClient::registerClient);
        ^///?} else if >=1.21.4 {
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent.class, event -> ModSelectProperties.initialization(event::register));
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent.class, event -> ModBoolProperties.initialization(event::register));
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent.class, event -> ModNumericProperties.initialization(event::register));
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.ItemTintSources.class, event -> ModTintSource.initialization(event::register));
        //?} else {
        /^// No item model definitions on 1.21.1: load the layer models they use and draw them ourselves
        modBus.addListener(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional.class, event -> {
            for (net.minecraft.resources.ResourceLocation id : me.gv0id.arbalests.client.render.item.LegacyItemModels.reload(
                    net.minecraft.client.Minecraft.getInstance().getResourceManager())) {
                event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(id));
            }
        });
        me.gv0id.arbalests.client.render.item.LegacyItemModels.modelLookup = id -> net.minecraft.client.Minecraft.getInstance()
                .getModelManager().getModel(net.minecraft.client.resources.model.ModelResourceLocation.standalone(id));
        ^///?}
        //? if <1.21.2 {
        /^// The cosmic shader (from 1.21.2 on it is loaded through its render type)
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterShadersEvent.class, event -> {
            try {
                event.registerShader(new net.minecraft.client.renderer.ShaderInstance(event.getResourceProvider(),
                                me.gv0id.arbalests.client.render.RenderLayer.END_CUTOUT_SHADER_ID, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX),
                        shader -> me.gv0id.arbalests.client.render.RenderLayer.endCutoutShader = shader);
                event.registerShader(new net.minecraft.client.renderer.ShaderInstance(event.getResourceProvider(),
                                me.gv0id.arbalests.client.render.RenderLayer.STARFIELD_SHADER_ID, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION),
                        shader -> me.gv0id.arbalests.client.render.RenderLayer.starfieldShader = shader);
                event.registerShader(new net.minecraft.client.renderer.ShaderInstance(event.getResourceProvider(),
                                me.gv0id.arbalests.client.render.RenderLayer.CLAIM_BEND_SHADER_ID, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION),
                        shader -> me.gv0id.arbalests.client.render.RenderLayer.claimBendShader = shader);
            } catch (java.io.IOException e) {
                Arbalests.LOGGER.error("Couldn't load the cosmic shaders", e);
            }
        });
        ^///?}

        //? if <26.4 {
        modBus.addListener(RegisterParticleProvidersEvent.class, event -> ModParticles.register(new ModParticles.Registrar() {
            @Override
            public <T extends ParticleOptions> void register(ParticleType<T> type, ModParticles.SpriteFactory<T> factory) {
                event.registerSpriteSet(type, factory::create);
            }

            @Override
            public <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider) {
                event.registerSpecial(type, provider);
            }
        }));

        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> ModEntityRenderers.register(new ModEntityRenderers.Registrar() {
            @Override
            public <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
                event.registerEntityRenderer(type, provider);
            }
        }));
        //?}
    }

    //? if >=26.4 {
    /^private static void registerClient(net.neoforged.neoforge.registries.RegisterEvent event) {
        var key = event.getRegistryKey();
        if (key.equals(ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE)) {
            ModSelectProperties.initialization((id, type) -> event.register(ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, id, () -> type));
        } else if (key.equals(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE)) {
            ModBoolProperties.initialization((id, codec) -> event.register(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, id, () -> codec));
        } else if (key.equals(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE)) {
            ModNumericProperties.initialization((id, codec) -> event.register(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, id, () -> codec));
        } else if (key.equals(ClientRegistries.ITEM_TINT_SOURCE_TYPE)) {
            ModTintSource.initialization((id, codec) -> event.register(ClientRegistries.ITEM_TINT_SOURCE_TYPE, id, () -> codec));
        } else if (key.equals(ClientRegistries.PARTICLE_PROVIDER)) {
            ModParticles.register(new ModParticles.Registrar() {
                @Override
                public <T extends ParticleOptions> void register(ParticleType<T> type, ModParticles.SpriteFactory<T> factory) {
                    // Keeps track of the sprite set so the particle's textures get loaded
                    ParticleProvider<T> provider = net.minecraft.client.particle.ParticleResources.instantiateSpriteParticleRegistration(type, factory::create);
                    register(type, provider);
                }

                @Override
                public <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider) {
                    event.register(ClientRegistries.PARTICLE_PROVIDER, BuiltInRegistries.PARTICLE_TYPE.getKey(type), () -> provider);
                }
            });
        } else if (key.equals(ClientRegistries.ENTITY_RENDERER)) {
            ModEntityRenderers.register(new ModEntityRenderers.Registrar() {
                @Override
                public <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
                    event.register(ClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), () -> provider);
                }
            });
        }
    }
    ^///?}
}
*///?}
