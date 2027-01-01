package dev.zombiecraft;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells players to show someone doing a sword technique. */
public record SkillPayload(int entity, int art) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SkillPayload> TYPE = new CustomPacketPayload.Type<>(ZombieCraft.id("skill"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SkillPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SkillPayload::entity, ByteBufCodecs.VAR_INT, SkillPayload::art, SkillPayload::new);

    @Override
    public CustomPacketPayload.Type<SkillPayload> type() {
        return TYPE;
    }
}
