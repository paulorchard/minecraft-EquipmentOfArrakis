package com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer;

import com.paulorchard.islandcraft.equipmentofarrakis.client.ClientConfig;
import com.paulorchard.islandcraft.equipmentofarrakis.client.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ShieldViews;
import com.paulorchard.islandcraft.equipmentofarrakis.client.worm.WormAttack;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShimmerLook;
import com.paulorchard.islandcraft.equipmentofarrakis.core.Strength;
import com.paulorchard.islandcraft.equipmentofarrakis.core.Sweep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * What the shimmer looks like this frame, for the player asked about. Items, bodies and arms all take it from here,
 * so they breathe, flash and sweep together.
 */
public final class ShieldShimmer {
    /** The shimmer of one player at this moment. Both colours are ARGB, strength included. */
    public record Frame(ShimmerLook look, int washColour, int stripeColour) {}

    /** True while a screen or the HUD is being laid out, where the player may be drawn as a picture. */
    private static boolean inGui;

    private ShieldShimmer() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        ShimmerTypes.register(modBus);
        // Lowest priority: a cancelled Pre is not seen, so its Post, which then never comes, is not waited for.
        gameBus.addListener(EventPriority.LOWEST, (RenderGuiEvent.Pre event) -> inGui = true);
        gameBus.addListener((RenderGuiEvent.Post event) -> inGui = false);
        gameBus.addListener(EventPriority.LOWEST, (ScreenEvent.Render.Pre event) -> inGui = true);
        gameBus.addListener((ScreenEvent.Render.Post event) -> inGui = false);
    }

    public static boolean inGui() {
        return inGui;
    }

    /** Null when this player shows nothing now: no shield, off, dropped, or unsafe to draw. */
    public static @Nullable Frame frame(UUID player) {
        ShieldState state = ShieldViews.stateOf(player);
        // In the death camera's view nothing of your own is drawn.
        if (state == null || !ShimmerTypes.safe() || WormAttack.deathView() && local(player)) return null;
        long now = Util.getMillis();
        ShimmerLook look = ShimmerLook.of(state.phase(now), state.elapsed(now), state.progress(now),
                ClientConfig.shimmer(OtherMods.irisShaderPack()))
                .scaled(Strength.factor(ClientConfig.effectStrength()));
        if (!look.visible()) return null;
        int wash = ARGB.srgbLerp(look.paleness(), ARGB.opaque(ClientConfig.colour()),
                ARGB.opaque(ClientConfig.flashColour()));
        return new Frame(look, ARGB.color(Math.round(255 * look.wash()), wash),
                ARGB.color(Math.round(255 * look.band()), ClientConfig.flashColour()));
    }

    private static boolean local(UUID player) {
        var local = Minecraft.getInstance().player;
        return local != null && local.getUUID().equals(player);
    }

    /** The even wash and the stripe, in that order. */
    public static List<ShimmerPass> passes(Frame frame, Sweep stripe, RenderType type) {
        return List.of(new ShimmerPass(type, Sweep.flat(), frame.washColour()),
                new ShimmerPass(type, stripe, frame.stripeColour()));
    }

    public static Sweep itemStripe() {
        return Sweep.item(ShimmerLook.sweepPhase(Util.getMillis(), ClientConfig.sweepMillis()),
                ClientConfig.stripeSpacing());
    }

    public static Sweep bodyStripe() {
        return Sweep.body(ShimmerLook.sweepPhase(Util.getMillis(), ClientConfig.bodySweepMillis()),
                ClientConfig.bodyStripeSpacing(), ClientConfig.bodyStripeUp());
    }
}
