package dev.mythicmaces.ability.special;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Bolt;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.fluid.Fluids;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Frostbite Mace: Frost Nova (smash) and Glacial Shards (right-click). */
public final class Frostbite implements MaceAbility {

    private static final BlockState PACKED = Blocks.PACKED_ICE.getDefaultState();
    private static final BlockState BLUE = Blocks.BLUE_ICE.getDefaultState();

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (4.0 + 2.5 * heft) * c.size();
        float dmg = (float) ((4 + 3 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.BLOCK_GLASS_BREAK, 1.6f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 1.4f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_POWDER_SNOW_BREAK, 1.6f, 0.7f);
        Fx.shake(c.w(), g, (float) (1.2 + heft), 24);
        Kit.flare(c, g.add(0, 0.8, 0), 0xD8FBFF, (float) (3 + heft * 1.5), 2, 2, 7);
        Fx.p(c.w(), ParticleTypes.SNOWFLAKE, g.add(0, 0.6, 0), 80, r * 0.3, 0.4, r * 0.3, 0.05);
        Fx.burst(c.w(), ParticleTypes.ITEM_SNOWBALL, g.add(0, 0.5, 0), 40, 0.7);
        if (target != null) Kit.freeze(c, target, 120);
        Kit.wave(c, g, r, dmg, 0.5, 0.35, c.color(), ParticleTypes.SNOWFLAKE, target, e -> Kit.freeze(c, e, (int) (80 + 30 * heft)));

        // ice spikes shoot out of the ground, then shatter
        int n = (int) (9 + 5 * heft);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + Fx.rand(-0.2, 0.2);
            double d = r * Fx.rand(0.3, 0.9);
            Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
            Vec3d base = Kit.ground(c, g.add(out.multiply(d)));
            int delay = (int) d;
            float h = (float) (Fx.rand(1.3, 2.6) * (0.8 + 0.25 * heft));
            float wid = (float) Fx.rand(0.45, 0.85);
            BlockState ice = i % 3 == 0 ? BLUE : PACKED;
            Scheduler.later(null, delay, () -> {
                Kit.spike(c, base.add(0, -0.2, 0), ice, wid, h, Kit.lean(out, 0.55), 3, 24, 4);
                Fx.p(c.w(), ParticleTypes.ITEM_SNOWBALL, base.add(0, 0.4, 0), 6, 0.3, 0.1);
            });
            Scheduler.later(null, delay + 28, () -> {
                Fx.p(c.w(), Fx.block(ice), base.add(0, h * 0.5, 0), 18, 0.3, h * 0.3, 0.3, 0.1);
                if (Fx.random().nextInt(3) == 0) Fx.sound(c.w(), base, SoundEvents.BLOCK_GLASS_BREAK, 0.8f, 1.2f);
            });
        }
        freezeWater(c, g, r);
        // a chilling mist lingers
        Kit.zone(c, g, r * 0.8, 2.0, 60, 10, e -> Kit.effect(c, e, StatusEffects.SLOWNESS, 40, 2), age -> {
            if (age % 2 == 0) Fx.p(c.w(), ParticleTypes.SNOWFLAKE, g.add(0, 0.8, 0), 6, r * 0.45, 0.5, r * 0.45, 0.01);
            if (age % 4 == 0) Fx.p(c.w(), Fx.dust(0xE8FAFF, 1.6f), g.add(0, 0.3, 0), 6, r * 0.45, 0.15, r * 0.45, 0.0);
        });
    }

    /** Water nearby freezes over (frosted ice melts back by itself). */
    private static void freezeWater(Ctx c, Vec3d g, double r) {
        BlockPos center = BlockPos.ofFloored(g);
        int ri = (int) Math.ceil(r);
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos bp = center.add(dx, dy, dz);
                    BlockState s = c.w().getBlockState(bp);
                    if (s.isOf(Blocks.WATER) && s.getFluidState().isOf(Fluids.WATER) && s.getFluidState().isStill()
                            && c.w().getBlockState(bp.up()).isAir()) {
                        c.w().setBlockState(bp, Blocks.FROSTED_ICE.getDefaultState());
                        break;
                    }
                }
            }
        }
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 1.0f, 1.4f);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 1.6f);
        Scheduler.later(c.p(), 4, () -> {
            Vec3d from = c.eye().add(c.look().multiply(0.9)).add(0, -0.25, 0);
            Fx.sound(c.w(), from, SoundEvents.BLOCK_GLASS_BREAK, 1.0f, 1.6f);
            Fx.p(c.w(), ParticleTypes.SNOWFLAKE, from, 20, 0.3, 0.1);
            for (int i = -2; i <= 2; i++) {
                Vec3d dir = Kit.yawed(c.look(), i * 0.13).normalize();
                Bolt.of(c, from, dir.multiply(1.15))
                        .life(30)
                        .block(i % 2 == 0 ? BLUE : PACKED, 0.42f)
                        .spin(0.45f)
                        .radius(0.45)
                        .trail(pos -> {
                            Fx.p(c.w(), ParticleTypes.SNOWFLAKE, pos, 2, 0.08, 0.01);
                            Fx.p(c.w(), Fx.dust(0xBFEFFF, 0.9f), pos, 1, 0.05, 0);
                        })
                        .onEntity((b, e) -> {
                            Targets.hit(c, e, 7f * c.power());
                            Kit.freeze(c, e, 90);
                        })
                        .onEnd(pos -> {
                            Fx.p(c.w(), Fx.block(PACKED), pos, 14, 0.25, 0.15);
                            Fx.p(c.w(), ParticleTypes.SNOWFLAKE, pos, 10, 0.3, 0.05);
                            Fx.sound(c.w(), pos, SoundEvents.BLOCK_GLASS_BREAK, 0.7f, 1.3f);
                        })
                        .launch();
            }
        });
    }
}
