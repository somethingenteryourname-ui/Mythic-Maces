package dev.mythicmaces.ability;

import dev.mythicmaces.Config;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.item.MaceType;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The forging animation when you craft a special mace: the new mace rises out of the crafting table, spins while
 * energy pours into it, bursts with light, then flies into your hand and you raise it.
 * Overpowered maces get the full show: lightning, rainbow rings, a huge flare and a title on your screen.
 */
public final class Forge {

    private static final Map<UUID, Long> LAST = new HashMap<>();

    private Forge() {
    }

    public static void play(ServerPlayerEntity p, ItemStack crafted, MaceType type) {
        if (!Config.get().craftingAnimation) return;
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        long now = Powers.now();
        Long last = LAST.get(p.getUuid());
        if (last != null && now - last < 60) return; // shift-crafting several at once: one show is enough
        LAST.put(p.getUuid(), now);

        Ctx c = Ctx.of(p, crafted, type);
        boolean mythic = type.mythic();
        Vec3d base = tablePos(c);
        int color = type.color;
        int rise = mythic ? 60 : 34;

        Vec3d start = base.add(0, 0.05, 0);
        ItemStack show = crafted.copy();
        show.setCount(1);
        DisplayEntity.ItemDisplayEntity holder = Vfx.sprite(w, start, Vfx.Sprite.FLARE, color, DisplayEntity.BillboardMode.CENTER, 0.01f, rise + 30);
        Vfx.pulse(p, holder, mythic ? 2.6f : 1.4f, rise, 0, 0);
        DisplayEntity.ItemDisplayEntity mace3d = Vfx.item(w, start, show, 0.2f, rise + 30);
        if (mace3d == null) return;
        final float maceScale = mythic ? 1.25f : 0.95f;
        DisplayEntity.ItemDisplayEntity rune = mythic ? Kit.rune(c, base.add(0, -0.55, 0), color, 3.2f, rise + 12) : null;

        Fx.sound(w, start, SoundEvents.BLOCK_SMITHING_TABLE_USE, 1.0f, 0.8f);
        Fx.sound(w, start, SoundEvents.BLOCK_ANVIL_USE, 0.8f, 0.7f);
        Fx.sound(w, start, SoundEvents.BLOCK_HEAVY_CORE_PLACE, 1.0f, 0.6f);
        p.sendMessage(Text.literal("Forging the " + type.displayName + "...").withColor(color), true);
        Powers.anim(w, p, Anim.RAISE);

        Scheduler.repeat(null, rise, age -> {
            float f = age / (float) rise;
            Vec3d at = start.add(0, f * (mythic ? 1.2 : 0.75), 0);
            Vfx.moveTo(mace3d, at);
            if (age % 2 == 0) {
                float spin = (float) (age * (0.25 + f * 0.7));
                Vfx.set(mace3d, new Vector3f(), new Quaternionf().rotationY(spin).rotateZ((float) Math.toRadians(-45)),
                        new Vector3f(0.2f + maceScale * Math.min(1f, f * 1.6f)), 2);
            }
            // energy pours into the mace from all around
            int n = 3 + (int) (f * (mythic ? 10 : 6));
            for (int i = 0; i < n; i++) {
                double a = Fx.rand(0, Math.PI * 2);
                double r = (mythic ? 2.6 : 1.6) - f * 0.8;
                Vec3d from = at.add(Math.cos(a) * r, Fx.rand(-0.8, 0.8), Math.sin(a) * r);
                int col = type == MaceType.PRISMATIC ? Fx.RAINBOW[i % 7] : (i % 2 == 0 ? color : type.accent);
                Fx.vel(w, Fx.dust(col, 0.9f + f), from, at.subtract(from), 0.18);
            }
            Fx.p(w, ParticleTypes.ENCHANT, at, 6, 0.6, 0.5);
            if (age % 3 == 0) Fx.p(w, Fx.glint(type), at, 3, 0.3, 0.05);
            if (age % 3 == 0) Fx.p(w, ParticleTypes.ELECTRIC_SPARK, at, 4, 0.3, 0.15);
            if (age % 6 == 0) Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.6f + f * 1.2f);
            if (age % 10 == 0) Fx.sound(w, at, SoundEvents.BLOCK_ANVIL_LAND, 0.35f, 1.2f + f * 0.6f);
            if (mythic && age % 12 == 6) {
                double a = Fx.rand(0, Math.PI * 2);
                Kit.lightning(w, base.add(Math.cos(a) * 6, -0.5, Math.sin(a) * 6));
            }
            // a ring of light climbs up around it
            if (age % 4 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI * 2 / 20 + age * 0.1;
                    int col = type == MaceType.PRISMATIC ? Fx.RAINBOW[i % 7] : color;
                    Fx.p(w, Fx.dust(col, 0.7f), start.add(Math.cos(a) * 0.9, f * 1.0, Math.sin(a) * 0.9), 1, 0.01, 0);
                }
            }
        });

        Scheduler.later(null, rise, () -> {
            Vec3d at = start.add(0, mythic ? 1.2 : 0.75, 0);
            Fx.sound(w, at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f, 1.4f);
            Fx.sound(w, at, SoundEvents.ITEM_TRIDENT_THUNDER, mythic ? 1.2f : 0.5f, 1.4f);
            Fx.sound(w, at, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 0.8f);
            if (mythic) Fx.sound(w, at, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            Fx.shake(w, at, mythic ? 2.2f : 0.8f, 16);
            Fx.p(w, ParticleTypes.EXPLOSION, at, 1, 0, 0);
            Fx.p(w, ParticleTypes.END_ROD, at, mythic ? 50 : 24, 0.1, 0.2);
            Fx.p(w, ParticleTypes.FIREWORK, at, mythic ? 30 : 12, 0.1, 0.18);
            Fx.p(w, Fx.dust(color, 2.0f), at, 50, 0.8, 0.1);
            Vfx.scaleTo(holder, mythic ? 6.0f : 3.0f, 2);
            Scheduler.later(null, 3, () -> Vfx.scaleTo(holder, 0.01f, 8));
            Scheduler.later(null, 12, () -> Vfx.kill(holder));
            if (mythic) {
                for (int i = 0; i < 7; i++) {
                    int col = type == MaceType.PRISMATIC ? Fx.RAINBOW[i] : (i % 2 == 0 ? color : type.accent);
                    int delay = i * 2;
                    Scheduler.later(null, delay, () -> Kit.ring(c, base.add(0, -0.45, 0), col, 4 + delay * 0.6, 10));
                }
                Kit.lightning(w, base.add(0, -0.5, 0));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    Fx.line(w, Fx.dust(type.accent, 1.2f), at, at.add(Math.cos(a) * 3.5, 3, Math.sin(a) * 3.5), 0.3, 1, 0.05);
                }
                if (rune != null) Vfx.kill(rune);
                Text title = crafted.getName().copy();
                p.networkHandler.sendPacket(new TitleFadeS2CPacket(6, 50, 16));
                p.networkHandler.sendPacket(new TitleS2CPacket(title));
                p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("Overpowered mace forged").formatted(Formatting.GOLD)));
            } else {
                Kit.ring(c, base.add(0, -0.45, 0), color, 2.5, 10);
            }
            p.sendMessage(Text.literal("Forged: ").formatted(Formatting.GOLD)
                    .append(crafted.getName().copy())
                    .append(Text.literal("!").formatted(Formatting.GOLD)), true);

            // the mace flies to your hand
            Scheduler.repeat(null, 10, age -> {
                float f = (age + 1) / 10f;
                Vec3d hand = p.getEntityPos().add(0, 1.2, 0);
                Vfx.moveTo(mace3d, at.lerp(hand, f));
                Fx.p(w, Fx.dust(color, 1.0f), at.lerp(hand, f), 3, 0.1, 0.01);
                if (age == 0) Vfx.set(mace3d, new Vector3f(), new Quaternionf().rotationZ((float) Math.toRadians(-45)), new Vector3f(0.3f), 9);
                if (age == 9) {
                    Vfx.kill(mace3d);
                    Fx.p(w, ParticleTypes.END_ROD, hand, 12, 0.3, 0.1);
                    Fx.sound(w, hand, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE, 1.0f, 1.0f);
                }
            });
        });
    }

    /** Above the crafting table you are looking at, or in front of you. */
    private static Vec3d tablePos(Ctx c) {
        BlockHitResult hit = Targets.lookBlock(c, 6);
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            BlockState s = c.w().getBlockState(pos);
            if (s.isOf(Blocks.CRAFTING_TABLE) || s.isOf(Blocks.CRAFTER) || s.isOf(Blocks.SMITHING_TABLE)) {
                return Vec3d.ofCenter(pos).add(0, 0.6, 0);
            }
        }
        return c.p().getEntityPos().add(c.flatLook().multiply(1.6)).add(0, 0.6, 0);
    }
}
