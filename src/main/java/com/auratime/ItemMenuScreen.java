package com.auratime;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;

public class ItemMenuScreen extends Screen {

    private record Entry(Item item, String name, String id) {}

    private static List<Entry> ALL;

    private static final int MAX_QUANTITY = 64;

    private List<Entry> filtered = new ArrayList<>();
    private Button[] rows = new Button[0];
    private EditBox search;
    private StringWidget status;
    private StringWidget selectedLabel;

    private static String query = "";
    private int offset = 0;
    private Entry selected = null;
    private int quantity = 1;

    /** Builds the item list once. Called when you join a world so the menu opens instantly. */
    public static synchronized void preload() {
        if (ALL != null) return;
        List<Entry> list = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            String name = item.getDefaultInstance().getHoverName().getString();
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            list.add(new Entry(item, name, id));
        }
        list.sort(Comparator.comparing(e -> e.name().toLowerCase()));
        ALL = list;
    }

    public ItemMenuScreen() {
        super(Component.literal("Items, weapons, and more"));
        preload();
    }

    @Override
    protected void init() {
        int w = 240;
        int x = this.width / 2 - w / 2;
        int rowCount = Math.max(3, Math.min(12, (this.height - 160) / 22));

        int titleY = 12;
        int searchY = 28;
        int rowsY = 54;
        int statusY = rowsY + rowCount * 22 + 2;
        int pageY = statusY + 14;
        int selectedY = pageY + 24;
        int sliderY = selectedY + 14;
        int giveY = sliderY + 24;

        this.addRenderableWidget(new StringWidget(x, titleY, w, 10,
                Component.literal("Items, weapons, and more"), this.font));

        search = new EditBox(this.font, x, searchY, w, 20, Component.literal("Search"));
        search.setValue(query);
        search.setResponder(s -> {
            query = s;
            offset = 0;
            refresh();
        });
        this.addRenderableWidget(search);

        rows = new Button[rowCount];
        for (int i = 0; i < rowCount; i++) {
            final int index = i;
            rows[i] = Button.builder(Component.empty(), b -> select(index))
                    .bounds(x, rowsY + i * 22, w, 20)
                    .build();
            this.addRenderableWidget(rows[i]);
        }

        status = new StringWidget(x, statusY, w, 10, Component.empty(), this.font);
        this.addRenderableWidget(status);

        this.addRenderableWidget(Button.builder(Component.literal("Previous page"), b -> scroll(-rowCount))
                .bounds(x, pageY, w / 2 - 2, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Next page"), b -> scroll(rowCount))
                .bounds(x + w / 2 + 2, pageY, w / 2 - 2, 20).build());

        selectedLabel = new StringWidget(x, selectedY, w, 10, Component.empty(), this.font);
        this.addRenderableWidget(selectedLabel);

        this.addRenderableWidget(new IntSlider(x, sliderY, w, 20,
                "Quantity", 1, MAX_QUANTITY, quantity, v -> {
            quantity = v;
            updateSelectedLabel();
        }));

        this.addRenderableWidget(Button.builder(Component.literal("Give"), b -> give())
                .bounds(x, giveY, w / 2 - 2, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(x + w / 2 + 2, giveY, w / 2 - 2, 20).build());

        this.setInitialFocus(search);
        refresh();
    }

    private void refresh() {
        String q = query.toLowerCase().trim();
        List<Entry> result = new ArrayList<>();
        for (Entry e : ALL) {
            if (q.isEmpty() || e.name().toLowerCase().contains(q) || e.id().contains(q)) {
                result.add(e);
            }
        }
        filtered = result;
        clampOffset();
        updateRows();
        updateSelectedLabel();
    }

    private void clampOffset() {
        int max = Math.max(0, filtered.size() - rows.length);
        offset = Math.max(0, Math.min(offset, max));
    }

    private void scroll(int amount) {
        offset += amount;
        clampOffset();
        updateRows();
    }

    private void updateRows() {
        for (int i = 0; i < rows.length; i++) {
            int idx = offset + i;
            if (idx < filtered.size()) {
                Entry e = filtered.get(idx);
                String prefix = (e == selected) ? "> " : "";
                rows[i].setMessage(Component.literal(prefix + e.name()));
                rows[i].visible = true;
            } else {
                rows[i].visible = false;
            }
        }
        int shown = Math.min(rows.length, Math.max(0, filtered.size() - offset));
        int from = filtered.isEmpty() ? 0 : offset + 1;
        status.setMessage(Component.literal(
                "Showing " + from + "-" + (offset + shown) + " of " + filtered.size()));
    }

    private void select(int rowIndex) {
        int idx = offset + rowIndex;
        if (idx < filtered.size()) {
            selected = filtered.get(idx);
            updateRows();
            updateSelectedLabel();
        }
    }

    private void updateSelectedLabel() {
        if (selectedLabel == null) return;
        if (selected == null) {
            selectedLabel.setMessage(Component.literal("Click an item to select it"));
        } else {
            selectedLabel.setMessage(Component.literal(selected.name() + " x" + quantity));
        }
    }

    private void give() {
        if (selected == null) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        final Item item = selected.item();
        final int qty = quantity;
        final int maxStack = Math.max(1, item.getDefaultMaxStackSize());

        // Singleplayer: add straight to the server-side inventory (works in any game mode).
        var server = mc.getSingleplayerServer();
        if (server != null) {
            final UUID id = player.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp == null) return;
                int left = qty;
                int notAdded = 0;
                while (left > 0) {
                    int n = Math.min(left, maxStack);
                    ItemStack stack = new ItemStack(item, n);
                    sp.getInventory().add(stack);
                    notAdded += stack.getCount(); // anything that didn't fit
                    left -= n;
                }
                if (notAdded > 0) {
                    sp.sendSystemMessage(Component.literal(
                            "Inventory full - could not add " + notAdded));
                }
            });
            return;
        }

        // Multiplayer: add straight to the server-side inventory (works in any game mode).
        if (mc.gameMode != null && player.hasInfiniteMaterials()) {
            int left = qty;
            for (int i = 0; i < 36 && left > 0; i++) {
                if (!player.getInventory().getItem(i).isEmpty()) continue;
                int n = Math.min(left, maxStack);
                int menuSlot = (i < 9) ? 36 + i : i; // hotbar is menu slots 36-44
                mc.gameMode.handleCreativeModeItemAdd(new ItemStack(item, n), menuSlot);
                left -= n;
            }
            if (left > 0) {
                player.sendSystemMessage(Component.literal("Inventory full - could not add " + left));
            }
            return;
        }

        player.sendSystemMessage(Component.literal(
                "Items menu: needs a singleplayer world, or creative mode on a server."));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll(scrollY > 0 ? -1 : 1);
        return true;
    }

    private static class IntSlider extends AbstractSliderButton {
        private final String label;
        private final int min;
        private final int max;
        private final IntConsumer setter;

        IntSlider(int x, int y, int w, int h, String label, int min, int max, int current, IntConsumer setter) {
            super(x, y, w, h, Component.empty(), (current - min) / (double) (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.setter = setter;
            updateMessage();
        }

        private int intValue() {
            return (int) Math.round(min + this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label + ": " + intValue()));
        }

        @Override
        protected void applyValue() {
            this.value = (intValue() - min) / (double) (max - min);
            setter.accept(intValue());
        }
    }
}
