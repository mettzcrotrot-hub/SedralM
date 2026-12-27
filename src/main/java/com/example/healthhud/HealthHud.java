/*
 * MIT License
 *
 * Copyright (c) 2026 SedralM
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
// SPDX-License-Identifier: MIT
package com.example.healthhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/** @author SedralM */
public class HealthHud implements ClientModInitializer {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("healthhud.properties");
    private static final int[] COLORS = {0xFFFF5555, 0xFFFFAA00};
    // {x, y} for health (0) and saturation (1)
    private static final int[][] POS = {{10, 10}, {10, 22}};

    @Override
    public void onInitializeClient() {
        load();

        KeyMapping edit = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.healthhud.edit", InputConstants.KEY_H, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (edit.consumeClick()) mc.setScreen(new EditScreen());
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("healthhud", "hud"),
                (graphics, delta) -> {
                    if (!(Minecraft.getInstance().screen instanceof EditScreen)) draw(graphics);
                });
    }

    private static String text(int i) {
        var player = Minecraft.getInstance().player;
        if (player == null) return "0.00";
        float value = i == 0
                ? player.getHealth() + player.getAbsorptionAmount()
                : player.getFoodData().getSaturationLevel();
        return String.format(Locale.US, "%.2f", value);
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        var font = Minecraft.getInstance().font;
        for (int i = 0; i < POS.length; i++) {
            graphics.text(font, text(i), POS[i][0], POS[i][1], COLORS[i], true);
        }
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader in = Files.newBufferedReader(FILE)) {
            Properties p = new Properties();
            p.load(in);
            for (int i = 0; i < POS.length; i++) {
                POS[i][0] = Integer.parseInt(p.getProperty("x" + i, "" + POS[i][0]));
                POS[i][1] = Integer.parseInt(p.getProperty("y" + i, "" + POS[i][1]));
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("HealthHud: could not load config: " + e);
        }
    }

    private static void save() {
        Properties p = new Properties();
        for (int i = 0; i < POS.length; i++) {
            p.setProperty("x" + i, "" + POS[i][0]);
            p.setProperty("y" + i, "" + POS[i][1]);
        }
        try (Writer out = Files.newBufferedWriter(FILE)) {
            p.store(out, "HealthHud positions");
        } catch (IOException e) {
            System.err.println("HealthHud: could not save config: " + e);
        }
    }

    private static class EditScreen extends Screen {
        private int dragging = -1;
        private int offsetX, offsetY;

        EditScreen() {
            super(Component.literal("Move HUD"));
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            super.extractRenderState(graphics, mouseX, mouseY, delta);
            graphics.text(this.font, "Drag the numbers. Esc saves.",
                    this.width / 2 - 70, 30, 0xFFFFFFFF, true);
            draw(graphics);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            for (int i = 0; i < POS.length; i++) {
                int x = POS[i][0], y = POS[i][1];
                if (event.x() >= x && event.x() <= x + this.font.width(text(i))
                        && event.y() >= y && event.y() <= y + 9) {
                    dragging = i;
                    offsetX = (int) event.x() - x;
                    offsetY = (int) event.y() - y;
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
            if (dragging < 0) return super.mouseDragged(event, dx, dy);
            POS[dragging][0] = Math.max(0, Math.min(this.width - 30, (int) event.x() - offsetX));
            POS[dragging][1] = Math.max(0, Math.min(this.height - 9, (int) event.y() - offsetY));
            return true;
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent event) {
            dragging = -1;
            return super.mouseReleased(event);
        }

        @Override
        public void removed() {
            save();
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
