package dev.mythicmaces.ability.special;

import dev.mythicmaces.Config;
import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Bolt;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Inferno Mace: Eruption (smash) and Fireball Barrage (right-click). */
public final class Inferno implements MaceAbility {

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (4.0 + 2.5 * heft) * c.size();
        float dmg = (float) ((5 + 3 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.4f, 0.8f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_BLAZE_SHOOT, 1.5f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_FIRECHARGE_USE, 1.5f, 0.7f);
        Fx.shake(c.w(), g, (float) (1.4 + heft), 26);
        Kit.flare(c, g.add(0, 1.0, 0), 0xFFB347, (float) (3.5 + heft * 1.5), 2, 3, 8);
        Fx.p(c.w(), ParticleTypes.EXPLOSION, g.add(0, 0.5, 0), 2, 0.4, 0);
        if (target != null) target.setOnFireFor(8);
        Kit.wave(c, g, r, dmg, 0.7, 0.45, c.color(), ParticleTypes.FLAME, target, e -> e.setOnFireFor((float) (5 + 2 * heft)));

        // the geyser: a column of fire blasting up
        double height = 5 + 2 * heft;
        Scheduler.repeat(null, 22, age -> {
            double top = Math.min(height, age * 0.7 + 1);
            for (double y = 0; y < top; y += 0.5) {
                double wob = 0.25 + y * 0.06;
                Fx.p(c.w(), ParticleTypes.FLAME, g.add(0, y, 0), 2, wob, 0.03);
            }
            Fx.vel(c.w(), ParticleTypes.LAVA, g.add(0, 0.5, 0), new Vec3d(Fx.rand(-0.3, 0.3), 1, Fx.rand(-0.3, 0.3)), 0.6);
            Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, g.add(0, top, 0), 2, 0.5, 0.03);
            Fx.p(c.w(), Fx.dust(age % 2 == 0 ? 0xFF5A1A : 0xFFC93A, 2.0f), g.add(0, top * 0.6, 0), 4, 0.4, top * 0.3, 0.4, 0.02);
            if (age % 5 == 0) Fx.sound(c.w(), g, SoundEvents.BLOCK_FIRE_AMBIENT, 1.5f, 0.8f);
        });
        // the ground keeps burning
        Kit.zone(c, g, r * 0.85, 1.6, 60, 10, e -> {
            e.setOnFireFor(3);
            Targets.hit(c, e, 1.5f * c.power());
        }, age -> {
            for (int i = 0; i < 5; i++) {
                double a = Fx.rand(0, Math.PI * 2), d = Math.sqrt(Fx.rand(0, 1)) * r * 0.85;
                Vec3d at = g.add(Math.cos(a) * d, 0.1, Math.sin(a) * d);
                Fx.p(c.w(), ParticleTypes.FLAME, at, 1, 0.1, 0.02);
                if (i == 0 && age % 3 == 0) Fx.p(c.w(), ParticleTypes.SMOKE, at.add(0, 0.4, 0), 1, 0.1, 0.02);
            }
        });
        if (Config.get().destruction) ignite(c, g, r * 0.7, 5);
    }

    /** Sets a few small real fires on the ground. */
    private static void ignite(Ctx c, Vec3d g, double r, int count) {
        for (int i = 0; i < count; i++) {
            double a = Fx.rand(0, Math.PI * 2), d = Fx.rand(1.0, r);
            BlockPos bp = BlockPos.ofFloored(g.add(Math.cos(a) * d, 0.2, Math.sin(a) * d));
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos p = bp.add(0, dy, 0);
                if (c.w().getBlockState(p).isAir() && c.w().getBlockState(p.down()).isSolidBlock(c.w(), p.down())) {
                    c.w().setBlockState(p, Blocks.FIRE.getDefaultState());
                    break;
                }
            }
        }
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        for (int k = 0; k < 3; k++) {
            final int shot = k;
            Scheduler.later(c.p(), 3 + k * 5, () -> {
                Vec3d from = c.eye().add(c.look().multiply(0.9)).add(0, -0.2, 0);
                Vec3d dir = Kit.yawed(c.look(), (shot - 1) * 0.06).add(0, 0.03, 0).normalize();
                Fx.sound(c.w(), from, SoundEvents.ENTITY_BLAZE_SHOOT, 1.0f, 0.9f + shot * 0.1f);
                Fx.p(c.w(), ParticleTypes.FLAME, from, 12, 0.15, 0.08);
                Bolt.of(c, from, dir.multiply(1.35))
                        .life(40)
                        .item(new ItemStack(Items.FIRE_CHARGE), 0.8f)
                        .spin(0.5f)
                        .gravity(0.006)
                        .radius(0.55)
                        .trail(pos -> {
                            Fx.p(c.w(), ParticleTypes.FLAME, pos, 3, 0.12, 0.02);
                            Fx.p(c.w(), ParticleTypes.SMOKE, pos, 1, 0.1, 0.01);
                            Fx.p(c.w(), Fx.dust(0xFF7A2A, 1.3f), pos, 1, 0.08, 0);
                        })
                        .onEnd(pos -> explode(c, pos))
                        .launch();
            });
        }
    }

    private static void explode(Ctx c, Vec3d pos) {
        Kit.flare(c, pos, 0xFF8A3A, 2.8f, 1, 1, 5);
        Fx.p(c.w(), ParticleTypes.EXPLOSION, pos, 1, 0, 0);
        Fx.burst(c.w(), ParticleTypes.FLAME, pos, 30, 0.35);
        Fx.p(c.w(), ParticleTypes.LAVA, pos, 4, 0.3, 0);
        Fx.sound(c.w(), pos, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.9f, 1.25f);
        Fx.shake(c.w(), pos, 0.8f, 14);
        Kit.blast(c, pos, 3.2, 8f * c.power(), 0.7, 0.35, null, e -> e.setOnFireFor(5));
        if (Config.get().destruction) ignite(c, pos, 2.0, 2);
    }
}
