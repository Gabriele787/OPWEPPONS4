package de.godweapons;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class Fx {
    public static final DustParticleOptions GOLD = new DustParticleOptions(0xFFC82E, 1.5F);
    public static final DustParticleOptions BLACK = new DustParticleOptions(0x0B0810, 1.8F);

    public static void sound(ServerLevel level, Vec3 p, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, p.x, p.y, p.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void burst(ServerLevel level, ParticleOptions type, Vec3 p, int count, double spread, double speed) {
        level.sendParticles(type, p.x, p.y, p.z, count, spread, spread, spread, speed);
    }

    public static void ring(ServerLevel level, ParticleOptions type, Vec3 c, double radius, double phase) {
        int points = (int) Math.max(12, radius * 8);
        for (int i = 0; i < points; i++) {
            double a = phase + Math.PI * 2 * i / points;
            level.sendParticles(type, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    /** Particle-only lightning: unlike a real bolt it can never touch blocks. */
    public static void bolt(ServerLevel level, Vec3 target) {
        Vec3 last = target.add(0, 14, 0);
        for (int i = 1; i <= 10; i++) {
            double jitter = i == 10 ? 0 : 1.6;
            Vec3 next = target.add((level.random.nextDouble() - 0.5) * jitter, 14 - i * 1.4,
                    (level.random.nextDouble() - 0.5) * jitter);
            Vec3 step = next.subtract(last);
            for (int j = 0; j < 8; j++) {
                Vec3 p = last.add(step.scale(j / 8.0));
                burst(level, GOLD, p, 2, 0.05, 0);
                burst(level, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, p, 1, 0.1, 0.05);
                if (j % 4 == 0) burst(level, BLACK, p, 1, 0.2, 0);
            }
            last = next;
        }
    }
}
