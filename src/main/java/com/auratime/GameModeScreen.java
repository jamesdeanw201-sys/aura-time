package com.auratime;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

public class GameModeScreen extends Screen {

    public GameModeScreen() {
        super(Component.literal("Gamemode"));
    }

    @Override
    protected void init() {
        int w = 160;
        int x = this.width / 2 - w / 2;
        int y = this.height / 2 - 60;

        this.addRenderableWidget(new StringWidget(x, y - 16, w, 10,
                Component.literal("Switch gamemode"), this.font));

        addModeButton(x, y, w, "Survival", GameType.SURVIVAL, "survival");
        addModeButton(x, y + 24, w, "Creative", GameType.CREATIVE, "creative");
        addModeButton(x, y + 48, w, "Adventure", GameType.ADVENTURE, "adventure");
        addModeButton(x, y + 72, w, "Spectator", GameType.SPECTATOR, "spectator");

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(x, y + 104, w, 20).build());
    }

    private void addModeButton(int x, int y, int w, String label, GameType mode, String commandName) {
        this.addRenderableWidget(Button.builder(Component.literal(label), b -> switchTo(commandName, label))
                .bounds(x, y, w, 20).build());
    }

    private void switchTo(String commandName, String label) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        // Check if we are on a singleplayer server or multiplayer server
        if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
            // Singleplayer fallback (directly setting it via integrated server)
            var server = mc.getSingleplayerServer();
            final java.util.UUID id = player.getUUID();
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(id);
                if (sp != null) {
                    sp.setGameMode(getGameTypeFromName(commandName));
                }
            });
            player.sendSystemMessage(Component.literal("Gamemode: " + label));
        } else {
            // Multiplayer: Send chat command (requires OP/cheats enabled on the server)
            player.connection.sendChat("/gamemode " + commandName);
        }

        this.onClose();
    }

    private GameType getGameTypeFromName(String name) {
        return switch (name) {
            case "creative" -> GameType.CREATIVE;
            case "adventure" -> GameType.ADVENTURE;
            case "spectator" -> GameType.SPECTATOR;
            default -> GameType.SURVIVAL;
        };
    }
}
