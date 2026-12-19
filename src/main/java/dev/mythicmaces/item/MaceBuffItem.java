package dev.mythicmaces.item;

import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The Mace Buff: hold it in one hand and any mace (normal or special) in the other, then right-click.
 * The mace gains one level of the Mace Buff enchantment (up to V).
 */
public class MaceBuffItem extends Item {

    public static final int MAX = 5;

    public MaceBuffItem(Settings settings) {
        super(settings);
    }

    public static boolean isMace(ItemStack s) {
        return s.isOf(Items.MACE) || s.getItem() instanceof SpecialMaceItem;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack buff = user.getStackInHand(hand);
        ItemStack mace = user.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
        if (!(world instanceof ServerWorld sw)) return isMace(mace) ? ActionResult.SUCCESS : ActionResult.PASS;
        if (!isMace(mace)) {
            user.sendMessage(Text.literal("Hold a mace in your other hand to buff it.").formatted(Formatting.GRAY), true);
            return ActionResult.FAIL;
        }
        RegistryEntry<Enchantment> entry = ModEnchants.entry(sw, ModEnchants.MACE_BUFF);
        if (entry == null) return ActionResult.FAIL;
        int level = EnchantmentHelper.getLevel(entry, mace);
        if (level >= MAX) {
            user.sendMessage(Text.literal("This mace is already fully buffed (Mace Buff V).").formatted(Formatting.YELLOW), true);
            return ActionResult.FAIL;
        }
        mace.addEnchantment(entry, level + 1);
        buff.decrementUnlessCreative(1, user);
        if (user instanceof ServerPlayerEntity p) surge(p, sw, mace, level + 1);
        return ActionResult.SUCCESS_SERVER;
    }

    /** The power surge: rings climb up your body, the mace flares and lightning sparks fly. Bigger at higher levels. */
    private static void surge(ServerPlayerEntity p, ServerWorld w, ItemStack mace, int level) {
        int color = mace.getItem() instanceof SpecialMaceItem s ? s.type.color : 0x9FE8FF;
        int accent = mace.getItem() instanceof SpecialMaceItem s ? s.type.accent : 0xFFFFFF;
        Powers.anim(w, p, Anim.RAISE);
        Fx.sound(w, p.getEyePos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.0f, 0.8f + level * 0.12f);
        Fx.sound(w, p.getEyePos(), SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 0.7f);
        Fx.sound(w, p.getEyePos(), SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 0.7f, 1.3f);
        int ticks = 14 + level * 4;
        Scheduler.repeat(p, ticks, age -> {
            Vec3d base = p.getEntityPos();
            float f = age / (float) ticks;
            for (int i = 0; i < 3; i++) {
                double a = age * 0.55 + i * Math.PI * 2 / 3;
                Vec3d at = base.add(Math.cos(a) * 0.9, f * 2.3, Math.sin(a) * 0.9);
                Fx.p(w, Fx.dust(i == 0 ? accent : color, 1.2f), at, 1, 0.02, 0);
            }
            if (age % 3 == 0) Fx.p(w, ParticleTypes.ENCHANT, base.add(0, 1.2, 0), 10, 0.5, 0.6);
            if (age % 4 == 0) Fx.p(w, ParticleTypes.ELECTRIC_SPARK, Fx.handPos(p), 4, 0.2, 0.1);
        });
        Scheduler.later(p, ticks, () -> {
            Vec3d hand = Fx.handPos(p);
            Fx.sound(w, hand, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f, 1.2f + level * 0.08f);
            Fx.sound(w, hand, SoundEvents.ITEM_TRIDENT_THUNDER, 0.25f + level * 0.12f, 1.6f);
            Fx.p(w, ParticleTypes.END_ROD, hand, 10 + level * 6, 0.1, 0.15);
            Fx.p(w, ParticleTypes.FIREWORK, hand, 6 + level * 3, 0.1, 0.12);
            DisplayEntity.ItemDisplayEntity flare = Vfx.glow(w, hand, Vfx.Sprite.FLARE, color, 0.2f, 14);
            Vfx.pulse(p, flare, 1.4f + level * 0.35f, 3, 2, 6);
            DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(w, p.getEntityPos().add(0, 0.1, 0), Vfx.Sprite.RING, color,
                    DisplayEntity.BillboardMode.FIXED, 0.3f, 16);
            Vfx.next(p, () -> Vfx.scaleTo(ring, 3.5f + level, 12));
            Fx.shake(w, hand, 0.4f + level * 0.2f, 10);
            p.sendMessage(Text.literal("Mace Buff ").withColor(0xFFD24A)
                    .append(Text.literal(roman(level)).withColor(color))
                    .append(Text.literal(level >= MAX ? "  (fully buffed!)" : "").formatted(Formatting.GOLD)), true);
        });
    }

    public static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }
}
