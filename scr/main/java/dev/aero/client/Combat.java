package dev.aero.client;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

public final class Combat {
    // Uncalibrated starting values.
    private static final float AIM_FOV = 30f;
    private static final float AIM_STEP = 4f;
    private static final double AIM_RANGE = 4.5;
    private static final float LOG_HEALTH = 6f;

    private int slotBeforeAxe = -1;
    private int crystalDelay;

    public void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            slotBeforeAxe = -1;
            return;
        }
        if (slotBeforeAxe >= 0) {
            player.getInventory().setSelectedSlot(slotBeforeAxe);
            slotBeforeAxe = -1;
        }
        Config config = AeroClient.config;
        if (config.autoLog && player.getHealth() > 0 && player.getHealth() <= LOG_HEALTH
                && !player.getAbilities().creativeMode && client.getNetworkHandler() != null) {
            // Turn itself off so that rejoining at low health does not loop.
            config.autoLog = false;
            AeroClient.saveConfig();
            client.getNetworkHandler().getConnection().disconnect(Text.literal("Aero AutoLog"));
            return;
        }
        if (client.currentScreen != null || !client.isWindowFocused() || player.getHealth() <= 0) return;
        if (config.aimAssist && client.options.attackKey.isPressed()) aim(client, player);
        if (config.autoCrystal) crystal(client, player);
        if (config.triggerBot) trigger(client, player);
    }

    private void trigger(MinecraftClient client, ClientPlayerEntity player) {
        if (player.isUsingItem() || !(client.crosshairTarget instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof PlayerEntity target) || !target.isAlive()) return;
        if (target.isBlocking() && AeroClient.config.shieldBreaker) {
            for (int i = 0; i < 9; i++) {
                if (!(player.getInventory().getStack(i).getItem() instanceof AxeItem)) continue;
                slotBeforeAxe = player.getInventory().getSelectedSlot();
                player.getInventory().setSelectedSlot(i);
                attack(client, player, target);
                return;
            }
        }
        if (player.getAttackCooldownProgress(0.5f) >= 0.95f) attack(client, player, target);
    }

    private static void attack(MinecraftClient client, ClientPlayerEntity player, Entity target) {
        client.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
    }

    private void crystal(MinecraftClient client, ClientPlayerEntity player) {
        if (crystalDelay > 0) { crystalDelay--; return; }
        if (!client.options.useKey.isPressed() || !player.getMainHandStack().isOf(Items.END_CRYSTAL)) return;
        if (client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystalEntity) {
            attack(client, player, hit.getEntity());
            crystalDelay = 2;
        } else if (client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var state = client.world.getBlockState(hit.getBlockPos());
            if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) return;
            if (client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit).isAccepted()) {
                player.swingHand(Hand.MAIN_HAND);
                crystalDelay = 2;
            }
        }
    }

    private void aim(MinecraftClient client, ClientPlayerEntity player) {
        Vec3d eye = player.getEyePos();
        float bestAngle = AIM_FOV;
        float yawDelta = 0;
        float pitchDelta = 0;
        for (PlayerEntity target : client.world.getPlayers()) {
            if (target == player || !target.isAlive() || target.isSpectator() || target.isInvisible()) continue;
            if (player.distanceTo(target) > AIM_RANGE || !player.canSee(target)) continue;
            Vec3d point = target.getEyePos();
            double dx = point.x - eye.x;
            double dy = point.y - 0.4 - eye.y;
            double dz = point.z - eye.z;
            float yaw = AimMath.wrap(AimMath.yawTo(dx, dz) - player.getYaw());
            float pitch = AimMath.pitchTo(dx, dy, dz) - player.getPitch();
            float angle = (float) Math.hypot(yaw, pitch);
            if (angle < bestAngle) {
                bestAngle = angle;
                yawDelta = yaw;
                pitchDelta = pitch;
            }
        }
        player.setYaw(player.getYaw() + AimMath.step(yawDelta, AIM_STEP));
        player.setPitch(player.getPitch() + AimMath.step(pitchDelta, AIM_STEP));
    }
}
