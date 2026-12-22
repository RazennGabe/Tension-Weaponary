package me.gv0id.arbalests.client.particles;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//? if >=1.21.9 {
/*import net.minecraft.data.AtlasIds;
*///?} else {
import net.minecraft.client.renderer.texture.TextureAtlas;
//?}

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.WeakHashMap;

/// Decides how the "cosmic" particles fill their black (cut-out) pixels.
///
/// Each cosmic texture exists twice in the particle atlas:
/// - `arbalests:<name>`: the original, where pure black marks the cut-out. The custom end-portal shader
///   (`shaders/core/rendertype_end_cutout`) fills it with a moving starfield.
/// - `arbalests:baked/<name>`: the same texture with that starfield painted in (made by `tools/bake_cosmic_particles.py`),
///   drawn as an ordinary translucent particle, so it works with shader packs and on versions without the custom shader.
///
/// Both stay loaded whichever is drawn, so a resource pack or shader pack can retexture or target either one.
///
/// The choice is the `cosmic_particles` key in `config/arbalests-client.properties`:
/// - `auto` (default): the custom shader, unless an Iris shader pack is active. A shader pack can choose for itself by
///   putting `arbalests.cosmicParticles=baked` (or `=shader`) in its `shaders/shaders.properties`.
/// - `shader`: always the custom shader, even with a shader pack.
/// - `baked`: always the baked textures.
///
/// The custom shader exists on 1.21.2 - 1.21.10 so far (the other versions are being ported); elsewhere the baked textures are drawn.
public final class CosmicParticles {
    public enum Mode { AUTO, SHADER, BAKED }

    private static final String CONFIG_FILE = "arbalests-client.properties";
    private static final String CONFIG_KEY = "cosmic_particles";

    private static Mode mode;
    private static Method irisShaderPackInUse;
    private static Object irisApi;
    private static boolean irisLookedUp;
    private static Method irisCurrentPackName;
    private static String packChoiceFor;
    private static Mode packChoice;
    private static long lastCheck;
    private static boolean useShader = true;
    private static final Map<TextureAtlasSprite, TextureAtlasSprite> BAKED = new WeakHashMap<>();

    private CosmicParticles() {
    }

    /// Whether cosmic particles should draw with the custom end-portal shader right now.
    public static boolean useShader() {
        //? if <1.21.11 {
        //? if <1.21.2 {
        /*if (me.gv0id.arbalests.client.render.RenderLayer.endCutoutShader == null) return false;
        *///?}
        long now = System.nanoTime();
        if (now - lastCheck > 500_000_000L || lastCheck == 0) {
            // Particles ask several times per frame; the shader pack state only changes when the player switches packs
            lastCheck = now;
            useShader = switch (mode()) {
                case SHADER -> true;
                case BAKED -> false;
                case AUTO -> {
                    if (!shaderPackInUse()) {
                        yield true;
                    }
                    Mode packChoice = shaderPackChoice();
                    yield packChoice == Mode.SHADER;
                }
            };
        }
        return useShader;
        //?} else {
        /*return false;
        *///?}
    }

    /// The sprite a cosmic particle should draw: the original when the custom shader fills its cut-out, otherwise the baked
    /// copy (or the original again if there is no baked copy for it).
    public static TextureAtlasSprite sprite(TextureAtlasSprite original) {
        if (original == null || useShader()) {
            return original;
        }
        return BAKED.computeIfAbsent(original, CosmicParticles::findBaked);
    }

    private static TextureAtlasSprite findBaked(TextureAtlasSprite original) {
        var name = original.contents().name();
        if (!Arbalests.MOD_ID.equals(name.getNamespace())) {
            return original;
        }
        var bakedName = Arbalests.identifierOf("baked/" + name.getPath());
        //? if >=1.21.9 {
        /*TextureAtlasSprite baked = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(bakedName);
        *///?} else {
        // The particle atlas belongs to the particle engine here, not to the model manager's atlas set
        if (!(Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas)) {
            return original;
        }
        TextureAtlasSprite baked = atlas.getSprite(bakedName);
        //?}
        // A sprite the atlas doesn't have comes back as the missing texture
        return baked.contents().name().equals(bakedName) ? baked : original;
    }

    /// The middle of one of the mod's particle sprites, as atlas UVs.
    public static float[] spriteCentre(String name) {
        var id = Arbalests.identifierOf(name);
        //? if >=1.21.9 {
        /*TextureAtlasSprite sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(id);
        *///?} else {
        if (!(Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas)) {
            return new float[] {0.0F, 0.0F};
        }
        TextureAtlasSprite sprite = atlas.getSprite(id);
        //?}
        return new float[] {(sprite.getU0() + sprite.getU1()) / 2.0F, (sprite.getV0() + sprite.getV1()) / 2.0F};
    }

    public static Mode mode() {
        if (mode == null) {
            mode = readMode();
        }
        return mode;
    }

    private static Mode readMode() {
        Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve(CONFIG_FILE);
        Properties properties = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            } catch (IOException e) {
                Arbalests.LOGGER.warn("Couldn't read {}", file, e);
            }
        }
        String value = properties.getProperty(CONFIG_KEY, "auto").trim().toUpperCase(Locale.ROOT);
        Mode result;
        try {
            result = Mode.valueOf(value);
        } catch (IllegalArgumentException e) {
            Arbalests.LOGGER.warn("Unknown {} value '{}' in {}, using auto", CONFIG_KEY, value, file);
            result = Mode.AUTO;
        }
        if (!properties.containsKey(CONFIG_KEY)) {
            properties.setProperty(CONFIG_KEY, "auto");
            try {
                Files.createDirectories(file.getParent());
                try (Writer writer = Files.newBufferedWriter(file)) {
                    properties.store(writer, " How cosmic particles fill their black areas:\n"
                            + " auto = custom end-portal shader, baked starfield textures while a shader pack is on\n"
                            + " shader = always the custom shader\n"
                            + " baked = always the baked textures");
                }
            } catch (IOException e) {
                Arbalests.LOGGER.warn("Couldn't write {}", file, e);
            }
        }
        return result;
    }

    /// What the active shader pack asks for in `shaders/shaders.properties` (`arbalests.cosmicParticles`), or AUTO if nothing.
    private static Mode shaderPackChoice() {
        if (irisCurrentPackName == null) {
            return Mode.AUTO;
        }
        String pack;
        try {
            pack = (String) irisCurrentPackName.invoke(null);
        } catch (ReflectiveOperationException | ClassCastException e) {
            return Mode.AUTO;
        }
        if (pack == null) {
            return Mode.AUTO;
        }
        if (!pack.equals(packChoiceFor)) {
            packChoiceFor = pack;
            packChoice = readShaderPackChoice(pack);
        }
        return packChoice;
    }

    private static Mode readShaderPackChoice(String pack) {
        Path location = Minecraft.getInstance().gameDirectory.toPath().resolve("shaderpacks").resolve(pack);
        Properties properties = new Properties();
        try {
            if (Files.isDirectory(location)) {
                Path file = location.resolve("shaders/shaders.properties");
                if (Files.exists(file)) {
                    try (Reader reader = Files.newBufferedReader(file)) {
                        properties.load(reader);
                    }
                }
            } else if (Files.isRegularFile(location)) {
                try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(location.toFile())) {
                    var entry = zip.getEntry("shaders/shaders.properties");
                    if (entry != null) {
                        try (Reader reader = new java.io.InputStreamReader(zip.getInputStream(entry), java.nio.charset.StandardCharsets.UTF_8)) {
                            properties.load(reader);
                        }
                    }
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            Arbalests.LOGGER.warn("Couldn't read shaders.properties of shader pack {}", pack, e);
            return Mode.AUTO;
        }
        String value = properties.getProperty("arbalests.cosmicParticles");
        if (value == null) {
            return Mode.AUTO;
        }
        try {
            Mode choice = Mode.valueOf(value.trim().toUpperCase(Locale.ROOT));
            Arbalests.LOGGER.info("Shader pack {} asks for {} cosmic particles", pack, choice.name().toLowerCase(Locale.ROOT));
            return choice;
        } catch (IllegalArgumentException e) {
            return Mode.AUTO;
        }
    }

    /// Asks Iris (Fabric or NeoForge) through its public API whether a shader pack is active, without depending on it.
    private static boolean shaderPackInUse() {
        if (!irisLookedUp) {
            irisLookedUp = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                irisShaderPackInUse = api.getMethod("isShaderPackInUse");
                try {
                    // Not part of Iris' public API, so it may be missing; then shader packs just can't choose
                    irisCurrentPackName = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPackName");
                } catch (ReflectiveOperationException | LinkageError e) {
                    irisCurrentPackName = null;
                }
            } catch (ReflectiveOperationException | LinkageError e) {
                irisShaderPackInUse = null;
            }
        }
        if (irisShaderPackInUse == null) {
            return false;
        }
        try {
            return (boolean) irisShaderPackInUse.invoke(irisApi);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
