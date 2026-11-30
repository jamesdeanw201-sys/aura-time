package com.auratime;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.util.UUID;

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

        addModeButton(x, y, w, "Survival", GameType.SURVIVAL);
        addModeButton(x, y + 24, w, "Creative", GameType.CREATIVE);
        addModeButton(x, y + 48, w, "Adventure", GameType.ADVENTURE);
        addModeButton(x, y + 72, w, "Spectator", GameType.SPECTATOR);

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(x, y + 104, w, 20).build());
    }

    private void addModeButton(int x, int y, int w, String label, GameType mode) {
        this.addRenderableWidget(Button.builder(Component.literal(label), b -> switchTo(mode, label))
                .bounds(x, y, w, 20).build());
    }

    private void switchTo(GameType mode, String label) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        var server = mc.getSingleplayerServer();
        if (server == null) {
            player.sendSystemMessage(Component.literal(
                    "Gamemode switching only works in singleplayer worlds."));
            return;
        }

        final UUID id = player.getUUID();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
                sp.setGameMode(mode);
            }
        });
        player.sendSystemMessage(Component.literal("Gamemode: " + label));
        this.onClose();
    }
}
