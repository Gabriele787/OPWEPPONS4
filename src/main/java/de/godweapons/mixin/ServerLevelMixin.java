package de.godweapons.mixin;

import de.godweapons.Abilities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Time Freeze: frozen non-player entities are not ticked. Nothing is written to their save data. */
@Mixin(ServerLevel.class)
public class ServerLevelMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void godweapons$freeze(Entity entity, CallbackInfo ci) {
        if (!(entity instanceof Player) && Abilities.isFrozen(entity)) ci.cancel();
    }
}
