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
        int w = 200;
        int x = this.width / 2 - w / 2;
        int y = this.height / 2 - 90;

        this.addRenderableWidget(new IntSlider(x, y, w, 20,
                "Range (blocks)", 1, 20, AuraConfig.range, v -> AuraConfig.range = v));

        this.addRenderableWidget(new IntSlider(x, y + 30, w, 20,
                "Hits per second", 1, 50, AuraConfig.hitsPerSecond, v -> AuraConfig.hitsPerSecond = v));

        this.addRenderableWidget(new IntSlider(x, y + 60, w, 20,
                "Speed (x)", 1, 20, AuraConfig.speedMultiplier, v -> AuraConfig.speedMultiplier = v));

        this.addRenderableWidget(new IntSlider(x, y + 90, w, 20,
                "Mine speed (x)", 1, 500, AuraConfig.mineSpeed, v -> AuraConfig.mineSpeed = v));

        this.addRenderableWidget(new IntSlider(x, y + 120, w, 20,
                "Aim accuracy (%)", 1, 100, AuraConfig.aimAccuracy, v -> AuraConfig.aimAccuracy = v));

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(x, y + 160, w, 20)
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
