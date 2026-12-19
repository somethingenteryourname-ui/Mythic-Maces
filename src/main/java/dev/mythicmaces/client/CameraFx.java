package dev.mythicmaces.client;

import dev.mythicmaces.Config;

/** Camera shake for big impacts and a small pitch kick on heavy swings. Applied in {@code CameraMixin}. */
public final class CameraFx {

    private static float strength;
    private static int ticksLeft;
    private static int total;

    private static float kick;
    private static long kickStart;
    private static final long KICK_MS = 380;

    private CameraFx() {
    }

    public static void start(float s, int ticks, float pitchKick) {
        if (!Config.get().cameraShake) return;
        if (s > 0 && s >= strength * (ticksLeft / (float) Math.max(1, total))) {
            strength = s;
            ticksLeft = ticks;
            total = ticks;
        }
        if (pitchKick != 0) {
            kick = pitchKick;
            kickStart = System.currentTimeMillis();
        }
    }

    public static void tick() {
        if (ticksLeft > 0) ticksLeft--;
    }

    /** Yaw and pitch offset for this frame, or null when the camera is still. */
    public static float[] offset() {
        if (!Config.get().cameraShake) return null;
        float yaw = 0, pitch = 0;
        boolean any = false;
        if (ticksLeft > 0 && total > 0) {
            float fade = ticksLeft / (float) total;
            float amp = strength * fade * fade;
            double t = System.nanoTime() / 1.0e9;
            yaw += (float) ((Math.sin(t * 47.0) + Math.sin(t * 29.0 + 1.3) * 0.6) * amp);
            pitch += (float) ((Math.sin(t * 53.0 + 2.1) + Math.sin(t * 31.0) * 0.5) * amp * 0.7);
            any = true;
        }
        long age = System.currentTimeMillis() - kickStart;
        if (kick != 0 && age < KICK_MS) {
            float f = age / (float) KICK_MS;
            // snap in fast, ease back out
            float shape = f < 0.15f ? f / 0.15f : (1 - (f - 0.15f) / 0.85f);
            shape = shape * shape * (3 - 2 * shape);
            // the camera's pitch grows downward, so a negative kick (dip) adds pitch
            pitch -= kick * shape;
            any = true;
        }
        return any ? new float[]{yaw, pitch} : null;
    }
}
