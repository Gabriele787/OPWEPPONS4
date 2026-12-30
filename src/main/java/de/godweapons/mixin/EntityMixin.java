package de.godweapons.mixin;

import de.godweapons.Abilities;
import de.godweapons.Weapon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wind Resistance: wind charges of others cause no knockback while the spear is held. */
@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "ignoreExplosion", at = @At("HEAD"), cancellable = true)
    private void godweapons$wind(Explosion explosion, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof Player player) || !Abilities.holds(player, Weapon.SPEAR)) return;
        Entity direct = explosion.getDirectSourceEntity();
        if (direct == null || explosion.getIndirectSourceEntity() == player) return;
        if (direct.getType() == EntityType.WIND_CHARGE || direct.getType() == EntityType.BREEZE_WIND_CHARGE) {
            Abilities.windWard(player);
            cir.setReturnValue(true);
        }
    }
}
