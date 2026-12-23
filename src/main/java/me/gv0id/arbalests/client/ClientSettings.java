package me.gv0id.arbalests.client;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import me.gv0id.arbalests.Arbalests;
import net.minecraft.client.Minecraft;

/// The player's own settings, in `config/arbalests-client.properties`. Looked at again whenever the file changes, so they
/// can be changed while playing; what is missing from it is written in, as it is by default.
public final class ClientSettings {
    public static final String COSMIC_PARTICLES = "cosmic_particles";
    private static final String BLOCK_EDGES = "block_edges";
    private static final String BLOCK_EDGE_WIDTH = "block_edge_width";
    private static final String BLOCK_EDGE_SCALE = "block_edge_scale";

    private record Setting(String standard, String about) {
    }

    private static final Map<String, Setting> SETTINGS = new LinkedHashMap<>();

    static {
        SETTINGS.put(COSMIC_PARTICLES, new Setting("auto", """
                # How cosmic particles fill their black areas:
                #  auto = custom end-portal shader, baked starfield textures while a shader pack is on
                #  shader = always the custom shader
                #  baked = always the baked textures"""));
        SETTINGS.put(BLOCK_EDGES, new Setting("away", """
                # White lines along the edges of blocks in a Cosmic Disc's starfield (on 1.21.1 only, for now):
                #  away = only where a block turns away from you: its outline
                #  facing = only between two sides that face you
                #  all = both
                #  off = none"""));
        SETTINGS.put(BLOCK_EDGE_WIDTH, new Setting("1", """
                # How wide those lines are, from 0.05 to 16 (what of: see block_edge_scale)"""));
        SETTINGS.put(BLOCK_EDGE_SCALE, new Setting("block", """
                # What that width counts:
                #  block = pixels of a block (4 at most): thinner the further away, as the block itself; 1 is pixel perfect
                #  camera = pixels of your screen: as thick from any distance"""));
    }

    private static final Properties VALUES = new Properties();
    private static long lastCheck;
    private static long lastChange = Long.MIN_VALUE;
    private static float blockEdges;
    private static float blockEdgeWidth;

    private ClientSettings() {
    }

    public static String get(String key) {
        refresh();
        return value(key);
    }

    /// Which edges of blocks have a line: none (0), only where they turn away from the camera (1), all (2), only between
    /// two sides turned to it (3).
    public static float blockEdges() {
        refresh();
        return blockEdges;
    }

    /// How wide those are (blocks; 0: one whole pixel of the block's own; below 0: that many pixels of the screen).
    public static float blockEdgeWidth() {
        refresh();
        return blockEdgeWidth;
    }

    private static void refresh() {
        // (asked for every frame: the file is only looked at now and then)
        long now = System.nanoTime();
        if (lastCheck != 0L && now - lastCheck < 500_000_000L) return;
        lastCheck = now;
        Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("arbalests-client.properties");
        long change = changed(file);
        if (change == lastChange) return;
        Properties read = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                read.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                // (left as it is, not written over)
                Arbalests.LOGGER.warn("Couldn't read {}", file, e);
                lastChange = change;
                understand();
                return;
            }
        }
        VALUES.clear();
        VALUES.putAll(read);
        if (!read.keySet().containsAll(SETTINGS.keySet())) write(file);
        lastChange = changed(file);
        understand();
    }

    private static long changed(Path file) {
        try {
            return Files.exists(file) ? Files.getLastModifiedTime(file).toMillis() : -1L;
        } catch (IOException e) {
            return -1L;
        }
    }

    private static void write(Path file) {
        StringBuilder text = new StringBuilder();
        SETTINGS.forEach((key, setting) -> {
            VALUES.putIfAbsent(key, setting.standard());
            text.append(setting.about()).append('\n').append(key).append('=').append(VALUES.getProperty(key)).append("\n\n");
        });
        // (anything else in it stays)
        for (String key : VALUES.stringPropertyNames()) {
            if (!SETTINGS.containsKey(key)) text.append(key).append('=').append(VALUES.getProperty(key)).append('\n');
        }
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text);
        } catch (IOException e) {
            Arbalests.LOGGER.warn("Couldn't write {}", file, e);
        }
    }

    private static void understand() {
        blockEdges = switch (value(BLOCK_EDGES)) {
            case "off" -> 0.0F;
            case "all" -> 2.0F;
            case "facing" -> 3.0F;
            case "away" -> 1.0F;
            default -> {
                unknown(BLOCK_EDGES);
                yield 1.0F;
            }
        };
        float width = 1.0F;
        try {
            width = Float.parseFloat(value(BLOCK_EDGE_WIDTH));
            if (!Float.isFinite(width)) width = 1.0F;
        } catch (NumberFormatException e) {
            unknown(BLOCK_EDGE_WIDTH);
        }
        String scale = value(BLOCK_EDGE_SCALE);
        if (!scale.equals("block") && !scale.equals("camera")) unknown(BLOCK_EDGE_SCALE);
        width = Math.max(0.05F, width);
        // (one pixel of the block: on its own grid)
        blockEdgeWidth = scale.equals("camera") ? -Math.min(16.0F, width) : width == 1.0F ? 0.0F : Math.min(4.0F, width) / 16.0F;
    }

    private static String value(String key) {
        return VALUES.getProperty(key, SETTINGS.get(key).standard()).trim().toLowerCase(Locale.ROOT);
    }

    private static void unknown(String key) {
        Arbalests.LOGGER.warn("Unknown {} value '{}' in arbalests-client.properties, using {}", key, VALUES.getProperty(key), SETTINGS.get(key).standard());
    }
}
