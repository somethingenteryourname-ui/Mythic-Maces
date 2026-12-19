package dev.mythicmaces.ability;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** The abilities of one mace. */
public interface MaceAbility {

    /**
     * A smash attack landed (or a Ground Slam).
     *
     * @param ground the impact point on the ground
     * @param target the enemy that was smashed, or null for a Ground Slam
     * @param heft   how hard the smash was: 0.6 (short fall) .. 2.4 (huge fall). Scales size and damage.
     */
    void smash(Ctx c, Vec3d ground, LivingEntity target, double heft);

    /** Right-click. */
    void use(Ctx c);

    /** Sneak + right-click (overpowered maces). */
    default void ultimate(Ctx c) {
        use(c);
    }
}
