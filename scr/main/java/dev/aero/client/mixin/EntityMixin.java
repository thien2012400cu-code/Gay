package dev.aero.client.mixin;

import dev.aero.client.Esp;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void aero$color(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        // The integrated server thread shares this class in single player.
        if (!self.getEntityWorld().isClient()) return;
        int color = Esp.colorFor(self);
        if (color >= 0) cir.setReturnValue(color);
    }
}
