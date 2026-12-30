package de.godweapons;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public final class Payloads {
    /** Client -> server. kind: 0 weapon, 1 sonic boom, 2 shield. The server validates everything else. */
    public record Activate(int kind) implements CustomPacketPayload {
        public static final Type<Activate> TYPE = new Type<>(GodWeapons.id("activate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Activate> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Activate::kind, Activate::new);
        @Override public Type<Activate> type() { return TYPE; }
    }

    /** Server -> client: remaining cooldown ticks per slot. */
    public record Cooldowns(List<Integer> ticks) implements CustomPacketPayload {
        public static final Type<Cooldowns> TYPE = new Type<>(GodWeapons.id("cooldowns"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cooldowns> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Cooldowns::ticks, Cooldowns::new);
        @Override public Type<Cooldowns> type() { return TYPE; }
    }

    public record DoubleJump() implements CustomPacketPayload {
        public static final Type<DoubleJump> TYPE = new Type<>(GodWeapons.id("double_jump"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DoubleJump> CODEC = StreamCodec.unit(new DoubleJump());
        @Override public Type<DoubleJump> type() { return TYPE; }
    }

    /** Server -> client: show the totem animation. */
    public record Totem() implements CustomPacketPayload {
        public static final Type<Totem> TYPE = new Type<>(GodWeapons.id("totem"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Totem> CODEC = StreamCodec.unit(new Totem());
        @Override public Type<Totem> type() { return TYPE; }
    }

    /** Server -> client: enables air steering. */
    public record Skyfall(int ticks) implements CustomPacketPayload {
        public static final Type<Skyfall> TYPE = new Type<>(GodWeapons.id("skyfall"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Skyfall> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Skyfall::ticks, Skyfall::new);
        @Override public Type<Skyfall> type() { return TYPE; }
    }
}
