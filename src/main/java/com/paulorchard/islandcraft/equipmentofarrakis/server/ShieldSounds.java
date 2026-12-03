package com.paulorchard.islandcraft.equipmentofarrakis.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** The shield sounds, all vanilla placeholders. Swap them here. Played by the server, so others hear them. */
final class ShieldSounds {
    private record Sound(SoundEvent event, float volume, float pitch) {
        void play(ServerPlayer player) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS,
                    volume, pitch);
        }
    }

    private static final Sound ON = new Sound(SoundEvents.BEACON_ACTIVATE, 0.6F, 1.7F);
    private static final Sound OFF = new Sound(SoundEvents.BEACON_DEACTIVATE, 0.6F, 1.7F);
    /** The respawn anchor running dry (a holder in 26.1.2, so its value). */
    private static final Sound SHATTER = new Sound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.0F, 1.0F);
    private static final Sound HIT = new Sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 1.5F);

    private ShieldSounds() {}

    static void on(ServerPlayer player) {
        ON.play(player);
    }

    static void off(ServerPlayer player) {
        OFF.play(player);
    }

    static void hit(ServerPlayer player) {
        HIT.play(player);
    }

    static void shatter(ServerPlayer player) {
        SHATTER.play(player);
    }
}
