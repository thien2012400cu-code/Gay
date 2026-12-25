package dev.aero.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class Hud {
    private Hud() {}

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (!AeroClient.config.hud || player == null || client.world == null || client.options.hudHidden) return;

        List<String> lines = new ArrayList<>();
        int x = (int) Math.floor(player.getX());
        int y = (int) Math.floor(player.getY());
        int z = (int) Math.floor(player.getZ());
        lines.add("XYZ " + x + " " + y + " " + z);
        if (client.world.getRegistryKey() == World.NETHER) {
            lines.add("Overworld " + x * 8 + " " + z * 8);
        } else if (client.world.getRegistryKey() == World.OVERWORLD) {
            lines.add("Nether " + Math.floorDiv(x, 8) + " " + Math.floorDiv(z, 8));
        }
        if (Smp.deathPos != null) {
            lines.add("Death " + Smp.deathPos.getX() + " " + Smp.deathPos.getY() + " "
                    + Smp.deathPos.getZ() + " (" + Smp.deathDimension + ")");
        }
        for (EquipmentSlot slot : new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isDamageable()) continue;
            int left = stack.getMaxDamage() - stack.getDamage();
            if (left * 10 < stack.getMaxDamage()) lines.add("LOW " + slot.getName() + ": " + left);
        }
        client.world.getPlayers().stream()
                .filter(other -> other != player)
                .sorted(Comparator.comparingDouble(player::squaredDistanceTo))
                .limit(5)
                .forEach(other -> lines.add(other.getName().getString() + " "
                        + Math.round(player.distanceTo(other)) + "m"));

        int row = 4;
        for (String line : lines) {
            context.drawTextWithShadow(client.textRenderer, line, 4, row, 0xFFFFFFFF);
            row += 10;
        }
    }
}
