package dev.mythicmaces.ability.special;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Solar Mace: Solar Flare (smash, heals you, burns undead) and Sunbeam (right-click). */
public final class Solar implements MaceAbility {

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (5.0 + 2.5 * heft) * c.size();
        float dmg = (float) ((5 + 3 * heft) * c.power());
        Vec3d mid = g.add(0, 1.2, 0);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.8f, 1.6f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_TOTEM_USE, 0.45f, 1.4f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 1.8f);
        Fx.shake(c.w(), g, (float) (1.0 + heft * 0.8), 20);
        Kit.flare(c, mid, 0xFFF6CC, (float) (5 + 2 * heft), 2, 3, 9);
        Kit.orb(c, mid, c.color(), (float) (2.6 + heft), 2, 3, 9);
        // rays of light shoot outward
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2 / 14;
            Vec3d end = mid.add(Math.cos(a) * r, Fx.rand(-0.4, 1.2), Math.sin(a) * r);
            Fx.line(c.w(), Fx.dust(i % 2 == 0 ? 0xFFE27A : 0xFFFFFF, 1.1f), mid, end, 0.35, 1, 0.02);
        }
        Fx.burst(c.w(), ParticleTypes.END_ROD, mid, 40, 0.4);
        Kit.wave(c, g, r, dmg, 0.6, 0.3, c.color(), ParticleTypes.END_ROD, target, e -> {
            Kit.effect(c, e, StatusEffects.GLOWING, 200, 0);
            if (Targets.undead(e)) {
                Targets.hitMagic(c, e, dmg);
                e.setOnFireFor(6);
            }
        });
        c.p().heal((float) (4 + 2 * heft));
        Kit.effect(c, c.p(), StatusEffects.REGENERATION, 80, 1);
        Fx.p(c.w(), ParticleTypes.HEART, c.p().getEntityPos().add(0, 2, 0), 3, 0.3, 0);
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.SKY);
        Vec3d at = Targets.aimGround(c, 40);
        int life = 64;
        double r = 3.0 * c.size();
        Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_ACTIVATE, 2.0f, 0.9f);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.4f);
        Kit.rune(c, at, c.color(), (float) (r * 2.6), life + 4);
        Kit.beam(c, at, 0xFFE9A0, (float) (r * 1.4), 42f, 4, life - 8, 6);
        Kit.beam(c, at, 0xFFFFFF, (float) (r * 0.55), 42f, 4, life - 8, 6);
        Kit.flare(c, at.add(0, 0.6, 0), 0xFFF6CC, (float) (r * 2.2), 4, life - 10, 6);
        Kit.zone(c, at, r, 40, life, 5, e -> {
            Targets.hit(c, e, (Targets.undead(e) ? 6f : 3f) * c.power());
            e.setOnFireFor(4);
        }, age -> {
            Fx.p(c.w(), ParticleTypes.END_ROD, at.add(0, 6, 0), 3, r * 0.5, 5, r * 0.5, 0.05);
            Fx.p(c.w(), Fx.dust(0xFFE27A, 1.6f), at.add(0, 3, 0), 4, r * 0.4, 3, r * 0.4, 0);
            if (age % 2 == 0) Fx.p(c.w(), ParticleTypes.FLAME, at.add(0, 0.2, 0), 3, r * 0.5, 0.05, r * 0.5, 0.02);
            if (age % 12 == 0) Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_AMBIENT, 1.6f, 1.4f);
        });
        Scheduler.later(null, life, () -> Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.4f, 1.2f));
    }
}
