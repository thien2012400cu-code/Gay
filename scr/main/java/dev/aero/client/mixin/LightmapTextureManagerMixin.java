package dev.aero.client.mixin;

import dev.aero.client.AeroClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightmapTextureManager.class)
public abstract class LightmapTextureManagerMixin {
    // Only the lightmap sees the boosted gamma; the saved option is untouched.
    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"))
    private Object aero$gamma(SimpleOption<?> option) {
        if (AeroClient.config.fullbright
                && option == MinecraftClient.getInstance().options.getGamma()) {
            return 16.0;
        }
        return option.getValue();
    }
}
