package com.auratime.mixin;

import com.auratime.ZoomFeature;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Despite the file name, this now hooks Camera.calculateFov (where 26.x computes the FOV). */
@Mixin(Camera.class)
public class GameRendererZoomMixin {

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void auratime$zoom(CallbackInfoReturnable<Object> cir) {
        double z = ZoomFeature.factor();
        if (z <= 1.0) return;

        Object value = cir.getReturnValue();
        if (!(value instanceof Number n)) return;

        // True zoom: shrink the view angle so things look z times bigger.
        double half = Math.toRadians(n.doubleValue()) / 2.0;
        double zoomed = Math.toDegrees(2.0 * Math.atan(Math.tan(half) / z));

        if (value instanceof Double) {
            cir.setReturnValue(zoomed);
        } else {
            cir.setReturnValue((float) zoomed);
        }
    }
}
