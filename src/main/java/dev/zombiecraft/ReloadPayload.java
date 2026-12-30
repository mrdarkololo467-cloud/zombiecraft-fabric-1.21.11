package dev.zombiecraft;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells the client that a reload started, so it can play the animation. */
public record ReloadPayload(int ticks) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ReloadPayload> TYPE = new CustomPacketPayload.Type<>(ZombieCraft.id("reload"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ReloadPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(ReloadPayload::new, ReloadPayload::ticks).cast();

    @Override
    public CustomPacketPayload.Type<ReloadPayload> type() {
        return TYPE;
    }
}
