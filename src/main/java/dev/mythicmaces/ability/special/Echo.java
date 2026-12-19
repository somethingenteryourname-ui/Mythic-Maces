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

import java.util.HashSet;
import java.util.Set;

/** Echo Mace: Sonic Shockwave (smash) and Sonic Boom (right-click). Sonic damage ignores armor. */
public final class Echo implements MaceAbility {

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (6.0 + 2.5 * heft) * c.size();
        float dmg = (float) ((4 + 2.5 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 1.8f, 0.8f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT, 1.4f, 0.7f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_SCULK_SHRIEKER_SHRIEK, 0.9f, 0.8f);
        Fx.shake(c.w(), g, (float) (1.4 + heft), 28);
        Kit.flare(c, g.add(0, 0.9, 0), 0x3FF0E0, (float) (3 + heft), 2, 2, 6);
        Fx.burst(c.w(), ParticleTypes.SCULK_SOUL, g.add(0, 0.6, 0), 30, 0.25);
        Kit.ring(c, g, c.color(), r, (int) Math.ceil(r));
        Set<Integer> done = new HashSet<>();
        int steps = (int) Math.ceil(r);
        Scheduler.repeat(null, steps, step -> {
            double rr = step + 1.0;
            int points = 6 + step * 3;
            for (int i = 0; i < points; i++) {
                double a = i * Math.PI * 2 / points + step * 0.3;
                Vec3d at = g.add(Math.cos(a) * rr, 0.9, Math.sin(a) * rr);
                if (step % 2 == 0 && i % 3 == 0) Fx.p(c.w(), ParticleTypes.SONIC_BOOM, at, 1, 0, 0);
                Fx.p(c.w(), Fx.dust(i % 2 == 0 ? c.color() : 0x3FF0E0, 1.4f), at.add(0, -0.5, 0), 1, 0.1, 0);
                if (i % 4 == 0) Fx.p(c.w(), ParticleTypes.SCULK_SOUL, at.add(0, -0.4, 0), 1, 0.05, 0.02);
            }
            for (LivingEntity e : Targets.around(c, g.add(0, 1, 0), rr + 1.0)) {
                if (!done.add(e.getId())) continue;
                if (e != target) Targets.hitSonic(c, e, dmg);
                Targets.knockFrom(e, g, 1.0, 0.4);
                Kit.effect(c, e, StatusEffects.DARKNESS, 120, 0);
                Kit.effect(c, e, StatusEffects.SLOWNESS, 40, 1);
            }
        });
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 1.6f, 1.0f);
        int charge = 14;
        Scheduler.repeat(c.p(), charge, age -> {
            Vec3d hand = c.eye().add(c.look().multiply(1.0)).add(0, -0.3, 0);
            Fx.implode(c.w(), Fx.dust(age % 2 == 0 ? c.color() : 0x3FF0E0, 1.0f), hand, 1.6, 5, 0.15);
            Fx.p(c.w(), ParticleTypes.SCULK_CHARGE_POP, hand, 3, 0.2, 0.02);
        });
        Scheduler.later(c.p(), charge, () -> {
            Vec3d from = c.eye().add(c.look().multiply(1.0)).add(0, -0.2, 0);
            Vec3d dir = c.look();
            double len = 24 * c.size();
            Fx.sound(c.w(), from, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 2.5f, 1.0f);
            Powers.kick(c.p(), 1.4f, 10, 4f);
            Set<Integer> done = new HashSet<>();
            for (double d = 0.5; d <= len; d += 1.0) {
                Vec3d at = from.add(dir.multiply(d));
                Fx.p(c.w(), ParticleTypes.SONIC_BOOM, at, 1, 0, 0);
                if (((int) d) % 2 == 0) Fx.p(c.w(), Fx.dust(c.color(), 1.2f), at, 2, 0.3, 0);
                for (LivingEntity e : Targets.around(c, at, 1.8)) {
                    if (!done.add(e.getId())) continue;
                    Targets.hitSonic(c, e, 12f * c.power());
                    Targets.push(e, dir.multiply(1.6).add(0, 0.4, 0));
                    Kit.effect(c, e, StatusEffects.DARKNESS, 100, 0);
                }
            }
            Kit.flare(c, from.add(dir.multiply(len)), 0x3FF0E0, 2.5f, 1, 1, 5);
        });
    }
}
