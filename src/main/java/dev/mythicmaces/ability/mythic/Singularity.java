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
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

/** Singularity Mace: Event Horizon (smash), Void Orbs (right-click), Big Crunch (ultimate). */
public final class Singularity implements MaceAbility {

    /** A black hole: black core, two spinning disks, everything pulled in; then it explodes. */
    private static void blackHole(Ctx c, Vec3d center, double pullRadius, float core, int life, Runnable onCollapse) {
        Kit.orb(c, center, 0x000000, core, 5, life - 4, 4);
        Kit.vortex(c, center, c.color(), core * 3.2f, new Quaternionf().rotationX(1.25f), life + 2, 0.32f);
        Kit.vortex(c, center, c.accent(), core * 2.1f, new Quaternionf().rotationX(1.33f).rotateZ(0.2f), life + 2, -0.45f);
        Kit.pull(c, center, pullRadius, 0.6, life);
        Scheduler.repeat(null, life, age -> {
            Fx.implode(c.w(), ParticleTypes.REVERSE_PORTAL, center, core * 1.6, 10, 0.3);
            Fx.implode(c.w(), Fx.dust(age % 2 == 0 ? c.color() : c.accent(), 1.5f), center, pullRadius * 0.6, 8, 0.8);
            if (age % 5 == 0) {
                Vec3d from = center.add(Fx.rand(-1, 1) * pullRadius * 0.6, Fx.rand(-0.5, 1) * 4, Fx.rand(-1, 1) * pullRadius * 0.6);
                Fx.arc(c.w(), Fx.dust(0xFF8AF0, 0.9f), from, center, 0.8, 8);
            }
            if (age % 10 == 0) Fx.sound(c.w(), center, SoundEvents.BLOCK_RESPAWN_ANCHOR_AMBIENT, 2.0f, 0.5f + age * 0.01f);
        });
        Scheduler.later(null, life, onCollapse);
    }

    /** Loose blocks get torn out of the ground and fly into the black hole (only with destruction on). */
    private static void tear(Ctx c, Carver carver, Vec3d around, Vec3d center, double r, int count) {
        for (int i = 0; i < count; i++) {
            double a = Fx.rand(0, Math.PI * 2), d = Math.sqrt(Fx.rand(0.05, 1)) * r;
            Vec3d g = Targets.ground(c.w(), around.add(Math.cos(a) * d, 2, Math.sin(a) * d), 3, 8);
            if (g == null) continue;
            BlockPos bp = BlockPos.ofFloored(g).down();
            BlockState s = c.w().getBlockState(bp);
            if (!carver.cuttable(bp, s) || !carver.cut(bp)) continue;
            DisplayEntity.BlockDisplayEntity d3 = Vfx.block(c.w(), Vec3d.ofCenter(bp), s, 0.9f, 40);
            if (d3 == null) continue;
            Vec3d start = Vec3d.ofCenter(bp);
            float spin = (float) Fx.rand(0.2, 0.5);
            Scheduler.repeat(null, 30, age -> {
                double f = (age + 1) / 30.0;
                double swirl = f * 4;
                Vec3d rel = start.subtract(center);
                Vec3d turned = Kit.yawed(rel, swirl).multiply(1 - f);
                Vfx.moveTo(d3, center.add(turned));
                if (age % 2 == 0) Vfx.blockTo(d3, (float) Math.max(0.05, 0.9 * (1 - f)), new Quaternionf().rotationXYZ(spin * age, spin * age * 0.7f, 0), 2);
                if (age == 29) Vfx.kill(d3);
            });
        }
    }

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (9.0 + 3.0 * heft) * c.size();
        float dmg = (float) ((12 + 5 * heft) * c.power());
        Vec3d center = g.add(0, 2.4, 0);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_PORTAL_TRIGGER, 1.5f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.6f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 1.8f, 0.6f);
        Fx.shake(c.w(), g, (float) (2.0 + heft), 40);
        Kit.ring(c, g, c.color(), r * 0.7, 8);
        int life = 46;
        Carver carver = new Carver(c);
        Scheduler.repeat(null, life - 10, age -> {
            if (age % 3 == 0) tear(c, carver, g, center, 7, 2);
        });
        blackHole(c, center, r, (float) (2.2 + 0.6 * heft), life, () -> {
            Fx.sound(c.w(), center, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.5f, 0.6f);
            Fx.sound(c.w(), center, SoundEvents.ENTITY_ENDERMAN_SCREAM, 1.0f, 0.5f);
            Fx.shake(c.w(), center, 3.5f, 50);
            Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, center, 1, 0, 0);
            Kit.flare(c, center, c.accent(), 11f, 1, 2, 10);
            Kit.flare(c, center, c.color(), 15f, 2, 2, 12);
            Kit.ring(c, g, c.accent(), r, 10);
            Scheduler.later(null, 3, () -> Kit.ring(c, g, c.color(), r * 0.65, 8));
            Fx.burst(c.w(), ParticleTypes.REVERSE_PORTAL, center, 140, 1.3);
            Fx.burst(c.w(), ParticleTypes.END_ROD, center, 40, 0.9);
            Kit.blast(c, center, r * 0.75, dmg, 2.0, 1.0, target, null);
        });
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        for (int i = 0; i < 5; i++) {
            final int k = i;
            Scheduler.later(c.p(), 2 + i * 3, () -> {
                Vec3d from = c.eye().add(c.look().multiply(1.0)).add(0, -0.25, 0);
                Vec3d dir = Kit.yawed(c.look(), (k - 2) * 0.32).add(0, 0.12, 0).normalize();
                Fx.sound(c.w(), from, SoundEvents.ENTITY_ENDER_EYE_LAUNCH, 1.2f, 0.7f + k * 0.12f);
                Bolt.of(c, from, dir.multiply(0.95))
                        .life(70)
                        .sprite(Vfx.Sprite.ORB, k % 2 == 0 ? c.color() : c.accent(), 0.7f)
                        .homing(0.2)
                        .radius(0.65)
                        .trail(pos -> {
                            Fx.p(c.w(), Fx.dust(k % 2 == 0 ? c.color() : c.accent(), 1.3f), pos, 2, 0.1, 0);
                            Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, pos, 2, 0.1, 0.02);
                        })
                        .onEnd(pos -> {
                            Kit.flare(c, pos, c.accent(), 3.2f, 1, 1, 5);
                            Kit.orb(c, pos, 0x000000, 1.0f, 1, 2, 3);
                            Fx.burst(c.w(), ParticleTypes.REVERSE_PORTAL, pos, 36, 0.5);
                            Fx.sound(c.w(), pos, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.7f, 1.6f);
                            Fx.sound(c.w(), pos, SoundEvents.ENTITY_ENDER_EYE_DEATH, 1.0f, 0.6f);
                            Kit.blast(c, pos, 3.0, 10f * c.power(), 0.8, 0.4, null, null);
                        })
                        .launch();
            });
        }
    }

    @Override
    public void ultimate(Ctx c) {
        Powers.anim(c, Anim.CHANNEL);
        Vec3d g = Kit.ground(c, c.feet());
        Vec3d center = g.add(0, 13, 0);
        double r = 30 * c.size();
        int life = 80;
        Powers.safe(c.p(), life + 80);
        Fx.sound(c.w(), center, SoundEvents.BLOCK_END_PORTAL_SPAWN, 2.0f, 0.6f);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_BEACON_ACTIVATE, 2.0f, 0.4f);
        Kit.rune(c, g, c.color(), 22f, life + 6);
        Carver carver = new Carver(c);
        Scheduler.repeat(null, life - 14, age -> {
            if (age % 2 == 0) tear(c, carver, g, center, 14, 3);
            if (age % 10 == 0) Fx.shake(c.w(), center, 1.2f, 40);
        });
        // the black hole grows
        blackHole(c, center, r, 5.5f, life, () -> {
            Fx.sound(c.w(), center, SoundEvents.ENTITY_GENERIC_EXPLODE, 4.0f, 0.4f);
            Fx.sound(c.w(), center, SoundEvents.ENTITY_GENERIC_EXPLODE, 4.0f, 0.6f);
            Fx.sound(c.w(), center, SoundEvents.ITEM_TRIDENT_THUNDER, 2.5f, 0.6f);
            Fx.sound(c.w(), center, SoundEvents.BLOCK_END_PORTAL_SPAWN, 2.0f, 1.2f);
            Fx.shake(c.w(), center, 6.0f, 110);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, center.add(Math.cos(a) * 6, Fx.rand(-3, 3), Math.sin(a) * 6), 1, 0, 0);
            }
            Kit.flare(c, center, 0xFFFFFF, 24f, 2, 4, 16);
            Kit.flare(c, center, c.accent(), 34f, 2, 4, 18);
            Kit.flare(c, center, c.color(), 44f, 3, 4, 20);
            Kit.ring(c, g, c.accent(), r, 14);
            Scheduler.later(null, 3, () -> Kit.ring(c, g, c.color(), r * 0.7, 12));
            Scheduler.later(null, 6, () -> Kit.ring(c, g, 0xFFFFFF, r * 0.4, 10));
            Fx.burst(c.w(), ParticleTypes.END_ROD, center, 200, 2.0);
            Fx.burst(c.w(), ParticleTypes.REVERSE_PORTAL, center, 200, 2.0);
            for (LivingEntity e : Targets.around(c, center, r)) {
                double d = e.getEntityPos().distanceTo(center);
                Targets.hit(c, e, (float) (35 * c.power() * Math.max(0.55, 1 - d / (r + 4) * 0.45)));
                Targets.knockFrom(e, center, 3.0, 1.2);
            }
        });
    }
}
