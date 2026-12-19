package dev.mythicmaces.ability.special;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

/** Crystal Mace: Crystal Eruption (smash) and Crystal Fortress (right-click). */
public final class Crystal implements MaceAbility {

    private static final BlockState AMETHYST = Blocks.AMETHYST_BLOCK.getDefaultState();
    private static final BlockState BUDDING = Blocks.BUDDING_AMETHYST.getDefaultState();

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (4.5 + 2.0 * heft) * c.size();
        float dmg = (float) ((5 + 3 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 2.0f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 1.6f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 1.2f, 1.2f);
        Fx.shake(c.w(), g, (float) (1.2 + heft), 24);
        Kit.flare(c, g.add(0, 0.8, 0), c.accent(), (float) (3 + heft), 2, 2, 7);
        Fx.burst(c.w(), ParticleTypes.END_ROD, g.add(0, 0.6, 0), 40, 0.3);
        Kit.wave(c, g, r, dmg, 0.6, 0.85, c.color(), ParticleTypes.END_ROD, target,
                e -> Kit.effect(c, e, StatusEffects.SLOWNESS, 60, 2));
        // two rings of giant crystals erupt, then shatter
        int[] counts = {(int) (6 + heft * 2), (int) (10 + heft * 3)};
        double[] dist = {r * 0.42, r * 0.85};
        for (int ringI = 0; ringI < 2; ringI++) {
            for (int i = 0; i < counts[ringI]; i++) {
                double a = i * Math.PI * 2 / counts[ringI] + ringI * 0.3 + Fx.rand(-0.1, 0.1);
                Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
                Vec3d base = Kit.ground(c, g.add(out.multiply(dist[ringI])));
                float h = (float) ((ringI == 0 ? Fx.rand(2.4, 3.4) : Fx.rand(1.6, 2.6)) * (0.8 + 0.2 * heft));
                float wid = (float) Fx.rand(0.6, 1.0);
                int delay = ringI * 3 + (int) (dist[ringI] * 0.5);
                BlockState s = i % 3 == 0 ? BUDDING : AMETHYST;
                Quaternionf tilt = Kit.lean(out, 0.6);
                Scheduler.later(null, delay, () -> {
                    Kit.spike(c, base.add(0, -0.3, 0), s, wid, h, tilt, 3, 30, 3);
                    Fx.sound(c.w(), base, SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 0.8f, 0.6f + (float) Fx.rand(0, 0.5));
                    Fx.p(c.w(), Fx.dust(0xE2B6FF, 1.2f), base.add(0, 0.5, 0), 6, 0.3, 0.1);
                });
                Scheduler.later(null, delay + 33, () -> {
                    Vec3d tip = base.add(0, h * 0.6, 0);
                    Fx.p(c.w(), Fx.block(AMETHYST), tip, 16, 0.3, h * 0.25, 0.3, 0.15);
                    Fx.p(c.w(), ParticleTypes.END_ROD, tip, 4, 0.3, 0.1);
                    if (Fx.random().nextInt(3) == 0) Fx.sound(c.w(), tip, SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 1.0f, 1.2f);
                });
            }
        }
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.SKY);
        Vec3d center = c.feet();
        int life = 120;
        double r = 5.2;
        Fx.sound(c.w(), center, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 2.0f, 0.8f);
        Fx.sound(c.w(), center, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f, 1.6f);
        Kit.effect(c, c.p(), StatusEffects.RESISTANCE, life, 2);
        Kit.effect(c, c.p(), StatusEffects.ABSORPTION, life, 1);
        Kit.rune(c, center, c.color(), 11.5f, life);
        int n = 16;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
            Vec3d base = Kit.ground(c, center.add(out.multiply(r)));
            Quaternionf tilt = Kit.lean(out.multiply(-1), 0.25);
            int delay = i;
            Scheduler.later(null, delay, () -> {
                Kit.spike(c, base.add(0, -0.3, 0), budding(delay) ? BUDDING : AMETHYST, 1.1f, (float) Fx.rand(2.8, 3.6), tilt, 4, life - delay - 10, 6);
                Fx.sound(c.w(), base, SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 1.0f, 0.8f);
            });
        }
        Kit.zone(c, center, r + 1.2, 3.5, life, 2, e -> {
            // enemies inside the fortress get shoved out
            Vec3d d = e.getEntityPos().subtract(center);
            if (d.horizontalLength() < r + 0.6) Targets.knockFrom(e, center, 0.35, 0.1);
            if (c.w().getTime() % 10 == 0) Targets.hit(c, e, 1f * c.power());
        }, age -> {
            if (age % 3 == 0) {
                double a = Fx.rand(0, Math.PI * 2);
                Fx.p(c.w(), ParticleTypes.END_ROD, center.add(Math.cos(a) * r, Fx.rand(0.5, 3), Math.sin(a) * r), 1, 0.05, 0.01);
            }
            if (age % 20 == 0) Fx.sound(c.w(), center, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.8f + (float) Fx.rand(0, 0.6));
        });
    }

    private static boolean budding(int k) {
        return k % 3 == 0;
    }
}
