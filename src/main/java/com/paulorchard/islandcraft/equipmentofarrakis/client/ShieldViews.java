package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState;
import com.paulorchard.islandcraft.equipmentofarrakis.network.ShieldSignalPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** What to draw for each player's shield, as the server has told this client. */
public final class ShieldViews {
    private static final Map<UUID, ShieldState> VIEWS = new HashMap<>();

    private ShieldViews() {}

    static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterClientPayloadHandlersEvent event) ->
                event.register(ShieldSignalPayload.TYPE, (payload, context) -> receive(payload)));
        gameBus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> VIEWS.clear());
    }

    /** The player's shield, or null when the server has never said anything about one. */
    public static @Nullable ShieldState stateOf(UUID player) {
        return VIEWS.get(player);
    }

    private static void receive(ShieldSignalPayload payload) {
        VIEWS.computeIfAbsent(payload.player(), id -> new ShieldState()).apply(payload.signal(), Util.getMillis(),
                payload.ticks() * 50L, ClientConfig.hitMillis(), ClientConfig.breakMillis());
        var local = Minecraft.getInstance().player;
        EquipmentOfArrakis.LOGGER.info("ShieldFX client received {} for {}",
                payload.signal().name().toLowerCase(Locale.ROOT),
                local != null && local.getUUID().equals(payload.player()) ? "self" : payload.player());
    }
}
