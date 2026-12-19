package dev.mythicmaces.item;

import net.minecraft.util.Rarity;

/** Special maces are crafted from a normal mace; overpowered (mythic) maces fuse two special maces with very expensive materials. */
public enum MaceTier {
    SPECIAL("Special Mace", Rarity.EPIC, 6.0, -3.3, 1300, 4.0f),
    MYTHIC("Overpowered Mace", Rarity.EPIC, 9.0, -3.2, 4000, 9.0f);

    public final String label;
    public final Rarity rarity;
    /** Attack damage bonus (vanilla mace: +5). */
    public final double attackDamage;
    /** Attack speed modifier (vanilla mace: -3.4). */
    public final double attackSpeed;
    public final int durability;
    /** Hardest block the destructive abilities can break (stone 1.5, deepslate 3, iron block 5, obsidian 50). */
    public final float breakHardness;

    MaceTier(String label, Rarity rarity, double attackDamage, double attackSpeed, int durability, float breakHardness) {
        this.label = label;
        this.rarity = rarity;
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeed;
        this.durability = durability;
        this.breakHardness = breakHardness;
    }
}
