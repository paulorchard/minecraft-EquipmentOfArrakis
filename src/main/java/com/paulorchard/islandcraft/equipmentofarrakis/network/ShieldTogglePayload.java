package com.paulorchard.islandcraft.equipmentofarrakis.network;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the shield key was pressed. It carries nothing; the server decides. */
public record ShieldTogglePayload() implements CustomPacketPayload {
    public static final ShieldTogglePayload INSTANCE = new ShieldTogglePayload();
    public static final Type<ShieldTogglePayload> TYPE = new Type<>(EquipmentOfArrakis.id("shield_toggle"));
    static final StreamCodec<ByteBuf, ShieldTogglePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<ShieldTogglePayload> type() {
        return TYPE;
    }
}
