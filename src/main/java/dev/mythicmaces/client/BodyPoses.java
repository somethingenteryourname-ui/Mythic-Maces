package dev.mythicmaces.client;

import dev.mythicmaces.Config;
import dev.mythicmaces.item.Anim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.EnumMap;
import java.util.Map;

/**
 * Third person body animations for the mace abilities, layered on top of the vanilla pose.
 * Every track holds, in radians: right arm pitch/yaw/roll, left arm pitch/yaw/roll, body yaw, right leg pitch, left leg pitch.
 * (Arm pitch -1.57 = arm straight forward, -3.1 = straight up.)
 */
public final class BodyPoses {

    private static final Map<Anim, Keyframes> TRACKS = new EnumMap<>(Anim.class);

    static {
        //                         t      rP     rY     rR     lP     lY     lR   body   rLeg   lLeg
        TRACKS.put(Anim.SLAM, new Keyframes(
                new float[]{0.00f, -0.40f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.34f, -3.05f, -0.15f, 0f, -3.05f, 0.30f, 0f, 0f, 0.20f, -0.20f},
                new float[]{0.42f, -3.10f, -0.15f, 0f, -3.10f, 0.30f, 0f, 0f, 0.20f, -0.20f},
                new float[]{0.52f, -0.45f, -0.20f, 0f, -0.55f, 0.55f, 0f, 0f, 0.55f, -0.65f},
                new float[]{0.85f, -0.50f, -0.20f, 0f, -0.60f, 0.55f, 0f, 0f, 0.55f, -0.65f},
                new float[]{1.00f, -0.55f, -0.20f, 0f, -0.60f, 0.50f, 0f, 0f, 0.30f, -0.35f}));
        TRACKS.put(Anim.SWING, new Keyframes(
                new float[]{0.00f, -0.40f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.32f, -1.50f, 1.15f, 0f, -0.40f, 0.30f, 0f, 0.60f, 0.25f, -0.25f},
                new float[]{0.50f, -1.55f, -1.20f, 0f, -0.40f, 0.30f, 0f, -0.70f, -0.30f, 0.30f},
                new float[]{1.00f, -1.15f, -1.25f, 0f, -0.30f, 0.20f, 0f, -0.55f, -0.20f, 0.20f}));
        TRACKS.put(Anim.THRUST, new Keyframes(
                new float[]{0.00f, -0.40f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.20f, -1.20f, 0.35f, 0f, -0.30f, 0.20f, 0f, 0.35f, 0.30f, -0.30f},
                new float[]{0.34f, -1.65f, -0.05f, 0f, -0.70f, 0.40f, 0f, -0.20f, 0.45f, -0.55f},
                new float[]{0.75f, -1.60f, -0.05f, 0f, -0.70f, 0.40f, 0f, -0.20f, 0.45f, -0.55f},
                new float[]{1.00f, -1.30f, 0.00f, 0f, -0.40f, 0.20f, 0f, 0.00f, 0.20f, -0.20f}));
        TRACKS.put(Anim.SKY, new Keyframes(
                new float[]{0.00f, -0.40f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.22f, -3.10f, 0.10f, 0f, -0.10f, 0.00f, -0.45f, 0f, 0f, 0f},
                new float[]{0.85f, -3.12f, 0.10f, 0f, -0.10f, 0.00f, -0.50f, 0f, 0f, 0f},
                new float[]{1.00f, -2.60f, 0.10f, 0f, -0.10f, 0.00f, -0.30f, 0f, 0f, 0f}));
        TRACKS.put(Anim.SPIN, new Keyframes(
                new float[]{0.00f, -0.40f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.12f, -1.55f, 1.30f, 0f, -1.20f, -1.10f, 0f, 0f, 0.20f, -0.20f},
                new float[]{0.88f, -1.55f, 1.30f, 0f, -1.20f, -1.10f, 0f, 25.13f, 0.20f, -0.20f},
                new float[]{1.00f, -1.20f, 1.00f, 0f, -0.80f, -0.80f, 0f, 25.13f, 0.10f, -0.10f}));
        TRACKS.put(Anim.LEAP, new Keyframes(
                new float[]{0.00f, -0.40f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, -0.20f, 0.30f, 0f, 0.30f, -0.20f, 0f, 0f, 0.65f, -0.75f},
                new float[]{0.32f, -3.05f, 0.10f, 0f, -2.80f, 0.20f, 0f, 0f, -0.60f, -0.40f},
                new float[]{0.80f, -3.05f, 0.10f, 0f, -2.80f, 0.20f, 0f, 0f, -0.45f, -0.30f},
                new float[]{1.00f, -2.20f, 0.10f, 0f, -1.80f, 0.20f, 0f, 0f, -0.20f, -0.10f}));
        TRACKS.put(Anim.IMPACT, new Keyframes(
                new float[]{0.00f, -0.30f, -0.15f, 0f, -0.45f, 0.45f, 0f, 0f, 0.75f, -0.80f},
                new float[]{0.18f, -0.25f, -0.20f, 0f, -0.50f, 0.55f, 0f, 0f, 0.80f, -0.85f},
                new float[]{0.65f, -0.30f, -0.20f, 0f, -0.50f, 0.55f, 0f, 0f, 0.70f, -0.75f},
                new float[]{1.00f, -0.40f, -0.10f, 0f, -0.30f, 0.20f, 0f, 0f, 0.20f, -0.20f}));
        TRACKS.put(Anim.CHANNEL, new Keyframes(
                new float[]{0.00f, -0.40f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.15f, -2.10f, -0.30f, 0f, -2.10f, 0.55f, 0f, 0f, 0.15f, -0.15f},
                new float[]{0.80f, -2.25f, -0.30f, 0f, -2.25f, 0.55f, 0f, 0f, 0.15f, -0.15f},
                new float[]{0.88f, -3.10f, -0.15f, 0f, -3.10f, 0.30f, 0f, 0f, 0.15f, -0.15f},
                new float[]{1.00f, -0.50f, -0.20f, 0f, -0.60f, 0.55f, 0f, 0f, 0.55f, -0.60f}));
        TRACKS.put(Anim.RAISE, new Keyframes(
                new float[]{0.00f, -0.40f, 0.00f, 0f, 0.00f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, -3.05f, 0.10f, 0f, 0.00f, 0.00f, -0.25f, 0f, 0f, 0f},
                new float[]{1.00f, -3.05f, 0.10f, 0f, 0.00f, 0.00f, -0.25f, 0f, 0f, 0f}));
    }

    private BodyPoses() {
    }

    public static void apply(BipedEntityModel<?> model, BipedEntityRenderState state, int entityId) {
        if (!Config.get().bodyAnimations) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        Entity e = mc.world.getEntityById(entityId);
        if (!(e instanceof PlayerEntity)) return;
        ClientAnims.Playing playing = ClientAnims.get(entityId);
        if (playing == null) return;
        Keyframes track = TRACKS.get(playing.anim());
        if (track == null) return;
        float t = playing.progress(System.currentTimeMillis());
        float w = Keyframes.envelope(t, 0.06f, 0.18f);
        pose(model, track.at(t), w);
    }

    private static void pose(BipedEntityModel<?> m, float[] v, float w) {
        blend(m.rightArm, v[0], v[1], v[2], w);
        blend(m.leftArm, v[3], v[4], v[5], w);
        float bodyYaw = Keyframes.lerp(m.body.yaw, v[6], w);
        m.body.yaw = bodyYaw;
        // arms follow the turning body (same math vanilla uses for its swing)
        float sin = (float) Math.sin(bodyYaw), cos = (float) Math.cos(bodyYaw);
        m.rightArm.originZ = sin * 5.0f;
        m.rightArm.originX = -cos * 5.0f;
        m.leftArm.originZ = -sin * 5.0f;
        m.leftArm.originX = cos * 5.0f;
        m.rightArm.yaw += bodyYaw * w;
        m.leftArm.yaw += bodyYaw * w;
        m.rightLeg.pitch = Keyframes.lerp(m.rightLeg.pitch, v[7], w);
        m.leftLeg.pitch = Keyframes.lerp(m.leftLeg.pitch, v[8], w);
    }

    private static void blend(ModelPart part, float pitch, float yaw, float roll, float w) {
        part.pitch = Keyframes.lerp(part.pitch, pitch, w);
        part.yaw = Keyframes.lerp(part.yaw, yaw, w);
        part.roll = Keyframes.lerp(part.roll, roll, w);
    }
}
