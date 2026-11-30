package com.auratime;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;

/**
 * Aura Time - client-side Kill Aura.
 *  R       = toggle aura on/off
 *  (edit RANGE / HIT_PLAYERS below to tune)
 */
public class AuraTimeClient implements ClientModInitializer {
    public static final String MOD_ID = "aura_time";

    private static final double RANGE = 4.0;        // blocks
    private static final boolean HIT_PLAYERS = false; // keep false so it only hits mobs

    private static boolean enabled = false;
    private static KeyMapping toggleKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.aura_time.toggle",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                category));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) return;

        while (toggleKey.consumeClick()) {
            enabled = !enabled;
            player.displayClientMessage(
                    Component.literal("Aura Time: " + (enabled ? "ON" : "OFF")), true);
        }

        if (!enabled || !player.isAlive() || player.isSpectator()) return;

        // Only swing when the attack cooldown is (almost) fully charged.
        if (player.getAttackStrengthScale(0.5f) < 1.0f) return;

        mc.level.getEntitiesOfClass(
                        LivingEntity.class,
                        player.getBoundingBox().inflate(RANGE),
                        e -> e != player && e.isAlive() && !e.isInvulnerable()
                                && (HIT_PLAYERS || !(e instanceof Player))
                                && player.distanceTo(e) <= RANGE)
                .stream()
                .min(Comparator.comparingDouble(player::distanceTo))
                .ifPresent(target -> {
                    mc.gameMode.attack(player, target);
                    player.swing(InteractionHand.MAIN_HAND);
                });
    }
}
