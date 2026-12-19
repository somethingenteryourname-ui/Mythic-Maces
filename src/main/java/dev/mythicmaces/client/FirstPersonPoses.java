package dev.mythicmaces.client;

import dev.mythicmaces.Config;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.item.MaceBuffItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;

/**
 * First person ability animations: the mace in your hand is swung around the camera.
 * Tracks: rotation X (up/down), Y (left/right), Z (tilt) in degrees, then x/y/z offset in blocks.
 * Positive X lifts the mace up, positive Y swings it to the left.
 */
public final class FirstPersonPoses {

    private static final Map<Anim, Keyframes> TRACKS = new EnumMap<>(Anim.class);

    static {
        //                                  t     rotX    rotY   rotZ    x      y      z
        TRACKS.put(Anim.SLAM, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.34f, 75f, 10f, 0f, -0.05f, 0.30f, 0.15f},
                new float[]{0.42f, 80f, 10f, 0f, -0.05f, 0.32f, 0.15f},
                new float[]{0.52f, -45f, 5f, 0f, -0.05f, -0.15f, -0.15f},
                new float[]{0.85f, -42f, 5f, 0f, -0.05f, -0.15f, -0.15f},
                new float[]{1.00f, -25f, 0f, 0f, 0f, -0.05f, 0f}));
        TRACKS.put(Anim.SWING, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.32f, 8f, -45f, -20f, 0.18f, 0.05f, 0.10f},
                new float[]{0.50f, 4f, 75f, 25f, -0.12f, 0f, -0.10f},
                new float[]{1.00f, 0f, 60f, 20f, -0.05f, -0.05f, 0f}));
        TRACKS.put(Anim.THRUST, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.20f, 20f, -10f, 0f, 0.05f, 0.05f, 0.18f},
                new float[]{0.34f, -12f, 0f, 0f, -0.10f, 0.10f, -0.45f},
                new float[]{0.75f, -10f, 0f, 0f, -0.10f, 0.10f, -0.42f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.SKY, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.22f, 80f, 0f, 0f, -0.05f, 0.40f, 0.10f},
                new float[]{0.85f, 82f, 0f, 0f, -0.05f, 0.42f, 0.10f},
                new float[]{1.00f, 40f, 0f, 0f, 0f, 0.20f, 0.05f}));
        TRACKS.put(Anim.SPIN, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.12f, 5f, -40f, -60f, 0.15f, 0.05f, 0f},
                new float[]{0.50f, 5f, 40f, -60f, -0.10f, 0.05f, 0f},
                new float[]{0.88f, 5f, -40f, -60f, 0.15f, 0.05f, 0f},
                new float[]{1.00f, 0f, 0f, -20f, 0f, 0f, 0f}));
        TRACKS.put(Anim.LEAP, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, -20f, 0f, 0f, 0f, -0.15f, 0.05f},
                new float[]{0.32f, 75f, 5f, 0f, -0.05f, 0.35f, 0.10f},
                new float[]{0.80f, 75f, 5f, 0f, -0.05f, 0.35f, 0.10f},
                new float[]{1.00f, 30f, 0f, 0f, 0f, 0.10f, 0f}));
        TRACKS.put(Anim.IMPACT, new Keyframes(
                new float[]{0.00f, -45f, 5f, 0f, -0.05f, -0.18f, -0.15f},
                new float[]{0.60f, -40f, 5f, 0f, -0.05f, -0.15f, -0.12f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.CHANNEL, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.15f, 35f, 20f, 0f, -0.25f, 0.25f, -0.10f},
                new float[]{0.80f, 40f, 20f, 0f, -0.25f, 0.28f, -0.10f},
                new float[]{0.88f, 80f, 10f, 0f, -0.05f, 0.35f, 0.15f},
                new float[]{1.00f, -40f, 5f, 0f, -0.05f, -0.12f, -0.12f}));
        TRACKS.put(Anim.RAISE, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, 70f, 0f, 0f, 0f, 0.30f, 0.10f},
                new float[]{1.00f, 70f, 0f, 0f, 0f, 0.30f, 0.10f}));
    }

    private FirstPersonPoses() {
    }

    public static void apply(AbstractClientPlayerEntity player, Hand hand, ItemStack item, MatrixStack matrices, float tickProgress) {
        if (!Config.get().firstPersonAnimations || hand != Hand.MAIN_HAND) return;
        if (!MaceBuffItem.isMace(item)) return;
        ClientAnims.Playing playing = ClientAnims.get(player.getId());
        if (playing == null) return;
        Keyframes track = TRACKS.get(playing.anim());
        if (track == null) return;
        float t = playing.progress(System.currentTimeMillis());
        float w = Keyframes.envelope(t, 0.05f, 0.2f);
        float[] v = track.at(t);
        matrices.translate(v[3] * w, v[4] * w, v[5] * w);
        float d = (float) (Math.PI / 180.0) * w;
        matrices.multiply(new Quaternionf().rotationXYZ(v[0] * d, v[1] * d, v[2] * d));
    }
}
