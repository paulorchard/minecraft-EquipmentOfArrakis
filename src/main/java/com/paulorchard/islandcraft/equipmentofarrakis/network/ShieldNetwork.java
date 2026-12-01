package com.paulorchard.islandcraft.equipmentofarrakis.network;

import com.paulorchard.islandcraft.equipmentofarrakis.server.ShieldServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ShieldNetwork {
    private ShieldNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        // Handlers run on the main thread. The client handler is registered in the client package.
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ShieldTogglePayload.TYPE, ShieldTogglePayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) ShieldServer.toggle(player);
        });
        registrar.playToClient(ShieldSignalPayload.TYPE, ShieldSignalPayload.CODEC);
    }
}
