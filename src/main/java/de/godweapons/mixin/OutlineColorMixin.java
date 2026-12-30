package de.godweapons.mixin;

import de.godweapons.client.ClientTarget;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class OutlineColorMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void godweapons$gold(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == ClientTarget.current) cir.setReturnValue(0xFFC82E);
    }
}
