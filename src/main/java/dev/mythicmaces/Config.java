package dev.mythicmaces;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Settings, saved in config/mythicmaces.json.
 * The world settings can also be changed in game with /mythicmaces (see {@link MaceCommands}).
 */
public final class Config {

    private static Config INSTANCE = new Config();

    // ---- world
    /** Meteors, black holes, beams and quakes really break blocks. */
    public boolean destruction = true;
    /** Blocks broken by abilities drop as items (off by default so craters don't flood the ground with items). */
    public boolean dropBrokenBlocks = false;
    /** Most blocks one ability may break (keeps the game smooth). */
    public int maxBlocksPerAbility = 900;
    /** Hold Sneak while landing from a big fall with a special mace to slam the ground (no fall damage). */
    public boolean groundSlam = true;

    // ---- balance
    public double damageMultiplier = 1.0;
    public double cooldownMultiplier = 1.0;

    // ---- visuals
    public double particleDensity = 1.0;
    public boolean cameraShake = true;
    public boolean bodyAnimations = true;
    public boolean firstPersonAnimations = true;
    public boolean craftingAnimation = true;
    /** Overpowered maces give off sparks and glow while you hold them. */
    public boolean heldAura = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Config get() {
        return INSTANCE;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("mythicmaces.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f)) {
                    Config c = GSON.fromJson(r, Config.class);
                    if (c != null) INSTANCE = c;
                }
            }
        } catch (Throwable t) {
            MythicMaces.LOG.warn("Could not read Mythic Maces settings, using defaults", t);
        }
        save();
    }

    public static void save() {
        try {
            INSTANCE.clamp();
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (Throwable t) {
            MythicMaces.LOG.warn("Could not save Mythic Maces settings", t);
        }
    }

    private void clamp() {
        maxBlocksPerAbility = Math.max(0, Math.min(6000, maxBlocksPerAbility));
        damageMultiplier = Math.max(0.1, Math.min(10, damageMultiplier));
        cooldownMultiplier = Math.max(0.1, Math.min(5, cooldownMultiplier));
        particleDensity = Math.max(0.2, Math.min(1, particleDensity));
    }
}
