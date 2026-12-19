package dev.mythicmaces.ability.special;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Bolt;
import dev.mythicmaces.util.Carver;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Wither Mace: Soul Reap (smash, steals life) and Wither Skulls (right-click). */
public final class Wither implements MaceAbility {

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (5.0 + 2.0 * heft) * c.size();
        float dmg = (float) ((4 + 2.5 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_WITHER_SHOOT, 1.6f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_WITHER_AMBIENT, 0.8f, 0.7f);
        Fx.sound(c.w(), g, SoundEvents.PARTICLE_SOUL_ESCAPE, 2.0f, 0.6f);
        Fx.shake(c.w(), g, (float) (1.0 + heft * 0.8), 20);
        Kit.flare(c, g.add(0, 0.8, 0), 0x6A6472, (float) (3 + heft), 2, 2, 7);
        Kit.ring(c, g, 0x2A2630, r, 7);
        Fx.burst(c.w(), Fx.dust(0x1B181F, 2.0f), g.add(0, 0.6, 0), 50, 0.5);
        Fx.burst(c.w(), ParticleTypes.SOUL, g.add(0, 0.6, 0), 20, 0.2);
        List<LivingEntity> hit = Kit.blast(c, g, r, dmg, 0.4, 0.2, target, e -> Kit.effect(c, e, StatusEffects.WITHER, 120, 1));
        // their souls stream into you and heal you
        int healed = Math.min(6, hit.size());
        for (LivingEntity e : hit) {
            Scheduler.repeat(null, 14, age -> {
                if (!e.isAlive()) return;
                Vec3d from = e.getBoundingBox().getCenter();
                Vec3d to = c.p().getEntityPos().add(0, 1.0, 0);
                Vec3d at = from.lerp(to, (age + 1) / 14.0);
                Fx.p(c.w(), ParticleTypes.SOUL, at, 1, 0.08, 0.01);
                Fx.p(c.w(), Fx.dust(0x2A2630, 1.2f), at, 2, 0.1, 0);
            });
        }
        if (healed > 0) Scheduler.later(c.p(), 14, () -> {
            c.p().heal(2f * healed);
            Fx.p(c.w(), ParticleTypes.SOUL_FIRE_FLAME, c.p().getEntityPos().add(0, 1, 0), 16, 0.4, 0.05);
            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.PARTICLE_SOUL_ESCAPE, 1.2f, 1.2f);
        });
        // souls rise from the ground for a moment
        Kit.zone(c, g, r * 0.8, 2, 40, 40, e -> { }, age -> {
            if (age % 2 == 0) Fx.p(c.w(), ParticleTypes.SOUL, g.add(0, 0.3, 0), 2, r * 0.4, 0.1, r * 0.4, 0.02);
            if (age % 3 == 0) Fx.p(c.w(), ParticleTypes.SMOKE, g.add(0, 0.3, 0), 3, r * 0.4, 0.1, r * 0.4, 0.01);
        });
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        for (int k = 0; k < 3; k++) {
            final int shot = k;
            Scheduler.later(c.p(), 3 + k * 4, () -> {
                Vec3d from = c.eye().add(c.look().multiply(0.9)).add(0, -0.2, 0);
                Vec3d dir = Kit.yawed(c.look(), (shot - 1) * 0.12).normalize();
                Fx.sound(c.w(), from, SoundEvents.ENTITY_WITHER_SHOOT, 1.0f, 1.0f + shot * 0.1f);
                Bolt.of(c, from, dir.multiply(1.25))
                        .life(40)
                        .item(new ItemStack(Items.WITHER_SKELETON_SKULL), 0.7f)
                        .radius(0.55)
                        .trail(pos -> {
                            Fx.p(c.w(), ParticleTypes.SMOKE, pos, 3, 0.1, 0.01);
                            Fx.p(c.w(), Fx.dust(0x1B181F, 1.2f), pos, 1, 0.08, 0);
                        })
                        .onEnd(pos -> {
                            Kit.flare(c, pos, 0x4A4652, 2.6f, 1, 1, 5);
                            Fx.p(c.w(), ParticleTypes.EXPLOSION, pos, 1, 0, 0);
                            Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, pos, 14, 0.4, 0.05);
                            Fx.sound(c.w(), pos, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.8f, 1.3f);
                            Kit.blast(c, pos, 2.8, 7f * c.power(), 0.6, 0.3, null, e -> Kit.effect(c, e, StatusEffects.WITHER, 100, 1));
                            new Carver(c, 2.5f).crater(pos, 1.3, 1.0, 0.3);
                        })
                        .launch();
            });
        }
    }
}
