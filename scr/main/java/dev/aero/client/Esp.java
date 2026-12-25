package dev.aero.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class Esp {
    private static final int NONE = -1;

    private Esp() {}

    /** RGB outline colour, or -1 when the entity is not an ESP target. */
    public static int colorFor(Entity entity) {
        Config config = AeroClient.config;
        if (!config.esp || entity == MinecraftClient.getInstance().player) return NONE;
        if (entity instanceof PlayerEntity) return config.espPlayers ? 0xFF5555 : NONE;
        if (entity instanceof Monster) return config.espHostile ? 0xFFAA00 : NONE;
        if (entity instanceof PassiveEntity) return config.espPassive ? 0x55FF55 : NONE;
        if (entity instanceof ItemEntity) return config.espItems ? 0x55FFFF : NONE;
        return NONE;
    }
}
