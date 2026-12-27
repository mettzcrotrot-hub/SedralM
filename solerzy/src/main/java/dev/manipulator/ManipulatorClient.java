package dev.manipulator;

import dev.manipulator.mixin.OptionAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ManipulatorClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudRender.addModules();
        ClientTickEvents.END_CLIENT_TICK.register(LagGuard::tick);
        ClientTickEvents.END_CLIENT_TICK.register(FastItems::tick);
        ClientTickEvents.END_CLIENT_TICK.register(HudRender::sprint);
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.manipulator.menu",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("manipulator", "main"))));
        KeyBinding zoom = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.manipulator.zoom",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, key.getCategory()));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> zoom(mc, zoom.isPressed()));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) mc.setScreen(new HudEditScreen());
        });
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            for (String id : new String[]{"Fullbright", "No Shadows", "No Clouds", "No Hurt Cam", "No View Bobbing", "Toggle Sneak",
                    "No FOV Effects", "No Distortion", "No Darkness Pulse", "No Lightning Flash"})
                if (Config.on(id)) apply(id, true);
        });
        HudElementRegistry.addLast(Identifier.of("manipulator", "hud"), (ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden || mc.currentScreen instanceof HudEditScreen) return;
            Config.INSTANCE.hud.forEach((id, h) -> { if (h.on) HudRender.draw(ctx, id, h); });
        });
    }

    private static Integer oldFov;

    @SuppressWarnings("unchecked")
    private static void zoom(MinecraftClient mc, boolean pressed) {
        boolean want = pressed && mc.currentScreen == null && Config.on("Zoom");
        OptionAccessor fov = (OptionAccessor) (Object) mc.options.getFov();
        if (want) {
            if (oldFov == null) oldFov = mc.options.getFov().getValue();
            fov.manipulator$setValue(Config.INSTANCE.zoomFov);
        } else if (oldFov != null) {
            fov.manipulator$setValue(oldFov);
            oldFov = null;
        }
    }

    public static void toggle(String id) {
        boolean on = !Config.on(id);
        if (on) remember(id);
        Config.INSTANCE.toggles.put(id, on);
        apply(id, on);
        Config.save();
    }

    private static void remember(String id) {
        GameOptions o = MinecraftClient.getInstance().options;
        Config c = Config.INSTANCE;
        if (id.equals("Fullbright")) c.oldGamma = o.getGamma().getValue();
        if (id.equals("No Shadows")) c.oldShadows = o.getEntityShadows().getValue();
        if (id.equals("No Clouds")) c.oldClouds = o.getCloudRenderMode().getValue().name();
    }

    @SuppressWarnings("unchecked")
    static void apply(String id, boolean on) {
        GameOptions o = MinecraftClient.getInstance().options;
        Config c = Config.INSTANCE;
        switch (id) {
            // 10.0 = 1000%. Written directly because the slider caps at 100%.
            case "Fullbright" -> ((OptionAccessor) (Object) o.getGamma()).manipulator$setValue(on ? (Object) (c.brightness / 100.0) : (Object) c.oldGamma);
            case "No Shadows" -> o.getEntityShadows().setValue(!on && c.oldShadows);
            case "No Clouds" -> o.getCloudRenderMode().setValue(on ? CloudRenderMode.OFF : CloudRenderMode.valueOf(c.oldClouds));
            case "No Hurt Cam" -> o.getDamageTiltStrength().setValue(on ? 0.0 : 1.0);
            case "No View Bobbing" -> o.getBobView().setValue(!on);
            case "Toggle Sneak" -> o.getSneakToggled().setValue(on);
            case "No FOV Effects" -> o.getFovEffectScale().setValue(on ? 0.0 : 1.0);
            case "No Distortion" -> o.getDistortionEffectScale().setValue(on ? 0.0 : 1.0);
            case "No Darkness Pulse" -> o.getDarknessEffectScale().setValue(on ? 0.0 : 1.0);
            case "No Lightning Flash" -> o.getHideLightningFlashes().setValue(on);
            default -> {}
        }
    }
}
