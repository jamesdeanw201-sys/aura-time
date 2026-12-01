package com.auratime;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

public class AuraConfigScreen extends Screen {

    public AuraConfigScreen() {
        super(Component.literal("Aura Time"));
    }

    @Override
    protected void init() {
        int cw = 150;
        int gap = 10;
        int xl = this.width / 2 - cw - gap / 2;
        int xr = this.width / 2 + gap / 2;
        int y = this.height / 2 - 80;
        int step = 26;

        // Left column
        this.addRenderableWidget(new IntSlider(xl, y, cw, 20,
                "Range", 1, 20, AuraConfig.range, v -> AuraConfig.range = v));
        this.addRenderableWidget(new IntSlider(xl, y + step, cw, 20,
                "Hits/sec", 1, 50, AuraConfig.hitsPerSecond, v -> AuraConfig.hitsPerSecond = v));
        this.addRenderableWidget(new IntSlider(xl, y + step * 2, cw, 20,
                "Speed (x)", 1, 20, AuraConfig.speedMultiplier, v -> AuraConfig.speedMultiplier = v));
        this.addRenderableWidget(new IntSlider(xl, y + step * 3, cw, 20,
                "Mine speed (x)", 1, 500, AuraConfig.mineSpeed, v -> AuraConfig.mineSpeed = v));
        this.addRenderableWidget(new IntSlider(xl, y + step * 4, cw, 20,
                "Aim accuracy (%)", 1, 100, AuraConfig.aimAccuracy, v -> AuraConfig.aimAccuracy = v));

        // Right column
        this.addRenderableWidget(new IntSlider(xr, y, cw, 20,
                "Extra hearts", 0, 90, AuraConfig.extraHearts, v -> AuraConfig.extraHearts = v));
        this.addRenderableWidget(new IntSlider(xr, y + step, cw, 20,
                "Heart regen (HP/s)", 0, 20, AuraConfig.healthRegen, v -> AuraConfig.healthRegen = v));
        this.addRenderableWidget(new IntSlider(xr, y + step * 2, cw, 20,
                "Food regen (/s)", 0, 20, AuraConfig.foodRegen, v -> AuraConfig.foodRegen = v));
        this.addRenderableWidget(new IntSlider(xr, y + step * 3, cw, 20,
                "Refill food to", 1, 20, AuraConfig.refillFood, v -> AuraConfig.refillFood = v));
        this.addRenderableWidget(new IntSlider(xr, y + step * 4, cw, 20,
                "Zoom (x)", 1, 500, AuraConfig.zoom, v -> AuraConfig.zoom = v));

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(xl, y + step * 5 + 6, cw * 2 + gap, 20)
                .build());
    }

    @Override
    public void onClose() {
        AuraConfig.save();
        super.onClose();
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
            this.value = (intValue() - min) / (double) (max - min); // snap to whole numbers
            setter.accept(intValue());
        }
    }
}
