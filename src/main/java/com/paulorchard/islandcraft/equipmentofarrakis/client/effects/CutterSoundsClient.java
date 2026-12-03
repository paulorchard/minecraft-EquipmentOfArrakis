package com.paulorchard.islandcraft.equipmentofarrakis.client.effects;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.BeamRender;
import com.paulorchard.islandcraft.equipmentofarrakis.client.CutterTuningLoader;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterSounds;
import com.paulorchard.islandcraft.equipmentofarrakis.core.SoundSchedule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Cutter Ray's firing sound: the layers of {@code sounds.layers} in the tuning file, played on every client for
 * every player whose beam this client draws (the same rule as the beam and the particles), so nothing crosses the
 * network and everyone near hears each ray once. Positional sounds, source PLAYERS, at the beam's end: the hit point,
 * or the far end in the air. One-shots ("every", "chance") are {@link SimpleSoundInstance}s placed where they start
 * and left to finish; a loop is a {@link LoopSound} that follows the beam's end, and when it ends the next tick starts
 * a fresh one (a fresh variant). Which layers play when is {@link SoundSchedule}.
 */
public final class CutterSoundsClient {
    private static final Map<UUID, State> STATES = new HashMap<>();
    /** Unknown event ids already logged. */
    private static final Set<String> WARNED = new HashSet<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static @Nullable ClientLevel lastLevel;
    private static int debugClock;

    private static final class State {
        CutterSounds sounds;
        SoundSchedule schedule;
        /** Where this player's beam ends now; the loops follow it. */
        V3 point = new V3(0, 0, 0);
        final Map<Integer, LoopSound> loops = new HashMap<>();
        /** Every sound this ray started that may still be playing, for the count. */
        final List<SoundInstance> playing = new ArrayList<>();

        State(CutterSounds sounds) {
            this.sounds = sounds;
            this.schedule = new SoundSchedule(sounds);
        }
    }

    private CutterSoundsClient() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(CutterSoundsClient::tick);
    }

    /** How many of this player's ray sounds are playing now. */
    public static int playing(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0 : state.playing.size();
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != lastLevel) {
            STATES.values().forEach(CutterSoundsClient::stopAll);
            STATES.clear();
            lastLevel = level;
        }
        if (level == null || minecraft.isPaused()) return;
        SoundManager manager = minecraft.getSoundManager();
        STATES.entrySet().removeIf(e -> {
            if (level.getPlayerByUUID(e.getKey()) != null) return false;
            stopAll(e.getValue());
            return true;
        });
        CutterSounds sounds = CutterTuningLoader.get().sounds();
        for (AbstractClientPlayer player : level.players()) {
            boolean on = BeamRender.firing(player);
            State state = STATES.get(player.getUUID());
            if (state == null) {
                if (!on) continue;
                state = new State(sounds);
                STATES.put(player.getUUID(), state);
            }
            if (state.sounds != sounds) {
                // F3 + T: the new layers from the next tick; the old loops stop.
                stopAll(state);
                state.sounds = sounds;
                state.schedule = new SoundSchedule(sounds);
            }
            state.playing.removeIf(sound -> !manager.isActive(sound));
            State s = state;
            if (on) {
                BeamRender.Aim aim = BeamRender.aim(player, 1);
                state.point = aim.far();
                SoundSchedule.Step step = state.schedule.tick(aim.hitBlock(), i -> looping(manager, s, i),
                        RANDOM::nextDouble);
                for (int layer : step.stopLoops()) fade(state, layer);
                for (SoundSchedule.Play play : step.plays()) start(manager, state, play);
            } else if (state.schedule.firing()) {
                List<Integer> stops = state.schedule.stop(i -> looping(manager, s, i));
                for (int layer : stops) fade(state, layer);
                if (BeamRender.debug()) {
                    EquipmentOfArrakis.LOGGER.info("CutterRay sounds stopped for {}: {} loop(s) fading, {} still playing",
                            player.getPlainTextName(), stops.size(), state.playing.size());
                }
            }
            if (!on && state.playing.isEmpty()) STATES.remove(player.getUUID());
        }
        if (BeamRender.debug() && ++debugClock % 20 == 0) {
            for (AbstractClientPlayer player : level.players()) {
                State state = STATES.get(player.getUUID());
                if (state != null) {
                    EquipmentOfArrakis.LOGGER.info("CutterRay sounds playing for {}: {}", player.getPlainTextName(),
                            state.playing.size());
                }
            }
        }
    }

    private static boolean looping(SoundManager manager, State state, int layer) {
        LoopSound loop = state.loops.get(layer);
        return loop != null && !loop.fading && !loop.isStopped() && manager.isActive(loop);
    }

    private static void start(SoundManager manager, State state, SoundSchedule.Play play) {
        CutterSounds.Layer layer = state.sounds.layers().get(play.layer());
        SoundEvent event = resolve(manager, layer.event());
        if (event == null) return;
        V3 at = state.point;
        SoundInstance sound;
        if (layer.mode() == CutterSounds.Mode.LOOP) {
            LoopSound loop = new LoopSound(event, (float) layer.volume(), (float) play.pitch(), state);
            state.loops.put(play.layer(), loop);
            sound = loop;
        } else {
            sound = new SimpleSoundInstance(event, SoundSource.PLAYERS, (float) layer.volume(), (float) play.pitch(),
                    RandomSource.create(RANDOM.nextLong()), at.x(), at.y(), at.z());
        }
        manager.play(sound);
        state.playing.add(sound);
    }

    private static void fade(State state, int layer) {
        LoopSound loop = state.loops.remove(layer);
        if (loop != null) loop.fadeOut();
    }

    private static void stopAll(State state) {
        state.loops.values().forEach(LoopSound::fadeOut);
        state.loops.clear();
    }

    /** The event for an id, or null (logged once) when the game has no such sound. */
    private static @Nullable SoundEvent resolve(SoundManager manager, String id) {
        Identifier location = Identifier.tryParse(id);
        if (location == null || manager.getSoundEvent(location) == null) {
            if (WARNED.add(id)) {
                EquipmentOfArrakis.LOGGER.warn("CutterRay sound layer: unknown sound event {}, skipped", id);
            }
            return null;
        }
        return SoundEvent.createVariableRangeEvent(location);
    }

    /**
     * One play of a loop layer: follows the beam's end while it plays; stopped with a short fade (3 ticks). It does not
     * repeat itself: when it ends, the schedule starts a new one, so that each round is a fresh variant.
     */
    static final class LoopSound extends AbstractTickableSoundInstance {
        private static final int FADE_TICKS = 3;
        private final State owner;
        private boolean fading;
        private float fadeStep;

        LoopSound(SoundEvent event, float volume, float pitch, State owner) {
            super(event, SoundSource.PLAYERS, RandomSource.create(RANDOM.nextLong()));
            this.owner = owner;
            this.volume = volume;
            this.pitch = pitch;
            this.looping = false;
            this.delay = 0;
            follow();
        }

        private void follow() {
            x = owner.point.x();
            y = owner.point.y();
            z = owner.point.z();
        }

        void fadeOut() {
            if (fading) return;
            fading = true;
            fadeStep = volume / FADE_TICKS;
        }

        @Override
        public void tick() {
            if (fading) {
                volume -= fadeStep;
                if (volume <= 0.001F) stop();
                return;
            }
            follow();
        }
    }
}
