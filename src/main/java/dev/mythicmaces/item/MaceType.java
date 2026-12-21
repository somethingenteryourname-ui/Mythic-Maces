package dev.mythicmaces.item;

import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.mythic.Dragonheart;
import dev.mythicmaces.ability.mythic.Prismatic;
import dev.mythicmaces.ability.mythic.Singularity;
import dev.mythicmaces.ability.mythic.Starfall;
import dev.mythicmaces.ability.mythic.Thunderlord;
import dev.mythicmaces.ability.special.Bloodlust;
import dev.mythicmaces.ability.special.Crystal;
import dev.mythicmaces.ability.special.Earthshaker;
import dev.mythicmaces.ability.special.Echo;
import dev.mythicmaces.ability.special.Frostbite;
import dev.mythicmaces.ability.special.Gravity;
import dev.mythicmaces.ability.special.Inferno;
import dev.mythicmaces.ability.special.Solar;
import dev.mythicmaces.ability.special.Springslime;
import dev.mythicmaces.ability.special.Tempest;
import dev.mythicmaces.ability.special.Thunder;
import dev.mythicmaces.ability.special.Tidal;
import dev.mythicmaces.ability.special.Venom;
import dev.mythicmaces.ability.special.VoidMace;
import dev.mythicmaces.ability.special.Wither;

import java.util.function.Supplier;

/**
 * Every mace in the mod: its name, colors and abilities.
 * Smash = lands when you hit with a falling smash attack (or Ground Slam).
 * Use = right-click. Ultimate = Sneak + right-click (overpowered maces only).
 */
public enum MaceType {

    // ------------------------------------------------------------------ special maces
    FROSTBITE("frostbite_mace", "Frostbite Mace", MaceTier.SPECIAL, 0x7FD8FF, 0xEAFBFF, Frostbite::new,
            "Frost Nova", "Freezes everything around and ice spikes burst up",
            "Glacial Shards", "Fire a fan of ice shards that freeze", 80),
    INFERNO("inferno_mace", "Inferno Mace", MaceTier.SPECIAL, 0xFF5A1A, 0xFFC93A, Inferno::new,
            "Eruption", "A fire geyser and a ring of flames",
            "Fireball Barrage", "Hurl three exploding fireballs", 100),
    THUNDER("thunder_mace", "Thunder Mace", MaceTier.SPECIAL, 0xFFE83A, 0xB8E6FF, Thunder::new,
            "Thunderclap", "Lightning chains between nearby enemies",
            "Call Lightning", "Lightning strikes where you look", 120),
    TEMPEST("tempest_mace", "Tempest Mace", MaceTier.SPECIAL, 0xDDFBFF, 0x8CE6FF, Tempest::new,
            "Cyclone", "A tornado pulls enemies in, you bounce back up",
            "Updraft", "Blast yourself high into the air", 80),
    VOID("void_mace", "Void Mace", MaceTier.SPECIAL, 0x8B3DFF, 0x1A0033, VoidMace::new,
            "Singularity", "A small black hole pulls enemies in",
            "Blink Strike", "Teleport where you look (or above an enemy)", 100),
    VENOM("venom_mace", "Venom Mace", MaceTier.SPECIAL, 0x3DBF2E, 0xD3FF4A, Venom::new,
            "Toxic Burst", "Poison splash and a toxic cloud",
            "Venom Spit", "Spit venom that bursts into poison", 80),
    EARTHSHAKER("earthshaker_mace", "Earthshaker Mace", MaceTier.SPECIAL, 0xA0703C, 0x7CC44A, Earthshaker::new,
            "Tectonic Shock", "The ground ripples and throws enemies up",
            "Stone Spikes", "A line of stone spikes erupts forward", 100),
    GRAVITY("gravity_mace", "Gravity Mace", MaceTier.SPECIAL, 0x4B5BFF, 0xC2C8FF, Gravity::new,
            "Gravity Crush", "Lifts enemies up, then slams them down",
            "Gravity Well", "A well that pulls in and holds enemies", 140),
    TIDAL("tidal_mace", "Tidal Mace", MaceTier.SPECIAL, 0x1E8FFF, 0x46E8D2, Tidal::new,
            "Tidal Wave", "A huge wave washes enemies away",
            "Riptide Rush", "Rocket forward like a trident, even on land", 80),
    ECHO("echo_mace", "Echo Mace", MaceTier.SPECIAL, 0x17B8AA, 0x063A36, Echo::new,
            "Sonic Shockwave", "A ring of sonic booms that ignores armor",
            "Sonic Boom", "A warden's sonic beam", 120),
    CRYSTAL("crystal_mace", "Crystal Mace", MaceTier.SPECIAL, 0xC98BFF, 0xFFDDFF, Crystal::new,
            "Crystal Eruption", "Giant amethyst crystals burst out of the ground",
            "Crystal Fortress", "Crystal walls surround you, you get very tough", 280),
    SPRINGSLIME("springslime_mace", "Springslime Mace", MaceTier.SPECIAL, 0x7FE06A, 0x3E9E3A, Springslime::new,
            "Super Bounce", "You bounce way back up (chain smashes!)",
            "Slime Cannon", "A bouncing slime ball sends enemies flying", 60),
    WITHER("wither_mace", "Wither Mace", MaceTier.SPECIAL, 0x56525F, 0x1B181F, Wither::new,
            "Soul Reap", "Withers everything nearby and steals life",
            "Wither Skulls", "Fire three exploding wither skulls", 100),
    SOLAR("solar_mace", "Solar Mace", MaceTier.SPECIAL, 0xFFC93A, 0xFFF6CC, Solar::new,
            "Solar Flare", "Blinding light burns undead and heals you",
            "Sunbeam", "A beam of sunlight burns where you look", 160),
    BLOODLUST("bloodlust_mace", "Bloodlust Mace", MaceTier.SPECIAL, 0xD0122F, 0x5A0010, Bloodlust::new,
            "Blood Nova", "A crimson blast that heals you",
            "Blood Frenzy", "Trade 2 hearts: strength, speed, healing hits", 400),

    // ------------------------------------------------------------------ overpowered maces
    STARFALL("starfall_mace", "Starfall Mace", MaceTier.MYTHIC, 0xFF7B2E, 0x8A5CFF, Starfall::new,
            "Meteor Impact", "Your smash hits like a meteor and blasts a crater",
            "Meteor Shower", "Meteors rain down where you look", 200,
            "Extinction Event", "Call one gigantic meteor from the sky", 900),
    THUNDERLORD("thunderlord_mace", "Thunderlord Mace", MaceTier.MYTHIC, 0x4FC3FF, 0xFFF27A, Thunderlord::new,
            "Judgment", "A ring of lightning bolts crashes down around you",
            "Storm Call", "A storm cloud strikes every enemy under it", 240,
            "Wrath of the Heavens", "Rise up and strike every enemy around", 800),
    SINGULARITY("singularity_mace", "Singularity Mace", MaceTier.MYTHIC, 0x9B30FF, 0xFF4FD8, Singularity::new,
            "Event Horizon", "A black hole swallows enemies, then explodes",
            "Void Orbs", "Five homing void orbs hunt enemies down", 160,
            "Big Crunch", "A giant black hole, then a supernova", 1000),
    DRAGONHEART("dragonheart_mace", "Dragonheart Mace", MaceTier.MYTHIC, 0xD94CFF, 0xFF8AF7, Dragonheart::new,
            "Dragon's Roar", "A blast of burning dragon's breath",
            "Dragonfire", "Breathe three dragon fireballs", 160,
            "Dragon Dive", "Soar into the sky, then dive for a colossal smash", 800),
    PRISMATIC("prismatic_mace", "Prismatic Mace", MaceTier.MYTHIC, 0xFF5AD2, 0x6AF2FF, Prismatic::new,
            "Prism Burst", "Seven rainbow shockwaves, each a different element",
            "Rainbow Beam", "A giant rainbow laser that pierces everything", 200,
            "Supernova", "Gather every color of light, then explode", 1200);

    public final String id;
    public final String displayName;
    public final MaceTier tier;
    /** Main color of this mace's effects. */
    public final int color;
    /** Second color (cores, sparks). */
    public final int accent;
    private final Supplier<MaceAbility> factory;
    private MaceAbility ability;

    public final String smashName, smashInfo;
    public final String useName, useInfo;
    public final int useCooldown;
    public final String ultName, ultInfo;
    public final int ultCooldown;

    MaceType(String id, String displayName, MaceTier tier, int color, int accent, Supplier<MaceAbility> factory,
             String smashName, String smashInfo, String useName, String useInfo, int useCooldown) {
        this(id, displayName, tier, color, accent, factory, smashName, smashInfo, useName, useInfo, useCooldown, null, null, 0);
    }

    MaceType(String id, String displayName, MaceTier tier, int color, int accent, Supplier<MaceAbility> factory,
             String smashName, String smashInfo, String useName, String useInfo, int useCooldown,
             String ultName, String ultInfo, int ultCooldown) {
        this.id = id;
        this.displayName = displayName;
        this.tier = tier;
        this.color = color;
        this.accent = accent;
        this.factory = factory;
        this.smashName = smashName;
        this.smashInfo = smashInfo;
        this.useName = useName;
        this.useInfo = useInfo;
        this.useCooldown = useCooldown;
        this.ultName = ultName;
        this.ultInfo = ultInfo;
        this.ultCooldown = ultCooldown;
    }

    public boolean mythic() {
        return tier == MaceTier.MYTHIC;
    }

    public boolean hasUltimate() {
        return ultName != null;
    }

    public MaceAbility ability() {
        if (ability == null) ability = factory.get();
        return ability;
    }

    public static MaceType byOrdinal(int i) {
        MaceType[] all = values();
        return i >= 0 && i < all.length ? all[i] : null;
    }

    /** The mace's colour, lifted when it is too dark and grey to read on dark backgrounds (tooltips, the HUD). */
    public int textColor() {
        int r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
        double lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
        int spread = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
        if (lum >= 0.4 || spread > 60) return color;
        double k = 0.45;
        r += (int) ((255 - r) * k);
        g += (int) ((255 - g) * k);
        b += (int) ((255 - b) * k);
        return (r << 16) | (g << 8) | b;
    }
}
