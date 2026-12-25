package dev.aero.client;

import dev.aero.client.gui.ClickGuiScreen;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AeroClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("aero");
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("aero.json");
    public static Config config = new Config();

    private final Smp smp = new Smp();
    private KeyBinding menuKey;
    private KeyBinding espKey;
    private KeyBinding fullbrightKey;
    private KeyBinding sprintKey;

    @Override
    public void onInitializeClient() {
        config = Config.load(CONFIG_FILE);
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("aero", "main"));
        menuKey = register("key.aero.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        espKey = register("key.aero.esp", GLFW.GLFW_KEY_G, category);
        fullbrightKey = register("key.aero.fullbright", GLFW.GLFW_KEY_H, category);
        sprintKey = register("key.aero.sprint", GLFW.GLFW_KEY_V, category);
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientTickEvents.END_CLIENT_TICK.register(smp::tick);
        ClientTickEvents.END_CLIENT_TICK.register(new Donut()::tick);
        ClientTickEvents.END_CLIENT_TICK.register(new Combat()::tick);
        ClientTickEvents.END_CLIENT_TICK.register(new BaseFinder()::tick);
        HudElementRegistry.addLast(Identifier.of("aero", "hud"), Hud::render);
    }

    private static KeyBinding register(String id, int key, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(id, key, category));
    }

    public static void saveConfig() {
        config.save(CONFIG_FILE);
    }

    private void onTick(MinecraftClient client) {
        while (menuKey.wasPressed()) {
            if (client.currentScreen == null) client.setScreen(new ClickGuiScreen());
        }
        while (espKey.wasPressed()) { config.esp = !config.esp; saveConfig(); }
        while (fullbrightKey.wasPressed()) { config.fullbright = !config.fullbright; saveConfig(); }
        while (sprintKey.wasPressed()) { config.autoSprint = !config.autoSprint; saveConfig(); }

        ClientPlayerEntity player = client.player;
        if (player == null || !config.autoSprint) return;
        boolean fed = player.getHungerManager().getFoodLevel() > 6 || player.getAbilities().allowFlying;
        if (fed && client.options.forwardKey.isPressed() && !player.isSneaking()
                && !player.isUsingItem() && !player.horizontalCollision) {
            player.setSprinting(true);
        }
    }
}
