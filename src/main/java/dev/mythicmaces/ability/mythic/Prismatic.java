package dev.mythicmaces.ability.mythic;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Carver;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * Prismatic Mace: Prism Burst (smash), Rainbow Beam (right-click), Supernova (ultimate).
 * Each of the seven colors carries a different element: fire, force, lightning, poison, frost, lift, void.
 */
public final class Prismatic implements MaceAbility {

    private static final int[] RAINBOW = Fx.RAINBOW;

    /** What a color does to an enemy it hits. */
    private static void element(Ctx c, LivingEntity e, int color, Vec3d center) {
        switch (color) {
            case 0 -> e.setOnFireFor(6);
            case 1 -> Targets.knockFrom(e, center, 1.4, 0.4);
            case 2 -> {
                Kit.lightning(c.w(), e.getEntityPos());
                Kit.stun(c, e, 30);
            }
            case 3 -> Kit.effect(c, e, StatusEffects.POISON, 100, 1);
            case 4 -> Kit.freeze(c, e, 80);
            case 5 -> Targets.setVel(e, new Vec3d(0, 1.0, 0));
            default -> Targets.pullTo(e, center, 1.2);
        }
    }

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (8.0 + 3.0 * heft) * c.size();
        float dmg = (float) ((12 + 5 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 2.0f, 0.7f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 2.0f, 0.8f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.6f, 1.4f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_TRIDENT_THUNDER, 0.8f, 1.2f);
        Fx.shake(c.w(), g, (float) (3.0 + heft), 50);
        Fx.burst(c.w(), ParticleTypes.FIREWORK, g.add(0, 1, 0), 60, 0.6);
        Fx.burst(c.w(), ParticleTypes.END_ROD, g.add(0, 1, 0), 40, 0.5);
        Kit.flare(c, g.add(0, 1.2, 0), 0xFFFFFF, (float) (5 + 2 * heft), 2, 3, 9);
        // seven rainbow shockwaves, one after another, each with its own element
        for (int i = 0; i < 7; i++) {
            final int k = i;
            Scheduler.later(null, i * 2, () -> {
                int col = RAINBOW[k];
                Kit.flare(c, g.add(0, 1.2, 0), col, (float) (3 + k * 0.9 + heft), 1, 2, 6);
                wave(c, g, r * (0.62 + 0.06 * k), dmg * 0.2f, col, k, target);
                Fx.sound(c.w(), g, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 0.6f + k * 0.2f);
            });
        }
    }

    /** One colored shockwave (its own small version of Kit.wave, so each color applies its element). */
    private static void wave(Ctx c, Vec3d center, double radius, float damage, int col, int element, LivingEntity skip) {
        Set<Integer> done = new HashSet<>();
        int steps = (int) Math.ceil(radius);
        Kit.ring(c, center, col, radius, steps + 1);
        Scheduler.repeat(null, steps, step -> {
            double rr = step + 1.0;
            int points = (int) Math.max(10, rr * 5);
            for (int i = 0; i < points; i++) {
                double a = i * Math.PI * 2 / points + element * 0.2;
                Vec3d at = center.add(Math.cos(a) * rr, 0.3 + element * 0.12, Math.sin(a) * rr);
                if (i % 2 == 0) Fx.p(c.w(), Fx.dust(col, 1.5f), at, 1, 0.05, 0);
            }
            for (LivingEntity e : Targets.around(c, center.add(0, 1, 0), rr + 1.0)) {
                if (!done.add(e.getId())) continue;
                if (e != skip) Targets.hit(c, e, damage);
                element(c, e, element, center);
            }
        });
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        int charge = 10;
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.6f, 1.2f);
        Scheduler.repeat(c.p(), charge, age -> {
            Vec3d hand = c.eye().add(c.look().multiply(1.0)).add(0, -0.3, 0);
            for (int i = 0; i < 7; i++) {
                double a = age * 0.6 + i * Math.PI * 2 / 7;
                Vec3d from = hand.add(Math.cos(a) * 1.5, Math.sin(a) * 1.5, 0);
                Fx.vel(c.w(), Fx.dust(RAINBOW[i], 1.2f), from, hand.subtract(from), 0.25);
            }
        });
        Scheduler.later(c.p(), charge, () -> {
            Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_BEACON_ACTIVATE, 2.0f, 1.8f);
            Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.6f, 1.6f);
            Powers.kick(c.p(), 1.0f, 14, 3f);
            int life = 22;
            double len = 36 * c.size();
            // a solid glowing beam (rotated light columns) with rainbow spirals wound around it
            DisplayEntity.ItemDisplayEntity core = Vfx.sprite(c.w(), c.eye(), Vfx.Sprite.BEAM, 0xFFFFFF, DisplayEntity.BillboardMode.FIXED, 0.01f, life + 2);
            DisplayEntity.ItemDisplayEntity outer = Vfx.sprite(c.w(), c.eye(), Vfx.Sprite.BEAM, 0xFF6AD5, DisplayEntity.BillboardMode.FIXED, 0.01f, life + 2);
            Carver carver = new Carver(c);
            Set<Integer> burned = new HashSet<>();
            Scheduler.repeat(c.p(), life, age -> {
                Vec3d from = c.eye().add(c.look().multiply(1.1)).add(0, -0.25, 0);
                Vec3d dir = c.look();
                Quaternionf rot = new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z);
                float wid = age < 3 ? 0.3f * (age + 1) : age > life - 4 ? 0.3f * (life - age) : 1.0f;
                beamShape(core, from, rot, wid * 0.45f, (float) len);
                beamShape(outer, from, rot, wid * 1.1f, (float) len);
                Vec3d side = new Vec3d(-dir.z, 0, dir.x);
                if (side.lengthSquared() < 1e-4) side = new Vec3d(1, 0, 0);
                side = side.normalize();
                Vec3d up = side.crossProduct(dir).normalize();
                for (double d = 0.5; d < len; d += 0.9) {
                    Vec3d at = from.add(dir.multiply(d));
                    int k = ((int) (d / 0.9) + age) % 7;
                    double a = d * 0.7 + age * 0.8;
                    Vec3d off = side.multiply(Math.cos(a) * 0.8).add(up.multiply(Math.sin(a) * 0.8));
                    Fx.p(c.w(), Fx.dust(RAINBOW[k], 1.3f), at.add(off), 1, 0.02, 0);
                    if (((int) d) % 3 == 0) Fx.p(c.w(), Fx.dust(RAINBOW[(k + 3) % 7], 1.3f), at.subtract(off), 1, 0.02, 0);
                }
                if (age % 3 == 0) {
                    for (LivingEntity e : Targets.inBox(c, new net.minecraft.util.math.Box(from, from.add(dir.multiply(len))).expand(2))) {
                        Vec3d center = e.getBoundingBox().getCenter();
                        Vec3d rel = center.subtract(from);
                        double t = rel.dotProduct(dir);
                        if (t < 0 || t > len || rel.subtract(dir.multiply(t)).length() > 1.9) continue;
                        Targets.hit(c, e, 6f * c.power());
                        Targets.push(e, dir.multiply(0.5).add(0, 0.15, 0));
                        e.setOnFireFor(3);
                        Fx.p(c.w(), ParticleTypes.FIREWORK, center, 6, 0.3, 0.1);
                    }
                    // the beam burns a rainbow tunnel through the world (with destruction on)
                    for (double d = 2; d < len; d += 1.0) {
                        BlockPos bp = BlockPos.ofFloored(from.add(dir.multiply(d)));
                        if (burned.add((int) (bp.asLong() & 0x7fffffff)) && carver.cuttable(bp, c.w().getBlockState(bp))) carver.cut(bp, 0.05, dir.multiply(0.3));
                    }
                }
                if (age % 4 == 0) Fx.sound(c.w(), from, SoundEvents.BLOCK_BEACON_AMBIENT, 1.6f, 2.0f);
            });
        });
    }

    /** Lays a light column along {@code rot} starting at {@code from}. */
    private static void beamShape(DisplayEntity d, Vec3d from, Quaternionf rot, float width, float length) {
        if (d == null || d.isRemoved()) return;
        Vfx.moveTo(d, from);
        Vector3f t = rot.transform(new Vector3f(0, length / 2f, 0), new Vector3f());
        Vfx.set(d, t, rot, new Vector3f(width, length, width), 1);
    }

    @Override
    public void ultimate(Ctx c) {
        Powers.anim(c, Anim.CHANNEL);
        int channel = 50;
        Kit.hover(c, channel + 4, 14, 0.3);
        Vec3d g0 = Kit.ground(c, c.feet());
        Kit.rune(c, g0, 0xFFFFFF, 18f, channel + 6);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_BEACON_ACTIVATE, 2.0f, 0.5f);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_END_PORTAL_SPAWN, 1.0f, 1.6f);
        // the light of every color spirals into you
        Scheduler.repeat(c.p(), channel, age -> {
            Vec3d me = c.p().getEntityPos().add(0, 1, 0);
            float f = age / (float) channel;
            for (int i = 0; i < 7; i++) {
                double a = age * 0.35 + i * Math.PI * 2 / 7;
                double rr = 14 * (1 - f) + 1.5;
                Vec3d at = me.add(Math.cos(a) * rr, Math.sin(age * 0.2 + i) * 2 * (1 - f), Math.sin(a) * rr);
                Fx.vel(c.w(), Fx.dust(RAINBOW[i], 2.0f), at, me.subtract(at), 0.35);
                Fx.p(c.w(), Fx.dust(RAINBOW[i], 1.4f), at, 2, 0.15, 0);
            }
            Fx.sphere(c.w(), Fx.dust(Fx.hue(age / 20f), 1.1f), me, 1.2 + f * 0.8, 20);
            if (age % 6 == 0) Fx.sound(c.w(), me, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 0.5f + f * 1.5f);
            if (age % 10 == 0) Powers.kick(c.p(), 0.4f + f, 6, 0f);
        });
        Scheduler.later(c.p(), channel, () -> {
            Vec3d me = c.p().getEntityPos().add(0, 1, 0);
            Vec3d g = Kit.ground(c, me);
            double r = 24 * c.size();
            float dmg = 40f * c.power();
            Fx.sound(c.w(), me, SoundEvents.ENTITY_GENERIC_EXPLODE, 4.0f, 0.6f);
            Fx.sound(c.w(), me, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 3.0f, 0.6f);
            Fx.sound(c.w(), me, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST_FAR, 3.0f, 0.8f);
            Fx.sound(c.w(), me, SoundEvents.BLOCK_BEACON_ACTIVATE, 3.0f, 0.5f);
            Fx.sound(c.w(), me, SoundEvents.ITEM_TRIDENT_THUNDER, 2.0f, 0.8f);
            Fx.shake(c.w(), me, 6.0f, 110);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, me.add(Math.cos(a) * 5, Fx.rand(-2, 2), Math.sin(a) * 5), 1, 0, 0);
            }
            Kit.flare(c, me, 0xFFFFFF, 14f, 2, 4, 14);
            for (int i = 0; i < 7; i++) {
                final int k = i;
                Scheduler.later(null, i, () -> {
                    Kit.flare(c, me, RAINBOW[k], 16f + k * 4.5f, 2, 3, 14);
                    wave(c, g, r * (0.55 + 0.065 * k), dmg * 0.18f, RAINBOW[k], k, null);
                });
            }
            Fx.burst(c.w(), ParticleTypes.FIREWORK, me, 220, 1.8);
            Fx.burst(c.w(), ParticleTypes.END_ROD, me, 160, 1.6);
        });
    }
}
