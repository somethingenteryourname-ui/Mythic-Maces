package dev.mythicmaces.ability.mythic;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Carver;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Starfall Mace: Meteor Impact (smash), Meteor Shower (right-click), Extinction Event (ultimate). */
public final class Starfall implements MaceAbility {

    private static final BlockState MAGMA = Blocks.MAGMA_BLOCK.getDefaultState();
    private static final BlockState ROCK = Blocks.BLACKSTONE.getDefaultState();

    /** Burning ground after an impact. */
    private static void burn(Ctx c, Vec3d g, double r, int ticks) {
        Kit.zone(c, g, r, 1.6, ticks, 10, e -> {
            e.setOnFireFor(4);
            Targets.hit(c, e, 2f * c.power());
        }, age -> {
            for (int i = 0; i < 6; i++) {
                double a = Fx.rand(0, Math.PI * 2), d = Math.sqrt(Fx.rand(0, 1)) * r;
                Vec3d at = g.add(Math.cos(a) * d, 0.1, Math.sin(a) * d);
                Fx.p(c.w(), ParticleTypes.FLAME, at, 1, 0.1, 0.02);
                if (i == 0 && age % 2 == 0) Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, at.add(0, 0.4, 0), 1, 0.2, 0.02);
                if (i == 1 && age % 5 == 0) Fx.p(c.w(), ParticleTypes.LAVA, at, 1, 0.1, 0);
            }
        });
    }

    /** Rock and magma fly out of an impact. */
    private static void debrisBurst(Ctx c, Vec3d g, int count, double speed) {
        BlockState ground = Kit.groundState(c, g);
        for (int i = 0; i < count; i++) {
            double a = Fx.rand(0, Math.PI * 2);
            Vec3d fling = new Vec3d(Math.cos(a) * speed, Fx.rand(0.5, 1.0) * speed * 1.4, Math.sin(a) * speed);
            BlockState s = i % 3 == 0 ? MAGMA : i % 3 == 1 ? ROCK : ground;
            Kit.debris(c, g.add(0, 0.6, 0), s, fling, (float) Fx.rand(0.35, 0.75));
        }
    }

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (7.0 + 3.0 * heft) * c.size();
        float dmg = (float) ((10 + 5 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.2f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 2.0f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, 1.6f, 0.7f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_TRIDENT_THUNDER, 0.9f, 0.6f);
        Fx.shake(c.w(), g, (float) (3.0 + heft), 56);
        Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, g.add(0, 0.8, 0), 1, 0, 0);
        Kit.flare(c, g.add(0, 1.2, 0), 0xFFC27A, (float) (7 + 2.5 * heft), 2, 3, 11);
        Kit.orb(c, g.add(0, 1.2, 0), c.color(), (float) (4.5 + 1.5 * heft), 2, 3, 11);
        Kit.ring(c, g, c.accent(), r * 0.6, 6);
        Fx.ringOut(c.w(), ParticleTypes.FLAME, g.add(0, 0.2, 0), 1.0, 70, 0.7);
        Fx.burst(c.w(), ParticleTypes.LAVA, g.add(0, 0.5, 0), 20, 0.6);
        debrisBurst(c, g, (int) (12 + 6 * heft), 0.55);
        new Carver(c).crater(g.add(0, -0.5, 0), 2.2 + 1.1 * heft, 1.4 + 0.8 * heft, 0.3);
        if (target != null) target.setOnFireFor(10);
        Kit.wave(c, g, r, dmg, 1.5, 0.85, c.color(), ParticleTypes.FLAME, target, e -> e.setOnFireFor(8));
        burn(c, g, r * 0.6, 80);
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.SKY);
        Vec3d target = Targets.aimGround(c, 48);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, 1.2f, 0.7f);
        Fx.sound(c.w(), target, SoundEvents.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
        Kit.rune(c, target, c.color(), (float) (13 * c.size()), 70);
        int meteors = (int) (9 + c.buff());
        for (int i = 0; i < meteors; i++) {
            final int k = i;
            Scheduler.later(null, 6 + i * 4, () -> {
                double a = Fx.rand(0, Math.PI * 2), d = k == 0 ? 0 : Math.sqrt(Fx.rand(0.05, 1)) * 6.5 * c.size();
                Vec3d land = Kit.ground(c, target.add(Math.cos(a) * d, 0, Math.sin(a) * d));
                Vec3d from = land.add(Fx.rand(-14, 14), 42, Fx.rand(-14, 14));
                Kit.meteor(c, from, land, k % 3 == 2 ? ROCK : MAGMA, (float) Fx.rand(0.9, 1.5), 16, c.color(), pos -> impact(c, pos, 1.0));
            });
        }
    }

    private static void impact(Ctx c, Vec3d pos, double scale) {
        Fx.p(c.w(), ParticleTypes.EXPLOSION, pos.add(0, 0.5, 0), 2, 0.4, 0);
        Kit.flare(c, pos.add(0, 0.8, 0), 0xFFB060, (float) (3.4 * scale), 1, 1, 6);
        Kit.ring(c, pos, c.accent(), 3.5 * scale, 5);
        Fx.ringOut(c.w(), ParticleTypes.FLAME, pos.add(0, 0.2, 0), 0.5, 24, 0.45);
        Fx.sound(c.w(), pos, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.3f, 0.9f + (float) Fx.rand(0, 0.3));
        Fx.shake(c.w(), pos, 1.6f, 26);
        debrisBurst(c, pos, 5, 0.4);
        new Carver(c).crater(pos.add(0, -0.5, 0), 1.6 * scale, 1.1 * scale, 0.3);
        Kit.blast(c, pos, 3.6 * scale, 11f * c.power(), 0.9, 0.6, null, e -> e.setOnFireFor(6));
    }

    @Override
    public void ultimate(Ctx c) {
        Powers.anim(c, Anim.CHANNEL);
        Vec3d target = Targets.aimGround(c, 64);
        int fall = 70;
        Fx.sound(c.w(), target, SoundEvents.BLOCK_END_PORTAL_SPAWN, 1.6f, 0.5f);
        Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_WITHER_SPAWN, 0.6f, 1.4f);
        Kit.rune(c, target, 0xFF3B1A, 26f, fall + 10);
        // the shadow of the meteor grows on the ground
        Scheduler.repeat(null, fall, age -> {
            if (age % 10 == 0) Kit.ring(c, target, age > fall - 20 ? 0xFF2A10 : c.color(), 10 + age * 0.12, 8);
            if (age % 14 == 0) Fx.sound(c.w(), target, SoundEvents.ENTITY_WARDEN_EMERGE, 1.6f, 0.5f);
            if (age % 4 == 0) Fx.p(c.w(), ParticleTypes.FLAME, target.add(0, 0.2, 0), 6, 6, 0.1, 6, 0.01);
        });
        Vec3d from = target.add(28, 90, 18);
        Kit.meteor(c, from, target, MAGMA, 7.5f, fall, c.color(), pos -> extinction(c, pos));
    }

    private static void extinction(Ctx c, Vec3d pos) {
        double r = 26 * c.size();
        Fx.sound(c.w(), pos, SoundEvents.ENTITY_GENERIC_EXPLODE, 4.0f, 0.5f);
        Fx.sound(c.w(), pos, SoundEvents.ENTITY_GENERIC_EXPLODE, 4.0f, 0.35f);
        Fx.sound(c.w(), pos, SoundEvents.ITEM_TRIDENT_THUNDER, 2.5f, 0.5f);
        Fx.sound(c.w(), pos, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 0.5f);
        Fx.shake(c.w(), pos, 6.0f, 110);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, pos.add(Math.cos(a) * 5, 1.5, Math.sin(a) * 5), 1, 0, 0);
        }
        Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, pos.add(0, 2, 0), 1, 0, 0);
        Kit.flare(c, pos.add(0, 4, 0), 0xFFE0A8, 30f, 3, 6, 20);
        Kit.orb(c, pos.add(0, 4, 0), 0xFF4A12, 20f, 3, 6, 20);
        Kit.ring(c, pos, 0xFFE0A8, r, 14);
        Scheduler.later(null, 3, () -> Kit.ring(c, pos, c.color(), r * 0.75, 12));
        Scheduler.later(null, 6, () -> Kit.ring(c, pos, c.accent(), r * 0.5, 10));
        debrisBurst(c, pos, 40, 0.9);
        new Carver(c, 25f).crater(pos.add(0, -0.5, 0), 8.0 * c.size(), 5.0, 0.15);
        Kit.wave(c, pos, r, 40f * c.power(), 2.6, 1.4, c.color(), ParticleTypes.FLAME, null, e -> e.setOnFireFor(12));
        burn(c, pos, 13, 160);
        // a mushroom cloud of smoke and fire rises
        Scheduler.repeat(null, 90, age -> {
            double h = Math.min(26, age * 0.45);
            Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, pos.add(0, h, 0), 10, 2 + h * 0.1, 1.0, 2 + h * 0.1, 0.03);
            Fx.p(c.w(), ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.add(0, h * 0.6, 0), 2, 1.6, h * 0.25, 1.6, 0.01);
            Fx.p(c.w(), ParticleTypes.FLAME, pos.add(0, h * 0.4, 0), 6, 1.2, h * 0.2, 1.2, 0.03);
            if (age > 40) Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, pos.add(0, 26, 0), 8, 6, 1.5, 6, 0.02);
        });
    }
}
