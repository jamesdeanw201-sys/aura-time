package com.auratime;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;

/**
 * Aura Time - client-side Kill Aura, ESP, item menu, and gamemode switcher.
 *  R = toggle aura on/off
 *  P = open config menu (range, hits per second)
 *  H = toggle ESP (glow outline on mobs and players, visible through walls)
 *  I = open the "Items, weapons, and more" menu
 *  G = open the gamemode switcher (singleplayer)
 */
public class AuraTimeClient implements ClientModInitializer {
    public static final String MOD_ID = "aura_time";

    private static final int KEY_R = 82;
    private static final int KEY_P = 80;
    private static final int KEY_H = 72;
    private static final int KEY_I = 73;
    private static final int KEY_G = 71;
    private static final boolean HIT_PLAYERS = false; // keep false so the aura only hits mobs

    private static boolean enabled = false;
    public static boolean espEnabled = false;
    private static double attackBudget = 0;
    private static boolean preloaded = false;
    private static KeyMapping toggleKey;
    private static KeyMapping configKey;
    private static KeyMapping espKey;
    private static KeyMapping itemKey;
    private static KeyMapping gamemodeKey;

    @Override
    public void onInitializeClient() {
        AuraConfig.load();

        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        toggleKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.toggle", KEY_R, category));
        configKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.config", KEY_P, category));
        espKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.esp", KEY_H, category));
        itemKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.items", KEY_I, category));
        gamemodeKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.aura_time.gamemode", KEY_G, category));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) return;

        if (!preloaded) {
            preloaded = true;
            ItemMenuScreen.preload();
        }

        while (configKey.consumeClick()) {
            if (mc.gui.screen() == null) {
                mc.setScreenAndShow(new AuraConfigScreen());
            }
        }

        while (itemKey.consumeClick()) {
            if (mc.gui.screen() == null) {
                mc.setScreenAndShow(new ItemMenuScreen());
            }
        }

        while (gamemodeKey.consumeClick()) {
            if (mc.gui.screen() == null) {
                mc.setScreenAndShow(new GameModeScreen());
            }
        }

        while (toggleKey.consumeClick()) {
            enabled = !enabled;
            attackBudget = 0;
            player.sendSystemMessage(
                    Component.literal("Aura Time: " + (enabled ? "ON" : "OFF")));
        }

        while (espKey.consumeClick()) {
            espEnabled = !espEnabled;
            player.sendSystemMessage(
                    Component.literal("ESP: " + (espEnabled ? "ON" : "OFF")));
        }

        if (!enabled || !player.isAlive() || player.isSpectator()) return;

        // The game ticks 20 times per second, so build up "attack budget" each tick.
        attackBudget += AuraConfig.hitsPerSecond / 20.0;
        double range = AuraConfig.range;

        while (attackBudget >= 1.0) {
            LivingEntity target = mc.level.getEntitiesOfClass(
                            LivingEntity.class,
                            player.getBoundingBox().inflate(range),
                            e -> e != player && e.isAlive() && !e.isInvulnerable()
                                    && (HIT_PLAYERS || !(e instanceof Player))
                                    && player.distanceTo(e) <= range)
                    .stream()
                    .min(Comparator.comparingDouble(player::distanceTo))
                    .orElse(null);

            if (target == null) {
                attackBudget = Math.min(attackBudget, 1.0); // don't stockpile hits with nothing to hit
                break;
            }
            mc.gameMode.attack(player, target);
            attackBudget -= 1.0;
        }
    }
}
