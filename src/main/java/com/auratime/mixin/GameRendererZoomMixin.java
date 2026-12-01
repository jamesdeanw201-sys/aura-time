package com.auratime.mixin;

import com.auratime.ZoomFeature;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererZoomMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void auratime$zoom(CallbackInfoReturnable<Float> cir) {
        double z = ZoomFeature.factor();
        if (z <= 1.0) return;

        Object value = cir.getReturnValue();
        if (value instanceof Float fov) {
            // True zoom: shrink the view angle so things look z times bigger.
            double half = Math.toRadians(fov) / 2.0;
            double zoomed = 2.0 * Math.atan(Math.tan(half) / z);
            cir.setReturnValue((float) Math.toDegrees(zoomed));
        }
    }
}
