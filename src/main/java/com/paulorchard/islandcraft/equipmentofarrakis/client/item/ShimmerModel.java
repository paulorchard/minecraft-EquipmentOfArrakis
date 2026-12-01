package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.HeldItemGuard;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Wraps each item definition's model. It lets the model fill in the render state as usual and then, for an item a
 * shielded player is holding, adds one shimmer layer per layer the model made.
 */
record ShimmerModel(ItemModel model) implements ItemModel {
    /** A bundle resolves its selected item through here again; only the outermost call adds layers. */
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    @Override
    public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
            ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        int[] depth = DEPTH.get();
        int before = output.activeLayerCount;
        depth[0]++;
        try {
            model.update(output, item, resolver, displayContext, level, owner, seed);
        } finally {
            depth[0]--;
        }
        if (depth[0] != 0) return;
        UUID holder = ItemShimmer.holder(item, displayContext, owner);
        if (holder == null) return;
        int end = output.activeLayerCount;
        if (ItemShimmer.shimmers(item)) attach(output, before, end, item, displayContext, holder, owner != null);
        guard(output, before, end);
    }

    private static void attach(ItemStackRenderState output, int first, int end, ItemStack item,
            ItemDisplayContext context, UUID holder, boolean named) {
        String id = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
        for (int i = first; i < end; i++) {
            ItemStackRenderState.LayerRenderState source = output.layers[i];
            ShimmerRenderer.Part part = new ShimmerRenderer.Part(id, context, holder, named, List.copyOf(source.quads),
                    source.specialRenderer, source.argumentForSpecialRendering);
            ItemStackRenderState.LayerRenderState added = output.newLayer();
            added.setItemTransform(source.itemTransform);
            added.setLocalTransform(source.localTransform);
            added.setParticleMaterial(source.particleMaterial);
            added.setupSpecialModel(ShimmerRenderer.INSTANCE, part);
        }
        if (end > first) ItemShimmer.log("attached", id, context, named);
    }

    /** Marks the item's own special renderers, also for items that do not shimmer, so the body leaves them alone. */
    private static void guard(ItemStackRenderState output, int first, int end) {
        for (int i = first; i < end; i++) {
            ItemStackRenderState.LayerRenderState layer = output.layers[i];
            if (layer.specialRenderer != null) layer.specialRenderer = new HeldItemGuard(layer.specialRenderer);
        }
    }
}
