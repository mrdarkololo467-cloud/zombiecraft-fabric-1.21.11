package dev.zombiecraft;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sent by the client while the attack button fires a gun. */
public record FirePayload() implements CustomPacketPayload {
    public static final FirePayload INSTANCE = new FirePayload();
    public static final CustomPacketPayload.Type<FirePayload> TYPE = new CustomPacketPayload.Type<>(ZombieCraft.id("fire"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FirePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<FirePayload> type() {
        return TYPE;
    }
}
