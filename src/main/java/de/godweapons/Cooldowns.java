package de.godweapons;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/** Server-side cooldowns per player, saved in the world folder so relogging cannot reset them. */
public final class Cooldowns {
    public static final int SONIC = 4;
    public static final int SHIELD = 5;
    public static final int SLOTS = 6;
    private static final Map<UUID, long[]> END = new HashMap<>();

    public static int remaining(MinecraftServer server, UUID player, int slot) {
        long[] ends = END.get(player);
        if (ends == null) return 0;
        return (int) Math.max(0, ends[slot] - server.overworld().getGameTime());
    }

    public static void start(MinecraftServer server, UUID player, int slot, int ticks) {
        END.computeIfAbsent(player, k -> new long[SLOTS])[slot] =
                server.overworld().getGameTime() + ticks;
        save(server);
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("godweapons_cooldowns.properties");
    }

    public static void load(MinecraftServer server) {
        END.clear();
        if (!Files.exists(file(server))) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file(server))) {
            p.load(r);
            for (String key : p.stringPropertyNames()) {
                String[] parts = p.getProperty(key).split(",");
                long[] ends = new long[SLOTS];
                for (int i = 0; i < ends.length && i < parts.length; i++) ends[i] = Long.parseLong(parts[i]);
                END.put(UUID.fromString(key), ends);
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[godweapons] Could not load cooldowns: " + e);
        }
    }

    public static void save(MinecraftServer server) {
        Properties p = new Properties();
        END.forEach((id, e) -> p.setProperty(id.toString(),
                Arrays.stream(e).mapToObj(Long::toString).collect(Collectors.joining(","))));
        try (Writer w = Files.newBufferedWriter(file(server))) {
            p.store(w, "God Weapons cooldowns");
        } catch (IOException e) {
            System.err.println("[godweapons] Could not save cooldowns: " + e);
        }
    }
}
