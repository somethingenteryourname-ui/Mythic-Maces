package dev.mythicmaces.ability.special;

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
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;

/** Earthshaker Mace: Tectonic Shock (smash) and Stone Spikes (right-click). */
public final class Earthshaker implements MaceAbility {

    /** A block of the real ground jumps up and drops back down (nothing is broken). */
    private static void pop(Ctx c, BlockPos pos, double height, int ticks) {
        BlockState s = c.w().getBlockState(pos);
        if (s.isAir() || !s.getFluidState().isEmpty() || s.hasBlockEntity()) return;
        Vec3d base = Vec3d.ofCenter(pos);
        DisplayEntity.BlockDisplayEntity d = Vfx.block(c.w(), base, s, 1.002f, ticks + 3);
        if (d == null) return;
        Scheduler.repeat(null, ticks, age -> {
            double f = age / (double) (ticks - 1);
            double y = Math.sin(Math.PI * f) * height;
            Vfx.moveTo(d, base.add(0, y, 0));
        });
    }

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (5.0 + 2.5 * heft) * c.size();
        float dmg = (float) ((5 + 3 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 1.8f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.0f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_WARDEN_DIG, 1.2f, 0.8f);
        Fx.shake(c.w(), g, (float) (2.0 + heft), 36);
        Kit.dust(c, g, 60, r * 0.25);
        Fx.p(c.w(), ParticleTypes.EXPLOSION, g.add(0, 0.4, 0), 2, 0.4, 0);
        if (Kit.groundState(c, g) != null) {
            Carver carver = new Carver(c, 3.0f);
            carver.crater(g.add(0, -0.5, 0), 1.2 + 0.4 * heft, 1.0 + 0.4 * heft, 0.45);
        }
        // the ground ripples outward
        BlockPos center = BlockPos.ofFloored(g.add(0, -0.5, 0));
        int rings = (int) Math.ceil(r);
        int budget = 160;
        for (int s = 2; s <= rings && budget > 0; s++) {
            int points = Math.max(8, s * 4);
            final int step = s;
            for (int i = 0; i < points && budget > 0; i++, budget--) {
                double a = i * Math.PI * 2 / points;
                BlockPos bp = center.add((int) Math.round(Math.cos(a) * step), 0, (int) Math.round(Math.sin(a) * step));
                Vec3d gg = Targets.ground(c.w(), Vec3d.ofCenter(bp).add(0, 1, 0), 2, 3);
                BlockPos top = gg != null ? BlockPos.ofFloored(gg).down() : bp;
                Scheduler.later(null, step, () -> pop(c, top, 0.55 + 0.25 * heft, 10));
            }
            Scheduler.later(null, step, () -> {
                if (step % 2 == 0) Fx.sound(c.w(), g, SoundEvents.BLOCK_DEEPSLATE_BREAK, 1.4f, 0.5f + step * 0.04f);
            });
        }
        Kit.wave(c, g, r, dmg, 0.25, 1.0, c.color(), null, target, null);
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.SLAM);
        Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1.0f, 0.6f);
        Scheduler.later(c.p(), 10, () -> {
            Vec3d dir = c.flatLook();
            Vec3d side = new Vec3d(-dir.z, 0, dir.x);
            Vec3d start = c.feet().add(dir.multiply(1.6));
            Fx.sound(c.w(), start, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 1.5f, 0.7f);
            Fx.shake(c.w(), start, 1.6f, 24);
            Powers.kick(c.p(), 1.2f, 8, -5f);
            Set<Integer> hitIds = new HashSet<>();
            int count = (int) Math.round(14 * c.size());
            BlockState[] rocks = {Blocks.STONE.getDefaultState(), Blocks.DEEPSLATE.getDefaultState(),
                    Blocks.DRIPSTONE_BLOCK.getDefaultState(), Blocks.TUFF.getDefaultState()};
            Scheduler.repeat(null, count, k -> {
                double jig = (k % 2 == 0 ? 0.45 : -0.45) + Fx.rand(-0.15, 0.15);
                Vec3d at = start.add(dir.multiply(k * 1.05)).add(side.multiply(jig));
                Vec3d base = Kit.ground(c, at);
                float h = (float) (Fx.rand(2.0, 3.2) * (1 + 0.04 * c.buff()));
                Kit.spike(c, base.add(0, -0.3, 0), rocks[k % rocks.length], (float) Fx.rand(0.65, 0.95), h,
                        Kit.lean(dir, 0.35), 2, 26, 6);
                Kit.dust(c, base, 14, 0.6);
                if (k % 2 == 0) Fx.sound(c.w(), base, SoundEvents.BLOCK_POINTED_DRIPSTONE_LAND, 1.4f, 0.6f);
                for (LivingEntity e : Targets.around(c, base.add(0, 1, 0), 1.8)) {
                    if (!hitIds.add(e.getId())) continue;
                    Targets.hit(c, e, 8f * c.power());
                    Targets.setVel(e, new Vec3d(dir.x * 0.3, 1.0, dir.z * 0.3));
                    Fx.p(c.w(), ParticleTypes.CRIT, e.getBoundingBox().getCenter(), 14, 0.3, 0.3);
                }
            });
        });
    }
}
