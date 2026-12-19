package dev.mythicmaces.mixin;

import net.minecraft.entity.decoration.Brightness;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.math.AffineTransformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the mod drive display entities (used for the big 3D power effects). */
@Mixin(DisplayEntity.class)
public interface DisplayEntityInvoker {

    @Invoker("setTransformation")
    void mm$setTransformation(AffineTransformation transformation);

    @Invoker("setInterpolationDuration")
    void mm$setInterpolationDuration(int ticks);

    @Invoker("setStartInterpolation")
    void mm$setStartInterpolation(int ticks);

    @Invoker("setTeleportDuration")
    void mm$setTeleportDuration(int ticks);

    @Invoker("setBillboardMode")
    void mm$setBillboardMode(DisplayEntity.BillboardMode mode);

    @Invoker("setBrightness")
    void mm$setBrightness(Brightness brightness);

    @Invoker("setViewRange")
    void mm$setViewRange(float range);

    @Invoker("setShadowRadius")
    void mm$setShadowRadius(float radius);
}
