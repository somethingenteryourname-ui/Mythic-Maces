package dev.mythicmaces.ability;

import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Shared building blocks for the mace abilities: shockwaves, blasts, pulls, lingering zones, spikes, meteors, lightning. */
public final class Kit {

    private Kit() {
    }

    // ================================================================== visuals

    /**
     * Camera-facing glows stacked on the same spot would flicker against each other, so each one is moved a hair
     * toward the player's eyes (smaller glows more, so bright cores always show in front of big halos).
     */
    private static Vec3d nudge(Ctx c, Vec3d at, double by) {
        Vec3d to = c.eye().subtract(at);
        double len = to.length();
        return len < 1.5 ? at : at.add(to.multiply(by / len));
    }

    /** A glowing burst of light that grows, holds, then fades. */
    public static DisplayEntity.ItemDisplayEntity flare(Ctx c, Vec3d at, int color, float size, int grow, int hold, int shrink) {
        DisplayEntity.ItemDisplayEntity d = Vfx.glow(c.w(), nudge(c, at, 0.05 + 0.6 / (size + 1)), Vfx.Sprite.FLARE, color, 0.2f, grow + hold + shrink + 3);
        Vfx.pulse(c.p(), d, size, grow, hold, shrink);
        return d;
    }

    /** A round ball of light (or darkness, with a black color). */
    public static DisplayEntity.ItemDisplayEntity orb(Ctx c, Vec3d at, int color, float size, int grow, int hold, int shrink) {
        DisplayEntity.ItemDisplayEntity d = Vfx.glow(c.w(), nudge(c, at, 0.3 / (size + 1)), Vfx.Sprite.ORB, color, 0.1f, grow + hold + shrink + 3);
        Vfx.pulse(c.p(), d, size, grow, hold, shrink);
        return d;
    }

    /** A flat shockwave ring on the ground that grows out to {@code radius}, then fades. */
    public static DisplayEntity.ItemDisplayEntity ring(Ctx c, Vec3d at, int color, double radius, int grow) {
        DisplayEntity.ItemDisplayEntity d = Vfx.sprite(c.w(), at.add(0, 0.08, 0), Vfx.Sprite.RING, color,
                DisplayEntity.BillboardMode.FIXED, 0.4f, grow + 10);
        float full = (float) (radius * 2.15);
        Vfx.next(null, () -> Vfx.scaleTo(d, full, grow));
        Scheduler.later(null, grow + 1, () -> Vfx.scaleTo(d, full * 1.12f, 8));
        return d;
    }

    /** A spinning magic circle on the ground. */
    public static DisplayEntity.ItemDisplayEntity rune(Ctx c, Vec3d at, int color, float size, int life) {
        DisplayEntity.ItemDisplayEntity d = Vfx.flat(c.w(), at.add(0, 0.06, 0), Vfx.Sprite.RUNE, color, 0.1f, 0f, life);
        float[] spin = {0};
        Vfx.next(null, () -> Vfx.spinTo(d, size, 0, 6));
        Scheduler.repeat(null, Math.max(1, life - 8), age -> {
            if (age < 7 || age % 3 != 0) return;
            spin[0] += 0.3f;
            Vfx.spinTo(d, size, spin[0], 3);
        });
        Scheduler.later(null, Math.max(1, life - 7), () -> Vfx.spinTo(d, 0.01f, spin[0] + 0.4f, 6));
        return d;
    }

    /** A swirling vortex disk (flat), tilted by {@code tilt}. Spins for its whole life. */
    public static DisplayEntity.ItemDisplayEntity vortex(Ctx c, Vec3d at, int color, float size, Quaternionf tilt, int life, float spinPerTick) {
        DisplayEntity.ItemDisplayEntity d = Vfx.sprite(c.w(), at, Vfx.Sprite.VORTEX, color, DisplayEntity.BillboardMode.FIXED, 0.01f, life);
        float[] spin = {0};
        Scheduler.repeat(null, life, age -> {
            if (age % 2 != 0) return;
            spin[0] += spinPerTick * 2;
            float s = age < 6 ? size * (age + 1) / 6f : age > life - 6 ? size * Math.max(0.02f, (life - age) / 6f) : size;
            Vfx.set(d, new Vector3f(), new Quaternionf(tilt).rotateY(spin[0]), new Vector3f(s), 2);
        });
        return d;
    }

    /** A pillar of light from the ground up. */
    public static DisplayEntity.ItemDisplayEntity beam(Ctx c, Vec3d base, int color, float width, float height, int grow, int hold, int fade) {
        DisplayEntity.ItemDisplayEntity d = Vfx.beam(c.w(), base, color, 0.05f, height, grow + hold + fade + 3);
        Vfx.next(null, () -> Vfx.beamTo(d, width, height, grow));
        Scheduler.later(null, 1 + grow + hold, () -> Vfx.beamTo(d, 0.02f, height, fade));
        return d;
    }

    /** A real (harmless) lightning bolt: the flash, the thunder, no fire. */
    public static void lightning(ServerWorld w, Vec3d at) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w, SpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.refreshPositionAfterTeleport(at);
        bolt.setCosmetic(true);
        w.spawnEntity(bolt);
    }

    /** The block a point is standing on (for dust and debris), or dirt. */
    public static BlockState groundState(Ctx c, Vec3d at) {
        BlockState s = c.w().getBlockState(BlockPos.ofFloored(at.add(0, -0.5, 0)));
        return s.isAir() || !s.getFluidState().isEmpty() ? Blocks.DIRT.getDefaultState() : s;
    }

    public static Vec3d ground(Ctx c, Vec3d at) {
        Vec3d g = Targets.ground(c.w(), at.add(0, 1.5, 0), 3, 6);
        return g != null ? g : at;
    }

    /** Ground dust: chunks of the ground block thrown up. */
    public static void dust(Ctx c, Vec3d at, int count, double spread) {
        BlockState s = groundState(c, at);
        Fx.p(c.w(), Fx.block(s), at.add(0, 0.3, 0), count, spread, 0.2, spread, 0.25);
    }

    /** A chunk of {@code state} flies off spinning, then disappears (nothing is broken). */
    public static void debris(Ctx c, Vec3d at, BlockState state, Vec3d fling, float scale) {
        DisplayEntity.BlockDisplayEntity d = Vfx.block(c.w(), at, state, scale, 34);
        if (d == null) return;
        final Vec3d[] vel = {fling.add(Fx.rand(-0.1, 0.1), Fx.rand(0, 0.2), Fx.rand(-0.1, 0.1))};
        final Vec3d[] pos = {at};
        final float sx = (float) Fx.rand(-0.5, 0.5), sz = (float) Fx.rand(-0.5, 0.5);
        Scheduler.repeat(null, 30, age -> {
            if (d.isRemoved()) return;
            vel[0] = new Vec3d(vel[0].x * 0.96, vel[0].y - 0.06, vel[0].z * 0.96);
            pos[0] = pos[0].add(vel[0]);
            Vfx.moveTo(d, pos[0]);
            if (age % 2 == 0) {
                float s = age > 22 ? scale * (30 - age) / 8f : scale;
                Vfx.blockTo(d, Math.max(0.02f, s), new Quaternionf().rotationXYZ(sx * age, 0.2f * age, sz * age), 2);
            }
        });
    }

    // ================================================================== spikes

    /** Sets a block display to stand on its base point: {@code width} wide, {@code height} tall, leaning by {@code tilt}. */
    public static void pillarShape(DisplayEntity d, float width, float height, Quaternionf tilt, int ticks) {
        Vector3f t = tilt.transform(new Vector3f(-width / 2f, 0, -width / 2f), new Vector3f());
        Vfx.set(d, t, new Quaternionf(tilt), new Vector3f(width, Math.max(0.01f, height), width), ticks);
    }

    /** A spike of {@code state} that shoots up out of the ground, holds, then sinks back. */
    public static DisplayEntity.BlockDisplayEntity spike(Ctx c, Vec3d base, BlockState state, float width, float height,
                                                         Quaternionf tilt, int rise, int hold, int sink) {
        DisplayEntity.BlockDisplayEntity d = Vfx.block(c.w(), base, state, 0.01f, rise + hold + sink + 4);
        if (d == null) return null;
        pillarShape(d, width * 0.6f, 0.01f, tilt, 0);
        Vfx.next(null, () -> pillarShape(d, width, height, tilt, rise));
        Scheduler.later(null, 1 + rise + hold, () -> pillarShape(d, width * 0.5f, 0.01f, tilt, sink));
        return d;
    }

    /** A random lean of up to {@code max} radians, pointing outward along {@code out} (horizontal). */
    public static Quaternionf lean(Vec3d out, double max) {
        double ang = Fx.rand(max * 0.4, max);
        Vec3d axis = new Vec3d(out.z, 0, -out.x);
        if (axis.lengthSquared() < 1e-6) axis = new Vec3d(1, 0, 0);
        axis = axis.normalize();
        return new Quaternionf().rotationAxis((float) ang, (float) axis.x, (float) axis.y, (float) axis.z);
    }

    // ================================================================== damage areas

    /** Instant blast: hits everything within {@code radius} once. Returns who was hit. */
    public static List<LivingEntity> blast(Ctx c, Vec3d center, double radius, float damage, double knock, double lift,
                                           LivingEntity skipDamage, Consumer<LivingEntity> onHit) {
        List<LivingEntity> hit = new ArrayList<>();
        for (LivingEntity e : Targets.around(c, center, radius)) {
            double d = e.getEntityPos().distanceTo(center);
            float fall = (float) Math.max(0.55, 1.0 - d / (radius + 1.5) * 0.45);
            if (e != skipDamage) Targets.hit(c, e, damage * fall);
            if (knock > 0 || lift > 0) Targets.knockFrom(e, center, knock * fall, lift);
            if (onHit != null) onHit.accept(e);
            hit.add(e);
        }
        return hit;
    }

    /**
     * A shockwave that rolls out along the ground from {@code center} to {@code radius} (one block per tick),
     * hitting each enemy once when it reaches them. {@code trail} draws the wave front (point on the ring, step).
     */
    public static void wave(Ctx c, Vec3d center, double radius, float damage, double knock, double lift, int color,
                            ParticleEffect extra, LivingEntity skipDamage, Consumer<LivingEntity> onHit) {
        Set<Integer> done = new HashSet<>();
        int steps = (int) Math.ceil(radius);
        ring(c, center, color, radius, steps + 2);
        Scheduler.repeat(null, steps, step -> {
            double r = step + 1.0;
            int points = (int) Math.max(12, r * 6);
            for (int i = 0; i < points; i++) {
                double a = i * Math.PI * 2 / points + Fx.rand(-0.05, 0.05);
                Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
                Vec3d at = center.add(out.multiply(r));
                if (i % 2 == 0) Fx.p(c.w(), Fx.dust(i % 4 == 0 ? c.accent() : color, 1.5f), at.add(0, 0.25, 0), 1, 0.1, 0);
                if (extra != null && i % 3 == 0) Fx.vel(c.w(), extra, at.add(0, 0.2, 0), out.add(0, 0.35, 0), 0.15);
                if (i % 5 == 0) Fx.p(c.w(), Fx.block(groundState(c, at)), at.add(0, 0.2, 0), 2, 0.2, 0.15);
            }
            for (LivingEntity e : Targets.around(c, center.add(0, 1, 0), r + 1.0)) {
                if (!done.add(e.getId())) continue;
                double d = e.getEntityPos().distanceTo(center);
                float fall = (float) Math.max(0.55, 1.0 - d / (radius + 2) * 0.45);
                if (e != skipDamage) Targets.hit(c, e, damage * fall);
                if (knock > 0 || lift > 0) Targets.knockFrom(e, center, knock * fall, lift);
                if (onHit != null) onHit.accept(e);
                Fx.p(c.w(), ParticleTypes.CRIT, e.getBoundingBox().getCenter(), 10, 0.3, 0.3);
            }
        });
    }

    /** Pulls every enemy within {@code radius} toward {@code center} for {@code ticks} ticks. */
    public static void pull(Ctx c, Vec3d center, double radius, double strength, int ticks) {
        Scheduler.repeat(null, ticks, age -> {
            for (LivingEntity e : Targets.around(c, center, radius)) {
                Targets.pullTo(e, center, strength);
                e.fallDistance = 0;
            }
        });
    }

    /**
     * A lingering area (poison cloud, burning ground, storm): every {@code every} ticks for {@code ticks} ticks,
     * {@code onTick} runs for each enemy inside, and {@code visuals} draws it (gets the age).
     */
    public static void zone(Ctx c, Vec3d center, double radius, double height, int ticks, int every,
                            Consumer<LivingEntity> onTick, Consumer<Integer> visuals) {
        Scheduler.repeat(null, ticks, age -> {
            if (visuals != null) visuals.accept(age);
            if (age % every != 0) return;
            for (LivingEntity e : Targets.cylinder(c, center, radius, 1.0, height)) onTick.accept(e);
        });
    }

    // ================================================================== small helpers

    /** {@code v} turned left/right by {@code rad} radians. */
    public static Vec3d yawed(Vec3d v, double rad) {
        double cs = Math.cos(rad), sn = Math.sin(rad);
        return new Vec3d(v.x * cs - v.z * sn, v.y, v.x * sn + v.z * cs);
    }

    /** A status effect credited to the player. */
    public static void effect(Ctx c, LivingEntity e, net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> type,
                              int ticks, int amplifier) {
        e.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(type, ticks, amplifier, false, true), c.p());
    }

    /** Frozen solid: shivering, slow, freeze damage. */
    public static void freeze(Ctx c, LivingEntity e, int ticks) {
        e.setFrozenTicks(Math.max(e.getFrozenTicks(), e.getMinFreezeDamageTicks() + ticks));
        effect(c, e, net.minecraft.entity.effect.StatusEffects.SLOWNESS, ticks, 3);
        Fx.p(c.w(), ParticleTypes.SNOWFLAKE, e.getBoundingBox().getCenter(), 12, 0.4, 0.05);
    }

    /** Stunned (by lightning): can barely move for a moment. */
    public static void stun(Ctx c, LivingEntity e, int ticks) {
        effect(c, e, net.minecraft.entity.effect.StatusEffects.SLOWNESS, ticks, 4);
        effect(c, e, net.minecraft.entity.effect.StatusEffects.WEAKNESS, ticks, 1);
        Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, e.getBoundingBox().getCenter(), 14, 0.4, 0.2);
    }

    /** Lifts you up for {@code rise} ticks, then holds you floating until {@code ticks}; no fall damage after. */
    public static void hover(Ctx c, int ticks, int rise, double riseSpeed) {
        Powers.safe(c.p(), ticks + 80);
        Scheduler.repeat(c.p(), ticks, age -> {
            Targets.setVel(c.p(), new Vec3d(0, age < rise ? riseSpeed : 0.0, 0));
            c.p().fallDistance = 0;
        });
    }

    // ================================================================== meteors

    /**
     * A meteor (a block, spinning, with a fiery trail) falls from {@code from} onto {@code target} in {@code ticks} ticks.
     * {@code onImpact} gets the impact point.
     */
    public static void meteor(Ctx c, Vec3d from, Vec3d target, BlockState rock, float size, int ticks, int trailColor,
                              Consumer<Vec3d> onImpact) {
        DisplayEntity.BlockDisplayEntity d = Vfx.block(c.w(), from, rock, size, ticks + 6);
        DisplayEntity.ItemDisplayEntity glow = Vfx.glow(c.w(), from, Vfx.Sprite.FLARE, trailColor, size * 2.2f, ticks + 6);
        final float sx = (float) Fx.rand(0.1, 0.3), sz = (float) Fx.rand(0.1, 0.3);
        Scheduler.repeat(null, ticks, age -> {
            double f = (age + 1) / (double) ticks;
            // falls faster and faster
            double e = 0.4 * f + 0.6 * f * f;
            Vec3d at = from.lerp(target, Math.min(1.0, e));
            Vfx.moveTo(d, at);
            Vfx.moveTo(glow, at);
            if (age % 2 == 0) Vfx.blockTo(d, size, new Quaternionf().rotationXYZ(sx * age, 0.15f * age, sz * age), 2);
            double s = Math.max(0.3, size * 0.4);
            Fx.p(c.w(), ParticleTypes.FLAME, at, (int) (4 + size * 3), s, 0.04);
            Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, at.add(from.subtract(target).normalize().multiply(size * 0.6)), (int) (2 + size), s, 0.02);
            Fx.p(c.w(), Fx.dust(trailColor, Math.min(4f, 1.5f + size * 0.5f)), at, (int) (3 + size * 2), s, 0.02);
            if (age % 3 == 0) Fx.p(c.w(), ParticleTypes.LAVA, at, 1, s * 0.5, 0);
        });
        Scheduler.later(null, ticks, () -> {
            Vfx.kill(d);
            Vfx.kill(glow);
            onImpact.accept(target);
        });
    }
}
