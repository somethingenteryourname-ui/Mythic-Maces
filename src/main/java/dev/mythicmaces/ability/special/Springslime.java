package dev.mythicmaces.ability.special;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Bolt;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Springslime Mace: Super Bounce (smash: you bounce way back up, so you can chain smashes) and Slime Cannon (right-click). */
public final class Springslime implements MaceAbility {

    private static final BlockState SLIME = Blocks.SLIME_BLOCK.getDefaultState();

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (4.0 + 2.0 * heft) * c.size();
        float dmg = (float) ((3 + 2.5 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.BLOCK_SLIME_BLOCK_FALL, 2.0f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_SLIME_JUMP, 1.6f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_SLIME_SQUISH, 1.6f, 0.7f);
        Fx.shake(c.w(), g, (float) (0.8 + heft * 0.6), 18);
        // you bounce back up (about 70% of how far you fell): smash, bounce, smash, bounce...
        Vec3d v = c.p().getVelocity();
        Targets.setVel(c.p(), new Vec3d(v.x * 0.6, 0.7 + heft * 0.55, v.z * 0.6));
        c.p().fallDistance = 0;
        Powers.kick(c.p(), 0.5f, 6, 4f);
        // everything around bounces too
        Kit.blast(c, g, r, dmg, 0.5, 1.1, target, null);
        Kit.ring(c, g, c.color(), r, 6);
        Fx.burst(c.w(), ParticleTypes.ITEM_SLIME, g.add(0, 0.5, 0), 60, 0.7);
        // a big slime block squashes flat under the impact and springs back
        DisplayEntity.BlockDisplayEntity d = Vfx.block(c.w(), g, SLIME, 0.01f, 16);
        if (d != null) {
            Kit.pillarShape(d, 1.6f, 0.3f, new Quaternionf(), 0);
            Vfx.next(null, () -> Kit.pillarShape(d, 2.4f, 0.12f, new Quaternionf(), 3));
            Scheduler.later(null, 5, () -> Kit.pillarShape(d, 1.2f, 1.4f, new Quaternionf(), 4));
            Scheduler.later(null, 10, () -> Kit.pillarShape(d, 0.2f, 0.05f, new Quaternionf(), 5));
        }
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        Scheduler.later(c.p(), 3, () -> {
            Vec3d from = c.eye().add(c.look().multiply(0.9)).add(0, -0.3, 0);
            Fx.sound(c.w(), from, SoundEvents.ENTITY_SLIME_JUMP, 1.4f, 0.8f);
            Fx.sound(c.w(), from, SoundEvents.ENTITY_SNOWBALL_THROW, 1.0f, 0.6f);
            Bolt.of(c, from, c.look().multiply(1.25).add(0, 0.1, 0))
                    .life(80)
                    .block(SLIME, 0.6f)
                    .spin(0.3f)
                    .gravity(0.045)
                    .bounces(5)
                    .radius(0.6)
                    .pierce()
                    .trail(pos -> Fx.p(c.w(), ParticleTypes.ITEM_SLIME, pos, 2, 0.15, 0))
                    .onBounce(pos -> {
                        Fx.sound(c.w(), pos, SoundEvents.BLOCK_SLIME_BLOCK_FALL, 1.2f, 1.0f);
                        Fx.p(c.w(), ParticleTypes.ITEM_SLIME, pos, 14, 0.3, 0.1);
                        Kit.blast(c, pos, 2.2, 2f * c.power(), 0.6, 0.6, null, null);
                    })
                    .onEntity((b, e) -> {
                        Targets.hit(c, e, 6f * c.power());
                        Vec3d push = b.vel().normalize().multiply(2.2);
                        Targets.push(e, new Vec3d(push.x, 0.8, push.z));
                        Fx.sound(c.w(), e.getEntityPos(), SoundEvents.ENTITY_SLIME_ATTACK, 1.2f, 0.7f);
                    })
                    .onEnd(pos -> {
                        Fx.burst(c.w(), ParticleTypes.ITEM_SLIME, pos, 30, 0.5);
                        Fx.sound(c.w(), pos, SoundEvents.ENTITY_SLIME_SQUISH, 1.2f, 0.8f);
                    })
                    .launch();
        });
    }
}
