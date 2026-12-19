package dev.mythicmaces.mixin;

import dev.mythicmaces.client.BodyPoses;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Third person body animations: after vanilla has posed a player's arms/legs for this frame,
 * the blade moves (wind-ups, slams, dashes, spins) and the two-handed greatsword grip are layered on top.
 * Armor uses the same model class, so armor follows the pose too.
 */
@Mixin(BipedEntityModel.class)
public abstract class BipedModelMixin {

    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V",
            at = @At("TAIL"), require = 0)
    private void mm$bladePose(BipedEntityRenderState state, CallbackInfo ci) {
        Object s = state;
        if (!(s instanceof PlayerEntityRenderState player)) return;
        BipedEntityModel<?> model = (BipedEntityModel<?>) (Object) this;
        BodyPoses.apply(model, state, player.id);
    }
}
