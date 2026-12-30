package de.godweapons.mixin;

import de.godweapons.client.ClientTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftGlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void godweapons$outline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity == ClientTarget.current) cir.setReturnValue(true);
    }
}
