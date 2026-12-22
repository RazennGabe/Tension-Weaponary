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
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@Mod(value = Arbalests.MOD_ID, dist = Dist.CLIENT)
public class ArbalestsNeoForgeClient {
    public ArbalestsNeoForgeClient(IEventBus modBus, ModContainer container) {
        //? if >=1.21.4 {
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
    }
}
*///?}
