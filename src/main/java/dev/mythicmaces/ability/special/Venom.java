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
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Venom Mace: Toxic Burst (smash) and Venom Spit (right-click). Its poison clouds never touch you. */
public final class Venom implements MaceAbility {

    private static void poison(Ctx c, LivingEntity e, int ticks) {
        Kit.effect(c, e, StatusEffects.POISON, ticks, 1);
        Kit.effect(c, e, StatusEffects.WEAKNESS, ticks, 0);
        if (Targets.undead(e)) Targets.hitMagic(c, e, 3f * c.power()); // undead shrug off poison, so they take acid burns instead
    }

    /** A lingering toxic cloud. */
    private static void cloud(Ctx c, Vec3d at, double r, int ticks) {
        Kit.zone(c, at, r, 2.4, ticks, 10, e -> {
            poison(c, e, 60);
            Targets.hitMagic(c, e, 1f * c.power());
        }, age -> {
            if (age % 2 != 0) return;
            for (int i = 0; i < 4; i++) {
                double a = Fx.rand(0, Math.PI * 2), d = Math.sqrt(Fx.rand(0, 1)) * r;
                Vec3d p = at.add(Math.cos(a) * d, Fx.rand(0.2, 1.6), Math.sin(a) * d);
                Fx.p(c.w(), Fx.fade(i % 2 == 0 ? 0x3DBF2E : 0x1E6B17, 0xD3FF4A, 2.4f), p, 1, 0.3, 0.0);
            }
            if (age % 6 == 0) Fx.p(c.w(), ParticleTypes.WITCH, at.add(0, 1.0, 0), 3, r * 0.5, 0.5, r * 0.5, 0);
            if (age % 4 == 0) Fx.p(c.w(), ParticleTypes.ITEM_SLIME, at.add(0, 0.6, 0), 2, r * 0.5, 0.3, r * 0.5, 0);
        });
    }

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (4.0 + 2.0 * heft) * c.size();
        float dmg = (float) ((4 + 2.5 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_SPLASH_POTION_BREAK, 1.6f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_SLIME_SQUISH, 1.6f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.BLOCK_HONEY_BLOCK_SLIDE, 1.2f, 0.5f);
        Fx.shake(c.w(), g, (float) (0.9 + heft * 0.7), 20);
        Kit.flare(c, g.add(0, 0.7, 0), 0xB6FF4A, (float) (2.8 + heft), 2, 2, 6);
        Fx.burst(c.w(), ParticleTypes.ITEM_SLIME, g.add(0, 0.8, 0), 60, 0.6);
        Fx.burst(c.w(), Fx.dust(0x3DBF2E, 1.8f), g.add(0, 0.8, 0), 40, 0.5);
        if (target != null) poison(c, target, 160);
        Kit.wave(c, g, r, dmg, 0.3, 0.25, c.color(), ParticleTypes.ITEM_SLIME, target, e -> poison(c, e, (int) (120 + 40 * heft)));
        // venom splatters around in arcs
        for (int i = 0; i < 10; i++) {
            Vec3d dir = new Vec3d(Fx.rand(-1, 1), Fx.rand(0.8, 1.4), Fx.rand(-1, 1)).normalize().multiply(Fx.rand(0.5, 0.8));
            Bolt.of(c, g.add(0, 0.6, 0), dir).life(30).gravity(0.06)
                    .trail(pos -> Fx.p(c.w(), Fx.dust(0x5FE03A, 1.3f), pos, 1, 0.02, 0))
                    .onEnd(pos -> Fx.p(c.w(), ParticleTypes.ITEM_SLIME, pos, 4, 0.15, 0.05))
                    .launch();
        }
        cloud(c, g, r * 0.85, (int) (100 + 30 * heft));
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        Scheduler.later(c.p(), 3, () -> {
            Vec3d from = c.eye().add(c.look().multiply(0.8)).add(0, -0.3, 0);
            Fx.sound(c.w(), from, SoundEvents.ENTITY_LLAMA_SPIT, 1.3f, 0.6f);
            Fx.sound(c.w(), from, SoundEvents.ENTITY_SLIME_SQUISH, 1.0f, 1.4f);
            Bolt.of(c, from, c.look().multiply(1.15).add(0, 0.12, 0))
                    .life(50)
                    .sprite(Vfx.Sprite.ORB, 0x5FE03A, 0.75f)
                    .gravity(0.03)
                    .radius(0.6)
                    .trail(pos -> {
                        Fx.p(c.w(), Fx.dust(0x3DBF2E, 1.5f), pos, 2, 0.12, 0);
                        Fx.p(c.w(), ParticleTypes.ITEM_SLIME, pos, 1, 0.1, 0);
                    })
                    .onEntity((b, e) -> poison(c, e, 160))
                    .onEnd(pos -> {
                        Kit.flare(c, pos, 0xB6FF4A, 2.4f, 1, 1, 5);
                        Fx.burst(c.w(), ParticleTypes.ITEM_SLIME, pos, 40, 0.45);
                        Fx.sound(c.w(), pos, SoundEvents.ENTITY_SPLASH_POTION_BREAK, 1.2f, 0.8f);
                        Kit.blast(c, pos, 3.0, 6f * c.power(), 0.3, 0.2, null, e -> poison(c, e, 140));
                        Vec3d g = Targets.ground(c.w(), pos.add(0, 0.5, 0), 1, 6);
                        cloud(c, g != null ? g : pos, 3.4, 110);
                    })
                    .launch();
        });
    }
}
