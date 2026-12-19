package dev.mythicmaces.item;

import dev.mythicmaces.MythicMaces;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.World;

/**
 * Mace Buff (I-V), data driven in data/mythicmaces/enchantment/mace_buff.json: more smash damage per block fallen
 * and more hit damage. The mod also reads its level: stronger, bigger abilities that recharge faster.
 * It only comes from the craftable Mace Buff item (not the enchanting table).
 */
public final class ModEnchants {

    public static final RegistryKey<Enchantment> MACE_BUFF = RegistryKey.of(RegistryKeys.ENCHANTMENT, MythicMaces.id("mace_buff"));

    private ModEnchants() {
    }

    public static RegistryEntry<Enchantment> entry(World w, RegistryKey<Enchantment> key) {
        try {
            return w.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(key);
        } catch (Throwable t) {
            return null;
        }
    }

    public static int level(World w, ItemStack stack, RegistryKey<Enchantment> key) {
        if (stack.isEmpty()) return 0;
        RegistryEntry<Enchantment> e = entry(w, key);
        return e == null ? 0 : EnchantmentHelper.getLevel(e, stack);
    }
}
