package dev.mythicmaces.mixin;

import dev.mythicmaces.client.CameraFx;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Camera shake on big impacts and a small camera kick on heavy swings (only the view moves, not your aim). */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    public abstract float getYaw();

    @Shadow
    public abstract float getPitch();

    @Inject(method = "update", at = @At("TAIL"))
    private void mm$shake(CallbackInfo ci) {
        float[] o = CameraFx.offset();
        if (o != null) setRotation(getYaw() + o[0], getPitch() + o[1]);
    }
}
