package com.paulorchard.islandcraft.equipmentofarrakis.api;

import com.paulorchard.islandcraft.equipmentofarrakis.client.body.BodyShimmer;
import net.minecraft.client.renderer.SubmitNodeCollector;

/**
 * Puts the local player's shield shimmer on arms that another mod draws. Client only; documented in
 * {@code docs/api.md}.
 */
public final class ShieldShimmerApi {
    private ShieldShimmerApi() {}

    /**
     * A collector to draw the local player's arms through, in place of {@code collector}. Everything is passed on to
     * {@code collector} unchanged; each model and model part drawn through it also gets the shimmer, so submit nothing
     * but the arms and what is worn on them.
     *
     * <p>Returns {@code collector} itself when there is nothing to add: no shield up, spectator, a screen being drawn,
     * a shader shadow pass, or a sandworm's death view. For an invisible player, model parts (the bare arm) get nothing
     * and whole models (armour) still shimmer.
     *
     * <p>The result holds this frame's look: get a new one every frame and do not keep it. The stripe travels along
     * +y of the space the submitted poses are in.
     */
    public static SubmitNodeCollector wrap(SubmitNodeCollector collector) {
        return BodyShimmer.wrapArms(collector, "api");
    }
}
