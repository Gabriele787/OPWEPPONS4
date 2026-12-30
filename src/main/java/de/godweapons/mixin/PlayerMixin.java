package de.godweapons.mixin;

import de.godweapons.Gear;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** God Leggings: cobwebs do not slow the wearer. Runs on client and server. */
@Mixin(Player.class)
public class PlayerMixin {
    @Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
    private void godweapons$noCobweb(BlockState state, Vec3 motion, CallbackInfo ci) {
        if (state.is(Blocks.COBWEB) && Gear.wears((Player) (Object) this, EquipmentSlot.LEGS, Gear.LEGGINGS)) {
            ci.cancel();
        }
    }
}
