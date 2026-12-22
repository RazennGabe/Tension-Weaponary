package me.gv0id.arbalests;

import me.gv0id.arbalests.components.ModDataComponentTypes;
import me.gv0id.arbalests.effect.ModEffects;
import me.gv0id.arbalests.enchantment.ModEnchantments;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.entity.attribute.ModEntityAttributes;
import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.item.potion.ModPotions;
import me.gv0id.arbalests.particle.ModParticles;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/// Loader independent entry point. Loader specific entry points live in the `loader` package.
public final class Arbalests {
	public static final String MOD_ID = "arbalests";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static boolean initialized = false;

	private Arbalests() {
	}

	public static void logSide(Level world){
		LOGGER.info(world.isClientSide() ? "Client Side" : "Server Side");
	}

	public static ResourceLocation identifierOf(String name){
		return ResourceLocation.fromNamespaceAndPath(MOD_ID,name);
	}

	/// Registers every common registry entry. Must run while vanilla registries are still writable:
	/// in the Fabric main entrypoint, or during the first NeoForge RegisterEvent.
	public static void init() {
		if (initialized) return;
		initialized = true;

		// Order matters: later classes reference entries of earlier ones in their static initializers.
		ModDataComponentTypes.init();
		ModEntityAttributes.init();
		ModParticles.init();
		me.gv0id.arbalests.sound.ModSounds.init();
		ModEffects.registerEffects();
		ModPotions.registerPotions();
		ModEntityType.init();
		ModItems.initialize();
		ModEnchantments.init();
	}
}
