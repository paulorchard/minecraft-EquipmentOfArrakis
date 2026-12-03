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
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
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
 * block the beam was on is gone. And, while the server is mining that block (the game's own crack stage for that
 * player is on it), what a pickaxe makes: the block's own hit sound every 4 ticks and its hit crumbs on the struck face.
 * Nothing comes from the server for any of it but the crack stage.
 */
public final class CutterEffectsClient {
    /** Live particles per player, at most. */
    public static final int CAP = 200;
    /** Trail dots are the most numerous; they stop here, so that sparks, drips and the burst always have room. */
    public static final int TRAIL_CAP = 160;
    /** How far drips and sparks start off the face, in blocks. */
    private static final double LIFT = 0.03;
    /** The game plays a mining hit sound every this many ticks of mining. */
    private static final int HIT_SOUND_EVERY = 4;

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
        /** The block being mined and for how many ticks: the hit sound's count, as the game's destroy ticks. */
        @Nullable BlockPos mining;
        int miningTicks;
        /** The crack stage on the block the beam is on, -1 for none. */
        int crack = -1;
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

    /** The crack stage on the block this player's beam is on, 0 to 9, or -1 (for the debug line). */
    public static int crackStage(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null ? -1 : state.crack;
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
                state.crack = crackStage(minecraft, player, block);
                if (state.crack >= 0) {
                    pickaxe(minecraft, level, player, state, block, aim.far(), n);
                } else {
                    state.mining = null;
                }
            } else {
                state.sparks.reset();
                state.drips.reset();
                state.mining = null;
                state.crack = -1;
            }
        }
    }

    /**
     * One tick of what a pickaxe makes on the block being mined, as the game does it for its own miner
     * ({@code MultiPlayerGameMode.continueDestroyBlock} and {@code Minecraft.continueAttack}): the block's hit sound on
     * every 4th tick of mining, at its centre, at (volume + 1) / 8 and pitch × 0.5, source BLOCKS; and its hit crumbs
     * on the struck face, each tick. Every client makes them for every miner, so all hear and see them once.
     */
    private static void pickaxe(Minecraft minecraft, ClientLevel level, Player player, State state, BlockPos block, V3 hit,
            V3 normal) {
        if (!block.equals(state.mining)) {
            state.mining = block;
            state.miningTicks = 0;
        }
        BlockState blockState = level.getBlockState(block);
        if (blockState.isAir()) return;
        Direction face = Direction.getApproximateNearest(normal.x(), normal.y(), normal.z());
        if (state.miningTicks % HIT_SOUND_EVERY == 0 && !IClientBlockExtensions.of(blockState)
                .playHitSound(blockState, level, block, face, minecraft.getSoundManager())) {
            SoundType sound = blockState.getSoundType(level, block, player);
            minecraft.getSoundManager().play(new SimpleSoundInstance(sound.getHitSound(), SoundSource.BLOCKS,
                    (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F, SoundInstance.createUnseededRandom(), block));
        }
        state.miningTicks++;
        level.addBreakingBlockEffect(block, face, new BlockHitResult(new Vec3(hit.x(), hit.y(), hit.z()), face, block, false));
    }

    /** The game's crack stage for this player's id on that block, 0 to 9; -1 when it is not cracking there. */
    private static int crackStage(Minecraft minecraft, Player player, BlockPos block) {
        BlockDestructionProgress crack = ((LevelRendererAccess) minecraft.levelRenderer).islandcraft$destroyingBlocks()
                .get(player.getId());
        if (crack == null || !crack.getPos().equals(block)) return -1;
        return crack.getProgress();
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
