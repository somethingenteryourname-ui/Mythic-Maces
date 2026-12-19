package dev.mythicmaces.ability.special;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.HashSet;
import java.util.Set;

/** Tidal Mace: Tidal Wave (smash) and Riptide Rush (right-click). */
public final class Tidal implements MaceAbility {

    private static final BlockState WATER = Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState();
    private static final BlockState DEEP = Blocks.BLUE_STAINED_GLASS.getDefaultState();

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (5.5 + 2.5 * heft) * c.size();
        float dmg = (float) ((4 + 3 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_GENERIC_SPLASH, 2.0f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.AMBIENT_UNDERWATER_EXIT, 1.4f, 0.8f);
        Fx.shake(c.w(), g, (float) (1.2 + heft), 24);
        c.p().extinguish();
        Kit.flare(c, g.add(0, 0.8, 0), 0x9FE8FF, (float) (3 + heft), 2, 2, 6);
        Fx.burst(c.w(), ParticleTypes.SPLASH, g.add(0, 0.6, 0), 80, 0.8);
        Kit.wave(c, g, r, dmg, 1.7, 0.45, c.color(), ParticleTypes.SPLASH, target, e -> {
            e.extinguish();
            Kit.effect(c, e, StatusEffects.SLOWNESS, 60, 1);
            if (e.isFireImmune()) Targets.hitMagic(c, e, dmg * 0.8f); // fire creatures hate water
        });
        // the wave crest: a ring of water rolling outward
        int rings = (int) Math.ceil(r);
        int budget = 140;
        for (int s = 1; s <= rings && budget > 0; s++) {
            final int step = s;
            int points = Math.max(6, s * 3);
            for (int i = 0; i < points && budget > 0; i++, budget--) {
                double a = i * Math.PI * 2 / points + Fx.rand(-0.1, 0.1);
                Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
                Scheduler.later(null, step, () -> crest(c, Kit.ground(c, g.add(out.multiply(step))), out, 0.6 + 0.35 * heft));
            }
            Scheduler.later(null, step, () -> {
                if (step % 2 == 0) Fx.sound(c.w(), g.add(0, 0, 0), SoundEvents.ENTITY_GENERIC_SPLASH, 1.0f, 0.6f + step * 0.05f);
            });
        }
    }

    /** One piece of the wave: water rises out of the ground and splashes back down. */
    private static void crest(Ctx c, Vec3d at, Vec3d out, double height) {
        DisplayEntity.BlockDisplayEntity d = Vfx.block(c.w(), at, Fx.random().nextInt(3) == 0 ? DEEP : WATER, 0.01f, 14);
        if (d == null) return;
        float yaw = (float) Math.atan2(out.x, out.z);
        Quaternionf rot = new Quaternionf().rotationY(yaw);
        Kit.pillarShape(d, 1.0f, 0.05f, rot, 0);
        Vfx.next(null, () -> Kit.pillarShape(d, 1.05f, (float) height, rot, 4));
        Scheduler.later(null, 6, () -> Kit.pillarShape(d, 1.1f, 0.02f, rot, 6));
        Fx.p(c.w(), ParticleTypes.SPLASH, at.add(0, height, 0), 6, 0.4, 0.1);
        Fx.p(c.w(), ParticleTypes.BUBBLE_POP, at.add(0, height * 0.6, 0), 2, 0.3, 0.05);
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        Vec3d l = c.look();
        Fx.sound(c.w(), c.eye(), SoundEvents.ITEM_TRIDENT_RIPTIDE_3, 1.5f, 1.0f);
        Fx.burst(c.w(), ParticleTypes.SPLASH, c.feet().add(0, 0.5, 0), 50, 0.6);
        Targets.setVel(c.p(), l.multiply(2.3 + 0.08 * c.buff()).add(0, 0.18, 0));
        c.p().fallDistance = 0;
        c.p().useRiptide(16, 8f * c.power(), c.stack());
        Powers.safe(c.p(), 40);
        Set<Integer> hitIds = new HashSet<>();
        Scheduler.repeat(c.p(), 16, age -> {
            Vec3d at = c.p().getEntityPos().add(0, 0.9, 0);
            for (int i = 0; i < 6; i++) {
                double a = age * 1.1 + i * Math.PI / 3;
                Vec3d off = Kit.yawed(new Vec3d(Math.cos(a) * 0.9, Math.sin(a) * 0.9, 0), Math.toRadians(-c.p().getYaw()));
                Fx.p(c.w(), Fx.dust(i % 2 == 0 ? 0x46E8D2 : 0x1E8FFF, 1.3f), at.add(off), 1, 0.05, 0);
            }
            Fx.p(c.w(), ParticleTypes.SPLASH, at, 8, 0.5, 0.1);
            Fx.p(c.w(), ParticleTypes.BUBBLE, at, 4, 0.4, 0.05);
            for (LivingEntity e : Targets.around(c, at, 2.4)) {
                if (!hitIds.add(e.getId())) continue;
                Targets.hit(c, e, 8f * c.power());
                Targets.knockFrom(e, at.subtract(l.multiply(2)), 1.4, 0.5);
                Fx.p(c.w(), ParticleTypes.SPLASH, e.getBoundingBox().getCenter(), 20, 0.4, 0.2);
                Fx.sound(c.w(), at, SoundEvents.ITEM_TRIDENT_HIT, 1.0f, 0.9f);
            }
        });
    }
}
