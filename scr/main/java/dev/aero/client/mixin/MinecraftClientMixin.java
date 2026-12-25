package dev.aero.client.mixin;

import dev.aero.client.Esp;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void aero$outline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Esp.colorFor(entity) >= 0) cir.setReturnValue(true);
    }
}
