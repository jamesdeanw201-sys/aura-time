package com.auratime;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Zoom: toggle with Z. Narrows the field of view (see GameRendererZoomMixin). */
public class ZoomFeature implements ClientModInitializer {
    private static final int KEY_Z = 90;

    private static boolean enabled = false;
    private static boolean sensApplied = false;
    private static double savedSens = 0.5;
    private static KeyMapping zoomKey;

    /** 1.0 = no zoom. Read by the mixin every frame. */
    public static double factor() {
        return enabled ? Math.max(1, AuraConfig.zoom) : 1.0;
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(AuraTimeClient.MOD_ID, "zoom"));
        zoomKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.zoom", KEY_Z, category));
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(Minecraft mc) {
        if (mc.player == null) {
            restoreSensitivity(mc);
            enabled = false;
            return;
        }

        while (zoomKey.consumeClick()) {
            enabled = !enabled;
            mc.player.sendSystemMessage(Component.literal(
                    "Zoom: " + (enabled ? "ON (x" + AuraConfig.zoom + ")" : "OFF")));
        }

        applySensitivity(mc);
    }

    /** Lowers mouse sensitivity while zoomed so aiming stays controllable. */
    private static void applySensitivity(Minecraft mc) {
        var opt = mc.options.sensitivity();
        if (enabled) {
            if (!sensApplied) {
                savedSens = opt.get();
                sensApplied = true;
            }
            double target = Math.max(eff(savedSens) / AuraConfig.zoom, eff(0.0));
            opt.set(fromEff(target));
        } else {
            restoreSensitivity(mc);
        }
    }

    private static void restoreSensitivity(Minecraft mc) {
        if (sensApplied) {
            mc.options.sensitivity().set(savedSens);
            sensApplied = false;
        }
    }

    // The game turns the sensitivity setting into mouse speed with this formula.
    private static double eff(double s) {
        double v = s * 0.6 + 0.2;
        return v * v * v * 8.0;
    }

    private static double fromEff(double e) {
        double s = (Math.cbrt(e / 8.0) - 0.2) / 0.6;
        return Math.max(0.0, Math.min(1.0, s));
    }
}
