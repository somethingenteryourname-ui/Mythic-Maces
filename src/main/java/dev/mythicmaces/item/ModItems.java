package dev.mythicmaces.item;

import dev.mythicmaces.MythicMaces;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.WeaponComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.MaceItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class ModItems {

    public static final List<Item> ALL = new ArrayList<>();
    public static final List<SpecialMaceItem> MACES = new ArrayList<>();
    public static final Map<MaceType, SpecialMaceItem> BY_TYPE = new EnumMap<>(MaceType.class);
    public static Item MACE_BUFF;

    private ModItems() {
    }

    private static Text gray(String s) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(Formatting.GRAY));
    }

    private static Text colored(String s, int rgb) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(rgb));
    }

    private static <T extends Item> T register(String name, Function<Item.Settings, T> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, MythicMaces.id(name));
        T item = factory.apply(settings.registryKey(key));
        Registry.register(Registries.ITEM, key, item);
        ALL.add(item);
        return item;
    }

    private static AttributeModifiersComponent attributes(MaceTier tier) {
        return AttributeModifiersComponent.builder()
                .add(EntityAttributes.ATTACK_DAMAGE, new EntityAttributeModifier(Item.BASE_ATTACK_DAMAGE_MODIFIER_ID,
                        tier.attackDamage, EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND)
                .add(EntityAttributes.ATTACK_SPEED, new EntityAttributeModifier(Item.BASE_ATTACK_SPEED_MODIFIER_ID,
                        tier.attackSpeed, EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND)
                .build();
    }

    private static SpecialMaceItem mace(MaceType t) {
        List<Text> lore = new ArrayList<>();
        lore.add(colored(t.tier.label, t.color));
        lore.add(colored("[Smash] " + t.smashName, 0xFFFFFF));
        lore.add(gray("    " + t.smashInfo));
        lore.add(colored("[Right-click] " + t.useName, 0xFFFFFF));
        lore.add(gray("    " + t.useInfo));
        if (t.hasUltimate()) {
            lore.add(colored("[Sneak + Right-click] " + t.ultName, 0xFFD24A));
            lore.add(gray("    " + t.ultInfo));
        }
        lore.add(gray("Sneak while landing from a fall: Ground Slam"));
        Item.Settings settings = new Item.Settings()
                .rarity(t.tier.rarity)
                .maxDamage(t.tier.durability)
                .component(DataComponentTypes.TOOL, MaceItem.createToolComponent())
                .repairable(Items.BREEZE_ROD)
                .attributeModifiers(attributes(t.tier))
                .enchantable(t.mythic() ? 20 : 15)
                .component(DataComponentTypes.WEAPON, new WeaponComponent(1))
                .component(DataComponentTypes.LORE, new LoreComponent(lore));
        if (t.mythic()) settings = settings.fireproof();
        SpecialMaceItem item = register(t.id, s -> new SpecialMaceItem(s, t), settings);
        MACES.add(item);
        BY_TYPE.put(t, item);
        return item;
    }

    public static SpecialMaceItem get(MaceType t) {
        return BY_TYPE.get(t);
    }

    public static void init() {
        for (MaceType t : MaceType.values()) mace(t);

        MACE_BUFF = register("mace_buff", MaceBuffItem::new, new Item.Settings().maxCount(16).rarity(Rarity.RARE)
                .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(
                        colored("Power-up for any mace (normal or special)", 0xFFD24A),
                        gray("Hold it in one hand and a mace in the other,"),
                        gray("then right-click: +1 level of Mace Buff (max V)."),
                        gray("Harder smashes, stronger and bigger abilities,"),
                        gray("faster recharge.")))));

        Registry.register(Registries.ITEM_GROUP, MythicMaces.id("main"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(get(MaceType.PRISMATIC)))
                .displayName(Text.literal("Mythic Maces"))
                .entries((context, entries) -> {
                    entries.add(Items.MACE);
                    for (Item item : ALL) entries.add(item);
                })
                .build());
    }
}
