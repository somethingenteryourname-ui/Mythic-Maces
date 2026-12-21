package dev.mythicmaces.item;

import dev.mythicmaces.Config;
import dev.mythicmaces.ability.Forge;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.util.Fx;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A special or overpowered mace. It is a real mace (smash attacks, Density, Breach, Wind Burst all work),
 * plus its own abilities: a smash ability when a falling smash attack lands, a right-click ability
 * and (overpowered maces) a Sneak + right-click ultimate.
 */
public class SpecialMaceItem extends MaceItem {

    public final MaceType type;

    public SpecialMaceItem(Settings settings, MaceType type) {
        super(settings);
        this.type = type;
    }

    @Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        // read the fall before vanilla handles the smash (it resets the fall right after)
        boolean smash = MaceItem.shouldDealAdditionalDamage(attacker);
        double fall = attacker.fallDistance;
        super.postHit(stack, target, attacker);
        if (smash && attacker instanceof ServerPlayerEntity p) Powers.smashHit(p, stack, this, target, fall);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (!(user instanceof ServerPlayerEntity p)) return ActionResult.CONSUME;
        return Powers.use(p, user.getStackInHand(hand), this);
    }

    @Override
    public void onCraftByPlayer(ItemStack stack, PlayerEntity player) {
        super.onCraftByPlayer(stack, player);
        if (player instanceof ServerPlayerEntity sp) Forge.play(sp, stack, type);
    }

    /** The name shows in the mace's own color (the Prismatic Mace in every color). */
    @Override
    public Text getName(ItemStack stack) {
        Text base = super.getName(stack);
        if (type == MaceType.PRISMATIC) {
            String s = base.getString();
            MutableText out = Text.empty();
            for (int i = 0; i < s.length(); i++) {
                out.append(Text.literal(String.valueOf(s.charAt(i))).withColor(Fx.hue(i / (float) Math.max(1, s.length()))));
            }
            return out.formatted(Formatting.BOLD);
        }
        MutableText t = base.copy().withColor(type.textColor());
        return type.mythic() ? t.formatted(Formatting.BOLD) : t;
    }

    /** Overpowered maces crackle with their colors while you hold them. */
    @Override
    public void inventoryTick(ItemStack stack, ServerWorld world, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, world, entity, slot);
        if (slot != EquipmentSlot.MAINHAND || !type.mythic() || !Config.get().heldAura) return;
        if (!(entity instanceof ServerPlayerEntity p) || world.getTime() % 3 != 0) return;
        Vec3d hand = Fx.handPos(p);
        int col = type == MaceType.PRISMATIC ? Fx.hue((world.getTime() % 60) / 60f) : (world.getTime() % 6 == 0 ? type.accent : type.color);
        Fx.p(world, Fx.dust(col, 0.8f), hand, 2, 0.12, 0.01);
        if (world.getTime() % 9 == 0) Fx.p(world, Fx.glint(type), hand, 1, 0.1, 0.02);
    }
}
