package de.godweapons;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Aim assist for Time Freeze and Lightning Spear. Client (outline) and server (hit) use the same rule. */
public final class Targeting {
    public static final double RANGE = 32;
    private static final double MAX_ANGLE = 25; // degrees away from the crosshair

    public static boolean valid(Player caster, Entity e) {
        if (!(e instanceof LivingEntity living) || e == caster || !living.isAlive() || e instanceof ArmorStand) return false;
        if (e instanceof Player p && (p.isSpectator() || p.isCreative() || !caster.canHarmPlayer(p))) return false;
        return !(e instanceof OwnableEntity pet && pet.getOwner() == caster);
    }

    /** The visible target closest to the crosshair, or null. Invisible entities are never picked. */
    public static LivingEntity find(Player p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        AABB area = p.getBoundingBox().inflate(RANGE);
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, area, t -> valid(p, t) && !t.isInvisible())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double distance = to.length();
            if (distance > RANGE) continue;
            // Looking directly at the hitbox always counts as angle 0.
            boolean direct = e.getBoundingBox().inflate(0.3).clip(eye, eye.add(look.scale(RANGE))).isPresent();
            double angle = direct ? 0 : Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, to.normalize().dot(look)))));
            double score = angle + distance * 0.15;
            if (angle <= MAX_ANGLE && score < bestScore && p.hasLineOfSight(e)) {
                best = e;
                bestScore = score;
            }
        }
        return best;
    }
}
