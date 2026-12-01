package com.paulorchard.islandcraft.equipmentofarrakis.network;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldSignal;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

/**
 * Server to client: what to draw for the shield of one player. Sent to that player and everyone tracking them.
 *
 * @param ticks how long a drop lasts; 0 for the other signals
 */
public record ShieldSignalPayload(UUID player, ShieldSignal signal, int ticks) implements CustomPacketPayload {
    public static final Type<ShieldSignalPayload> TYPE = new Type<>(EquipmentOfArrakis.id("shield_signal"));
    static final StreamCodec<ByteBuf, ShieldSignalPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ShieldSignalPayload::player,
            ByteBufCodecs.idMapper(i -> ShieldSignal.values()[i], ShieldSignal::ordinal), ShieldSignalPayload::signal,
            ByteBufCodecs.VAR_INT, ShieldSignalPayload::ticks,
            ShieldSignalPayload::new);

    @Override
    public Type<ShieldSignalPayload> type() {
        return TYPE;
    }
}
