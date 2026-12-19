package dev.mythicmaces.item;

/** Body animations, played on the client for whoever used an ability (sent by id). */
public enum Anim {
    /** both hands high over the head, then slam the mace down */
    SLAM(22),
    /** big horizontal swing */
    SWING(16),
    /** point the mace forward (projectiles, beams, dashes) */
    THRUST(16),
    /** raise the mace to the sky and hold it there */
    SKY(30),
    /** spin around with the mace held out */
    SPIN(28),
    /** crouch, then spring up with the mace raised */
    LEAP(26),
    /** landing after a smash: knees bent, mace driven into the ground */
    IMPACT(16),
    /** hold the mace up in front with both hands, gathering power (ultimates) */
    CHANNEL(46),
    /** raise a freshly forged or buffed mace */
    RAISE(40);

    /** Length in ticks. */
    public final int ticks;

    Anim(int ticks) {
        this.ticks = ticks;
    }

    public static Anim byId(int id) {
        Anim[] all = values();
        return id >= 0 && id < all.length ? all[id] : null;
    }
}
