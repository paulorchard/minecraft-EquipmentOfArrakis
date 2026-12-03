package com.paulorchard.islandcraft.equipmentofarrakis.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.server.level.BlockDestructionProgress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read-only use: the crack stages the client is drawing, by breaker id. The Cutter Ray's heat glow reads the stage the
 * server sent for the firing player's id, so the client needs no signal of its own.
 */
@Mixin(LevelRenderer.class)
public interface LevelRendererAccess {
    @Accessor("destroyingBlocks")
    Int2ObjectMap<BlockDestructionProgress> islandcraft$destroyingBlocks();
}
