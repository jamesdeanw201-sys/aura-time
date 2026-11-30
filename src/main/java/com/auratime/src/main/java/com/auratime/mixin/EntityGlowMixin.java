package com.auratime.mixin;

import com.auratime.AuraTimeClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityGlowMixin {

    @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true, require = 0)
    private void auratime$espGlow(CallbackInfoReturnable<Boolean> cir) {
        if (!AuraTimeClient.espEnabled) return;
        Entity self = (Entity) (Object) this;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || self == mc.player) return;
        if (self instanceof LivingEntity) {
            cir.setReturnValue(true);
        }
    }
}
