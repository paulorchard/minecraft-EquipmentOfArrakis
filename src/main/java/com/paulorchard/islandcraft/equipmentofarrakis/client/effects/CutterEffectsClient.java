package com.paulorchard.islandcraft.equipmentofarrakis.client.effects;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentParticles;
import com.paulorchard.islandcraft.equipmentofarrakis.client.BeamRender;
import com.paulorchard.islandcraft.equipmentofarrakis.client.CutterTuningLoader;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterEffects;
import com.paulorchard.islandcraft.equipmentofarrakis.core.EffectMotion;
import com.paulorchard.islandcraft.equipmentofarrakis.core.SpawnCounter;
import com.paulorchard.islandcraft.equipmentofarrakis.mixin.LevelRendererAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The effects where a beam meets a block, made on every client for every player whose beam this client draws hitting
 * a block, from the same hit point the beam ends at: sparks each tick, molten drips at their rate, and a burst when the
 * block the beam was on is gone. Also the break progress for the heat glow, read from the game's own crack stage for
 * that player. Nothing comes from the server for any of it.
 */
public final class CutterEffectsClient {
    /** Live particles per player, at most. */
    public static final int CAP = 200;
    /** Trail dots are the most numerous; they stop here, so that sparks, drips and the burst always have room. */
    public static final int TRAIL_CAP = 160;
    /** How far drips and sparks start off the face, in blocks. */
    private static final double LIFT = 0.03;
    /** The heat glow follows the crack stage this much of the way each tick, so that it grows smoothly. */
    private static final double HEAT_EASE = 0.35;

    private static @Nullable SpriteSet sparkSprites;
    private static @Nullable SpriteSet moltenSprites;
    private static final Map<UUID, State> STATES = new HashMap<>();
    private static @Nullable ClientLevel lastLevel;
    private static final RandomSource RANDOM = RandomSource.create();

    private static final class State {
        final CutterParticle.Owner owner = new CutterParticle.Owner();
        final SpawnCounter sparks = new SpawnCounter();
        final SpawnCounter drips = new SpawnCounter();
        @Nullable BlockPos lastBlock;
        @Nullable BlockState lastState;
        @Nullable V3 lastHit;
        @Nullable V3 lastNormal;
        double heat;
        double heatBefore;
    }

    private CutterEffectsClient() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(CutterEffectsClient::providers);
        gameBus.addListener(CutterEffectsClient::tick);
    }

    /** The two types, with the vanilla sprites their files name; made by hand (/particle) they are one loose spark or bit. */
    private static void providers(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(EquipmentParticles.CUTTER_SPARK.get(), sprites -> {
            sparkSprites = sprites;
            return (options, level, x, y, z, xa, ya, za, random) -> spark(level, new V3(x, y, z), new V3(0, 1, 0),
                    CutterTuningLoader.effects().sparks(), EffectMotion.BURST_SPEED, 42, new CutterParticle.Owner());
        });
        event.registerSpriteSet(EquipmentParticles.CUTTER_MOLTEN.get(), sprites -> {
            moltenSprites = sprites;
            return (options, level, x, y, z, xa, ya, za, random) -> {
                CutterEffects.Drips d = CutterTuningLoader.effects().drips();
                return MoltenParticle.bit(level, new V3(x, y, z), new V3(0, 1, 0), new V3(xa, ya, za),
                        size(d), d, sprite(moltenSprites), new CutterParticle.Owner(), owner -> true);
            };
        });
    }

    private static TextureAtlasSprite sprite(@Nullable SpriteSet set) {
        return set.get(RANDOM);
    }

    /**
     * How near the block this player's beam is on is to breaking, 0 to 1, from the game's crack stage for that player,
     * eased between ticks. 0 when nothing is being cut.
     */
    public static double heat(Player player, float partial) {
        State state = STATES.get(player.getUUID());
        if (state == null) return 0;
        return state.heatBefore + (state.heat - state.heatBefore) * partial;
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != lastLevel) {
            // A new level clears the particle engine without telling the particles.
            STATES.clear();
            lastLevel = level;
        }
        if (level == null || minecraft.isPaused() || sparkSprites == null || moltenSprites == null) return;
        STATES.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
        CutterEffects effects = CutterTuningLoader.effects();
        for (AbstractClientPlayer player : level.players()) {
            State state = STATES.get(player.getUUID());
            boolean on = BeamRender.firing(player);
            if (state == null) {
                if (!on) continue;
                state = new State();
                STATES.put(player.getUUID(), state);
            }
            // The block the beam was on last tick is gone: it broke.
            if (state.lastBlock != null && state.lastState != null && !state.lastState.isAir()
                    && level.getBlockState(state.lastBlock).isAir()) {
                burst(level, state, effects);
            }
            state.lastBlock = null;
            state.lastState = null;
            BeamRender.Aim aim = on ? BeamRender.aim(player, 1) : null;
            BlockPos block = null;
            if (aim != null && aim.hitBlock()) {
                V3 n = aim.normal();
                V3 inside = aim.far().sub(n.mul(1e-3));
                block = BlockPos.containing(inside.x(), inside.y(), inside.z());
                state.lastBlock = block;
                state.lastState = level.getBlockState(block);
                state.lastHit = aim.far();
                state.lastNormal = n;
                cut(level, state, block, aim.far(), n, effects);
            } else {
                state.sparks.reset();
                state.drips.reset();
            }
            state.heatBefore = state.heat;
            state.heat += (crackProgress(minecraft, player, block) - state.heat) * HEAT_EASE;
            if (block == null && state.heat < 1e-3) state.heat = 0;
        }
    }

    /** The game's crack stage for this player's id on that block, as 0 to 1; 0 when it is not cracking there. */
    private static double crackProgress(Minecraft minecraft, Player player, @Nullable BlockPos block) {
        if (block == null) return 0;
        BlockDestructionProgress crack = ((LevelRendererAccess) minecraft.levelRenderer).islandcraft$destroyingBlocks()
                .get(player.getId());
        if (crack == null || !crack.getPos().equals(block)) return 0;
        return Math.min(1, (crack.getProgress() + 1) / 10.0);
    }

    /** One tick of cutting: sparks, and drips at their rate. */
    private static void cut(ClientLevel level, State state, BlockPos block, V3 hit, V3 normal, CutterEffects effects) {
        CutterEffects.Sparks s = effects.sparks();
        V3 at = hit.add(normal.mul(LIFT));
        int sparks = state.sparks.take(s.perTick(), 1);
        for (int i = 0; i < sparks && room(state.owner); i++) {
            add(spark(level, at, normal, s, 1, s.coneDeg(), state.owner));
        }
        CutterEffects.Drips d = effects.drips();
        int drips = state.drips.take(d.perSecond(), CutterParticle.DT);
        for (int i = 0; i < drips && room(state.owner); i++) {
            V3 p = EffectMotion.onFace(at, normal, RANDOM.nextDouble(), RANDOM.nextDouble());
            double hang = d.hangS() * (0.6 + 0.8 * RANDOM.nextDouble());
            add(MoltenParticle.drip(level, p, block, normal, size(d), hang, d, sprite(moltenSprites), state.owner,
                    owner -> owner.live < TRAIL_CAP));
        }
    }

    /** The block broke: sparks in a wide cone and molten bits flung out. Drips still on it fall by themselves. */
    private static void burst(ClientLevel level, State state, CutterEffects effects) {
        if (state.lastHit == null || state.lastNormal == null) return;
        V3 at = state.lastHit.add(state.lastNormal.mul(LIFT));
        CutterEffects.Sparks s = effects.sparks();
        for (int i = 0; i < effects.burst().sparks() && room(state.owner); i++) {
            add(spark(level, at, state.lastNormal, s, EffectMotion.BURST_SPEED, EffectMotion.BURST_CONE_DEG,
                    state.owner));
        }
        CutterEffects.Drips d = effects.drips();
        for (int i = 0; i < effects.burst().moltenBits() && room(state.owner); i++) {
            V3 v = EffectMotion.moltenBit(state.lastNormal, RANDOM.nextDouble(), RANDOM.nextDouble(),
                    RANDOM.nextDouble());
            add(MoltenParticle.bit(level, at, state.lastNormal, v, size(d), d, sprite(moltenSprites), state.owner,
                    CutterEffectsClient::room));
        }
    }

    private static SparkParticle spark(ClientLevel level, V3 at, V3 normal, CutterEffects.Sparks s, double faster,
            double coneDeg, CutterParticle.Owner owner) {
        V3 v = EffectMotion.spark(normal, coneDeg, s.speed() * faster, s.speedSpread(), RANDOM.nextDouble(),
                RANDOM.nextDouble(), RANDOM.nextDouble());
        double life = s.lifeS() * (0.7 + 0.6 * RANDOM.nextDouble());
        return new SparkParticle(level, at, v, life, s, sprite(sparkSprites), owner);
    }

    private static double size(CutterEffects.Drips d) {
        return d.sizePx() / 16 * (0.7 + 0.6 * RANDOM.nextDouble());
    }

    private static boolean room(CutterParticle.Owner owner) {
        return owner.live < CAP;
    }

    private static void add(CutterParticle particle) {
        Minecraft.getInstance().particleEngine.add(particle);
    }

    /** For the debug line: how many particles this player's ray has alive. */
    public static int live(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0 : state.owner.live;
    }
}
