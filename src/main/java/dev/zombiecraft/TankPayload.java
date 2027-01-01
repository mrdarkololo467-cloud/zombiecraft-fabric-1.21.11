package dev.zombiecraft;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A tank order from a rider: fire, or move to the next seat. */
public record TankPayload(boolean change) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TankPayload> TYPE = new CustomPacketPayload.Type<>(ZombieCraft.id("tank"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TankPayload> CODEC =
            ByteBufCodecs.BOOL.map(TankPayload::new, TankPayload::change).cast();

    @Override
    public CustomPacketPayload.Type<TankPayload> type() {
        return TYPE;
    }
}
