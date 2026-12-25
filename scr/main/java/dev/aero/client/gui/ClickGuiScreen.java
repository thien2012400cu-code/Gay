package dev.aero.client.gui;

import dev.aero.client.AeroClient;
import dev.aero.client.Config;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class ClickGuiScreen extends Screen {
    private static final int WIDTH = 100;
    private static final int ROW = 22;
    private int row;

    public ClickGuiScreen() {
        super(Text.literal("Aero Client"));
    }

    @Override
    protected void init() {
        Config config = AeroClient.config;
        row = 0;
        toggle("ESP", () -> config.esp, () -> config.esp = !config.esp);
        toggle("ESP: players", () -> config.espPlayers, () -> config.espPlayers = !config.espPlayers);
        toggle("ESP: hostile", () -> config.espHostile, () -> config.espHostile = !config.espHostile);
        toggle("ESP: passive", () -> config.espPassive, () -> config.espPassive = !config.espPassive);
        toggle("ESP: items", () -> config.espItems, () -> config.espItems = !config.espItems);
        toggle("Fullbright", () -> config.fullbright, () -> config.fullbright = !config.fullbright);
        toggle("Auto Sprint", () -> config.autoSprint, () -> config.autoSprint = !config.autoSprint);
        toggle("Storage ESP", () -> config.storageEsp, () -> config.storageEsp = !config.storageEsp);
        toggle("Auto Totem", () -> config.autoTotem, () -> config.autoTotem = !config.autoTotem);
        toggle("Auto Tool", () -> config.autoTool, () -> config.autoTool = !config.autoTool);
        toggle("Auto Eat", () -> config.autoEat, () -> config.autoEat = !config.autoEat);
        toggle("SMP HUD", () -> config.hud, () -> config.hud = !config.hud);
        toggle("Spawner ESP", () -> config.spawnerEsp, () -> config.spawnerEsp = !config.spawnerEsp);
        toggle("Sus Chunks", () -> config.susChunks, () -> config.susChunks = !config.susChunks);
        toggle("Tracers", () -> config.tracers, () -> config.tracers = !config.tracers);
        toggle("Player Alarm", () -> config.playerAlarm, () -> config.playerAlarm = !config.playerAlarm);
        toggle("Trigger Bot", () -> config.triggerBot, () -> config.triggerBot = !config.triggerBot);
        toggle("Shield Breaker", () -> config.shieldBreaker, () -> config.shieldBreaker = !config.shieldBreaker);
        toggle("Aim Assist", () -> config.aimAssist, () -> config.aimAssist = !config.aimAssist);
        toggle("Auto Crystal", () -> config.autoCrystal, () -> config.autoCrystal = !config.autoCrystal);
        toggle("Auto Log", () -> config.autoLog, () -> config.autoLog = !config.autoLog);
        toggle("Stash Finder", () -> config.stashFinder, () -> config.stashFinder = !config.stashFinder);
        toggle("Logout Spots", () -> config.logoutSpots, () -> config.logoutSpots = !config.logoutSpots);
    }

    private void toggle(String name, BooleanSupplier state, Runnable flip) {
        addDrawableChild(ButtonWidget.builder(label(name, state), button -> {
            flip.run();
            button.setMessage(label(name, state));
            AeroClient.saveConfig();
        }).dimensions(width / 2 - WIDTH * 3 / 2 - 4 + (row % 3) * (WIDTH + 4), 30 + row / 3 * ROW, WIDTH, 20).build());
        row++;
    }

    private static Text label(String name, BooleanSupplier state) {
        return Text.literal(name + (state.getAsBoolean() ? ": ON" : ": OFF"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
