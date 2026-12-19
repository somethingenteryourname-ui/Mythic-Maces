package dev.mythicmaces.util;

import dev.mythicmaces.Config;
import dev.mythicmaces.item.MaceType;
import dev.mythicmaces.net.Net;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Particle + sound building blocks for the mace abilities (spawned on the server, seen by every player nearby). */
public final class Fx {

    private static final Random RANDOM = Random.create();
    private static final double EYE_CLEAR = 2.0;

    /** The seven colors of the Prismatic Mace: red, orange, yellow, green, blue, indigo, violet. */
    public static final int[] RAINBOW = {0xFF3B3B, 0xFF9A2E, 0xFFE83A, 0x4CFF5A, 0x3AA8FF, 0x5B4BFF, 0xC04DFF};

    private Fx() {
    }

    public static double rand(double min, double max) {
        return min + RANDOM.nextDouble() * (max - min);
    }

    public static Random random() {
        return RANDOM;
    }

    /** A bright color from the rainbow, {@code h} 0..1. */
    public static int hue(float h) {
        float hh = (h % 1f + 1f) % 1f * 6f;
        int i = (int) hh;
        float f = hh - i;
        float s = 0.85f;
        float p = 1 - s, q = 1 - s * f, t = 1 - s * (1 - f);
        float r, g, b;
        switch (i) {
            case 0 -> { r = 1; g = t; b = p; }
            case 1 -> { r = q; g = 1; b = p; }
            case 2 -> { r = p; g = 1; b = t; }
            case 3 -> { r = p; g = q; b = 1; }
            case 4 -> { r = t; g = p; b = 1; }
            default -> { r = 1; g = p; b = q; }
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    // ---------------------------------------------------------------- particle types

    public static DustParticleEffect dust(int rgb, float size) {
        return new DustParticleEffect(rgb, MathHelper.clamp(size, 0.01f, 4.0f));
    }

    public static DustColorTransitionParticleEffect fade(int from, int to, float size) {
        return new DustColorTransitionParticleEffect(from, to, MathHelper.clamp(size, 0.01f, 4.0f));
    }

    public static BlockStateParticleEffect block(BlockState state) {
        return new BlockStateParticleEffect(ParticleTypes.BLOCK, state);
    }

    /** The signature spark of each mace (used for held auras and impacts). */
    public static ParticleEffect glint(MaceType t) {
        return switch (t) {
            case FROSTBITE -> ParticleTypes.SNOWFLAKE;
            case INFERNO, STARFALL -> ParticleTypes.FLAME;
            case THUNDER, THUNDERLORD -> ParticleTypes.ELECTRIC_SPARK;
            case TEMPEST -> ParticleTypes.CLOUD;
            case VOID, SINGULARITY -> ParticleTypes.REVERSE_PORTAL;
            case VENOM -> ParticleTypes.ITEM_SLIME;
            case EARTHSHAKER -> ParticleTypes.CRIT;
            case GRAVITY -> ParticleTypes.PORTAL;
            case TIDAL -> ParticleTypes.SPLASH;
            case ECHO -> ParticleTypes.SCULK_SOUL;
            case CRYSTAL -> ParticleTypes.END_ROD;
            case SPRINGSLIME -> ParticleTypes.ITEM_SLIME;
            case WITHER -> ParticleTypes.SMOKE;
            case SOLAR -> ParticleTypes.END_ROD;
            case BLOODLUST -> ParticleTypes.DAMAGE_INDICATOR;
            case DRAGONHEART -> ParticleTypes.WITCH;
            case PRISMATIC -> ParticleTypes.FIREWORK;
        };
    }

    // ---------------------------------------------------------------- positions

    /** Roughly where the mace head is in the player's main hand. */
    public static Vec3d handPos(ServerPlayerEntity p) {
        double yaw = Math.toRadians(p.getBodyYaw());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        return p.getEntityPos().add(0, 1.35, 0).add(right.multiply(0.45)).add(fwd.multiply(0.35));
    }

    // ---------------------------------------------------------------- raw spawning

    /** Particles right in front of a camera turn into huge blobs, so those are skipped. */
    private static boolean nearEyes(ServerWorld w, Vec3d at, double margin) {
        double m2 = margin * margin;
        for (ServerPlayerEntity pl : w.getPlayers()) {
            Vec3d eye = pl.getEyePos();
            if (eye.squaredDistanceTo(at) < m2) return true;
            // the third person camera floats about 4 blocks behind the head
            if (eye.subtract(pl.getRotationVector().multiply(4.0)).squaredDistanceTo(at) < m2 * 0.8) return true;
        }
        return false;
    }

    private static int density(int count) {
        double d = Config.get().particleDensity;
        if (d >= 0.999) return count;
        double scaled = count * d;
        int n = (int) scaled;
        if (RANDOM.nextDouble() < scaled - n) n++;
        return n;
    }

    /** Random cloud of {@code count} particles around {@code at}. */
    public static void p(ServerWorld w, ParticleEffect e, Vec3d at, int count, double spread, double speed) {
        p(w, e, at, count, spread, spread, spread, speed);
    }

    /** How far from a camera a particle must be: big puffs need a lot more room. */
    private static double clearance(ParticleEffect e) {
        if (e == ParticleTypes.EXPLOSION || e == ParticleTypes.EXPLOSION_EMITTER) return 6.0;
        if (e == ParticleTypes.SONIC_BOOM) return 5.0;
        if (e == ParticleTypes.CLOUD || e == ParticleTypes.LARGE_SMOKE || e == ParticleTypes.POOF
                || e == ParticleTypes.GUST_EMITTER_LARGE) return 3.0;
        return EYE_CLEAR;
    }

    public static void p(ServerWorld w, ParticleEffect e, Vec3d at, int count, double dx, double dy, double dz, double speed) {
        count = density(count);
        if (count <= 0) return;
        double clear = clearance(e);
        double reach = Math.max(dx, Math.max(dy, dz)) * 2.2 + clear;
        if (!nearEyes(w, at, reach)) {
            w.spawnParticles(e, true, false, at.x, at.y, at.z, count, dx, dy, dz, speed);
            return;
        }
        int n = Math.min(count, 60);
        for (int i = 0; i < n; i++) {
            Vec3d q = at.add(RANDOM.nextGaussian() * dx, RANDOM.nextGaussian() * dy, RANDOM.nextGaussian() * dz);
            if (nearEyes(w, q, clear)) continue;
            w.spawnParticles(e, true, false, q.x, q.y, q.z, 1, 0, 0, 0, speed);
        }
    }

    /** One particle that flies in {@code dir} at {@code speed}. */
    public static void vel(ServerWorld w, ParticleEffect e, Vec3d at, Vec3d dir, double speed) {
        if (density(1) == 0 || nearEyes(w, at, clearance(e))) return;
        w.spawnParticles(e, true, false, at.x, at.y, at.z, 0, dir.x, dir.y, dir.z, speed);
    }

    // ---------------------------------------------------------------- shapes

    public static void line(ServerWorld w, ParticleEffect e, Vec3d a, Vec3d b, double step, int countPer, double spread) {
        Vec3d d = b.subtract(a);
        double len = d.length();
        if (len < 1e-4) return;
        Vec3d n = d.multiply(1 / len);
        for (double t = 0; t <= len; t += step) {
            p(w, e, a.add(n.multiply(t)), countPer, spread, 0);
        }
    }

    /** A jagged lightning-like line from a to b. */
    public static void arc(ServerWorld w, ParticleEffect e, Vec3d a, Vec3d b, double jag, int segments) {
        Vec3d prev = a;
        for (int i = 1; i <= segments; i++) {
            Vec3d q = a.lerp(b, i / (double) segments);
            if (i < segments) q = q.add(rand(-jag, jag), rand(-jag, jag), rand(-jag, jag));
            line(w, e, prev, q, 0.25, 1, 0.01);
            prev = q;
        }
    }

    /** Flat horizontal ring. */
    public static void ring(ServerWorld w, ParticleEffect e, Vec3d c, double r, int points) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            p(w, e, new Vec3d(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r), 1, 0, 0);
        }
    }

    /** Horizontal ring whose particles fly outward. */
    public static void ringOut(ServerWorld w, ParticleEffect e, Vec3d c, double r, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points + RANDOM.nextDouble() * 0.2;
            Vec3d dir = new Vec3d(Math.cos(a), 0.05, Math.sin(a));
            vel(w, e, c.add(dir.multiply(r)), dir, speed);
        }
    }

    /** Particles flying out from a point in every direction. */
    public static void burst(ServerWorld w, ParticleEffect e, Vec3d c, int count, double speed) {
        for (int i = 0; i < count; i++) {
            Vec3d dir = new Vec3d(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian());
            if (dir.lengthSquared() < 1e-6) continue;
            vel(w, e, c, dir.normalize(), speed * rand(0.5, 1.0));
        }
    }

    /** Particles on the surface of a sphere. */
    public static void sphere(ServerWorld w, ParticleEffect e, Vec3d c, double r, int points) {
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < points; i++) {
            double y = 1 - (i / (double) Math.max(1, points - 1)) * 2;
            double rad = Math.sqrt(Math.max(0, 1 - y * y));
            double a = golden * i;
            p(w, e, c.add(Math.cos(a) * rad * r, y * r, Math.sin(a) * rad * r), 1, 0, 0);
        }
    }

    /** Particles pulled in toward a point from a sphere around it. */
    public static void implode(ServerWorld w, ParticleEffect e, Vec3d c, double r, int count, double speed) {
        for (int i = 0; i < count; i++) {
            Vec3d dir = new Vec3d(RANDOM.nextGaussian(), RANDOM.nextGaussian(), RANDOM.nextGaussian());
            if (dir.lengthSquared() < 1e-6) continue;
            dir = dir.normalize();
            vel(w, e, c.add(dir.multiply(r)), dir.multiply(-1), speed);
        }
    }

    /** A rising spiral (tornado / channel). */
    public static void spiral(ServerWorld w, ParticleEffect e, Vec3d base, double r, double height, double turns, int points, double phase) {
        for (int i = 0; i < points; i++) {
            double f = i / (double) points;
            double a = phase + f * turns * Math.PI * 2;
            double rr = r * (0.35 + 0.65 * f);
            p(w, e, base.add(Math.cos(a) * rr, f * height, Math.sin(a) * rr), 1, 0.02, 0);
        }
    }

    // ---------------------------------------------------------------- sounds

    public static void sound(ServerWorld w, Vec3d at, SoundEvent s, float volume, float pitch) {
        w.playSound((Entity) null, at.x, at.y, at.z, s, SoundCategory.PLAYERS, volume, pitch);
    }

    public static void sound(ServerWorld w, Vec3d at, RegistryEntry<SoundEvent> s, float volume, float pitch) {
        w.playSound((Entity) null, at.x, at.y, at.z, s, SoundCategory.PLAYERS, volume, pitch);
    }

    /** Camera shake for every player near {@code at}. */
    public static void shake(ServerWorld w, Vec3d at, float strength, double radius) {
        Net.shake(w, at, strength, radius);
    }
}
