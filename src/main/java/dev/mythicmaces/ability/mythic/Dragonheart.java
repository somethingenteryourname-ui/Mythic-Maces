package dev.mythicmaces.ability.mythic;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Bolt;
import dev.mythicmaces.util.Carver;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Dragonheart Mace: Dragon's Roar (smash), Dragonfire (right-click), Dragon Dive (ultimate). */
public final class Dragonheart implements MaceAbility {

    /** A lingering cloud of dragon's breath: burns everything inside except you. */
    private static void breath(Ctx c, Vec3d g, double r, int ticks) {
        Kit.zone(c, g, r, 2.6, ticks, 10, e -> Targets.hitMagic(c, e, 3f * c.power()), age -> {
            if (age % 2 != 0) return;
            for (int i = 0; i < 5; i++) {
                double a = Fx.rand(0, Math.PI * 2), d = Math.sqrt(Fx.rand(0, 1)) * r;
                Vec3d at = g.add(Math.cos(a) * d, Fx.rand(0.1, 1.8), Math.sin(a) * d);
                Fx.p(c.w(), Fx.fade(i % 2 == 0 ? 0xD94CFF : 0x7A1FA8, 0xFF8AF7, 2.2f), at, 1, 0.2, 0);
            }
            if (age % 4 == 0) Fx.p(c.w(), ParticleTypes.PORTAL, g.add(0, 0.6, 0), 6, r * 0.5, 0.4, r * 0.5, 0.05);
            if (age % 6 == 0) Fx.p(c.w(), ParticleTypes.WITCH, g.add(0, 1.0, 0), 3, r * 0.5, 0.5, r * 0.5, 0);
        });
    }

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (8.0 + 3.0 * heft) * c.size();
        float dmg = (float) ((11 + 5 * heft) * c.power());
        roar(c, g, r, dmg, target, heft);
    }

    private static void roar(Ctx c, Vec3d g, double r, float dmg, LivingEntity skip, double heft) {
        Fx.sound(c.w(), g, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.8f, 0.9f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, 1.8f, 0.7f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 2.0f, 0.6f);
        Fx.shake(c.w(), g, (float) (3.0 + heft), 50);
        Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, g.add(0, 0.8, 0), 1, 0, 0);
        Kit.flare(c, g.add(0, 1.2, 0), c.accent(), (float) (6.5 + 2 * heft), 2, 3, 10);
        Kit.orb(c, g.add(0, 1.2, 0), c.color(), (float) (4 + 1.4 * heft), 2, 3, 10);
        Kit.ring(c, g, c.accent(), r * 0.55, 6);
        Fx.burst(c.w(), ParticleTypes.PORTAL, g.add(0, 1, 0), 80, 1.2);
        Fx.burst(c.w(), Fx.dust(c.color(), 2.2f), g.add(0, 1, 0), 60, 0.7);
        Kit.wave(c, g, r, dmg, 1.7, 0.75, c.color(), ParticleTypes.WITCH, skip, null);
        breath(c, g, r * 0.65, (int) (90 + 20 * heft));
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            Scheduler.later(c.p(), 3 + i * 6, () -> {
                Vec3d from = c.eye().add(c.look().multiply(1.0)).add(0, -0.2, 0);
                Vec3d dir = Kit.yawed(c.look(), (k - 1) * 0.07).normalize();
                Fx.sound(c.w(), from, SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, 1.4f, 0.9f + k * 0.1f);
                Fx.burst(c.w(), Fx.dust(c.color(), 1.5f), from, 16, 0.2);
                Bolt.of(c, from, dir.multiply(1.25))
                        .life(60)
                        .sprite(Vfx.Sprite.ORB, 0xFF6AF0, 1.0f)
                        .radius(0.7)
                        .trail(pos -> {
                            Fx.p(c.w(), Fx.dust(c.color(), 1.8f), pos, 3, 0.15, 0);
                            Fx.p(c.w(), ParticleTypes.PORTAL, pos, 3, 0.15, 0.05);
                            Fx.p(c.w(), ParticleTypes.WITCH, pos, 1, 0.1, 0);
                        })
                        .onEnd(pos -> {
                            Vec3d g = Targets.ground(c.w(), pos.add(0, 0.5, 0), 1, 8);
                            Vec3d at = g != null ? g : pos;
                            Kit.flare(c, pos, c.accent(), 4f, 1, 2, 6);
                            Fx.p(c.w(), ParticleTypes.EXPLOSION, pos, 1, 0, 0);
                            Fx.burst(c.w(), ParticleTypes.PORTAL, pos, 40, 0.8);
                            Fx.sound(c.w(), pos, SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, 1.4f, 1.0f);
                            Fx.shake(c.w(), pos, 1.4f, 24);
                            Kit.blast(c, pos, 3.4, 10f * c.power(), 0.8, 0.4, null, null);
                            breath(c, at, 3.6, 90);
                        })
                        .launch();
            });
        }
    }

    @Override
    public void ultimate(Ctx c) {
        Powers.anim(c, Anim.LEAP);
        Powers.safe(c.p(), 120);
        Fx.sound(c.w(), c.feet(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 1.0f);
        Fx.sound(c.w(), c.feet(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 2.0f, 0.8f);
        Fx.p(c.w(), ParticleTypes.EXPLOSION, c.feet().add(0, 0.5, 0), 2, 0.4, 0);
        Kit.ring(c, c.feet(), c.color(), 4, 5);
        Targets.setVel(c.p(), new Vec3d(0, 2.6, 0));
        c.p().fallDistance = 0;
        // soar up on a trail of dragon's breath
        Scheduler.repeat(c.p(), 22, age -> {
            Vec3d at = c.p().getEntityPos();
            Fx.p(c.w(), Fx.dust(c.color(), 2.0f), at, 4, 0.3, 0.2, 0.3, 0.02);
            Fx.p(c.w(), ParticleTypes.PORTAL, at, 6, 0.3, 0.5);
            wings(c, at.add(0, 1.2, 0), age);
            c.p().fallDistance = 0;
            if (age == 12) Fx.sound(c.w(), at, SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 2.0f, 0.9f);
        });
        // then dive at whatever you are looking at
        Scheduler.later(c.p(), 22, () -> {
            Vec3d target = Targets.aimGround(c, 72);
            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 0.7f);
            Powers.kick(c.p(), 1.0f, 10, -6f);
            Scheduler.run(c.p(), age -> {
                Vec3d me = c.p().getEntityPos();
                Vec3d to = target.subtract(me);
                double dist = to.length();
                c.p().fallDistance = 0;
                boolean landed = age > 2 && (c.p().isOnGround() || dist < 2.2);
                if (landed || age > 60) {
                    Vec3d g = Kit.ground(c, me);
                    Targets.setVel(c.p(), Vec3d.ZERO);
                    dragonfall(c, g);
                    return true;
                }
                Targets.setVel(c.p(), to.multiply(Math.min(2.8, dist) / Math.max(0.01, dist)));
                Fx.p(c.w(), Fx.dust(c.color(), 2.2f), me, 6, 0.4, 0.4, 0.4, 0.02);
                Fx.p(c.w(), ParticleTypes.PORTAL, me, 8, 0.4, 0.6);
                wings(c, me.add(0, 1.2, 0), age);
                return false;
            });
        });
    }

    /** Particle wings spread out from your back. */
    private static void wings(Ctx c, Vec3d back, int age) {
        double yaw = Math.toRadians(c.p().getBodyYaw());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d behind = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw)).multiply(0.4);
        double flap = Math.sin(age * 0.6) * 0.6;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= 8; i++) {
                double f = i / 8.0;
                Vec3d at = back.add(behind).add(right.multiply(side * f * 3.2)).add(0, Math.sin(f * Math.PI) * 0.8 + flap * f, 0);
                Fx.p(c.w(), Fx.dust(i % 3 == 0 ? c.accent() : c.color(), 1.6f), at, 1, 0.02, 0);
            }
        }
    }

    private static void dragonfall(Ctx c, Vec3d g) {
        double r = 13 * c.size();
        float dmg = 30f * c.power();
        Fx.sound(c.w(), g, SoundEvents.ENTITY_GENERIC_EXPLODE, 3.0f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 2.5f, 0.5f);
        Fx.shake(c.w(), g, 5.0f, 80);
        Powers.anim(c, Anim.IMPACT);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, g.add(Math.cos(a) * 3, 1, Math.sin(a) * 3), 1, 0, 0);
        }
        Kit.flare(c, g.add(0, 2, 0), 0xFFFFFF, 12f, 2, 3, 12);
        Kit.flare(c, g.add(0, 2, 0), c.accent(), 20f, 2, 4, 14);
        Kit.ring(c, g, c.color(), r * 1.3, 12);
        new Carver(c).crater(g.add(0, -0.5, 0), 4.0, 2.5, 0.25);
        roar(c, g, r, dmg, null, 2.4);
    }
}
