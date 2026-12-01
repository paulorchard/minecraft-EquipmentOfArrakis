package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.GlowMotion;
import com.paulorchard.islandcraft.equipmentofarrakis.core.GlowShape;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The amber glow around the hotbar. It is registered <em>below</em> the hotbar layer, so everything vanilla
 * draws (icons, counts, durability, the selection frame, XP, health, food, armour) is drawn over it.
 */
final class ShieldHud {
    private record Key(GlowShape.Offhand offhand, int thickness) {}

    private static final Map<Key, List<GlowShape.Cell>> SHAPES = new HashMap<>();
    /** Extra reach while a flash is at its strongest. */
    private static final int FLASH_REACH = 3;

    private ShieldHud() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerBelow(
                VanillaGuiLayers.HOTBAR, EquipmentOfArrakis.id("shield_glow"), ShieldHud::render));
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.gameMode == null
                || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }
        long now = Util.getMillis();
        ShieldState state = ShieldViews.stateOf(player.getUUID());
        if (state == null) return;
        ShieldState.Phase phase = state.phase(now);
        if (phase == ShieldState.Phase.OFF || phase == ShieldState.Phase.DROPPED) return;

        GlowShape.Offhand offhand = player.getOffhandItem().isEmpty() ? GlowShape.Offhand.NONE
                : player.getMainArm().getOpposite() == HumanoidArm.LEFT ? GlowShape.Offhand.LEFT : GlowShape.Offhand.RIGHT;
        int centre = graphics.guiWidth() / 2;
        int bottom = graphics.guiHeight();
        int thickness = ClientConfig.thickness();
        long elapsed = state.elapsed(now);

        if (phase == ShieldState.Phase.BREAKING) {
            long flash = Math.min(ClientConfig.breakFlashMillis(), ClientConfig.breakMillis());
            if (elapsed < flash) {
                draw(graphics, shape(offhand, thickness + FLASH_REACH), centre, bottom, ClientConfig.flashColour(), 1);
                return;
            }
            float seconds = (elapsed - flash) / 1000.0F;
            float done = Math.min(1, (elapsed - flash) / (float) Math.max(1, ClientConfig.breakMillis() - flash));
            int colour = ARGB.srgbLerp(done, 0xFF000000 | ClientConfig.flashColour(), 0xFF000000 | ClientConfig.colour());
            float alpha = 1 - done * done;
            for (GlowShape.Fragment fragment : GlowShape.fragments(shape(offhand, thickness))) {
                float[] offset = GlowMotion.offset(fragment.column(), fragment.row(), seconds);
                draw(graphics, fragment.cells(), centre + Math.round(offset[0]), bottom + Math.round(offset[1]),
                        colour, alpha);
            }
            return;
        }

        float opacity = ClientConfig.opacity();
        if (phase == ShieldState.Phase.HIT) {
            float flash = GlowMotion.flash(state.progress(now));
            int colour = ARGB.srgbLerp(flash, 0xFF000000 | ClientConfig.colour(), 0xFF000000 | ClientConfig.flashColour());
            draw(graphics, shape(offhand, thickness + Math.round(FLASH_REACH * flash)), centre, bottom,
                    colour, opacity + (1 - opacity) * flash);
        } else {
            float breath = GlowMotion.breathe(elapsed / 1000.0F, ClientConfig.breatheSeconds(), ClientConfig.breatheDepth());
            draw(graphics, shape(offhand, thickness), centre, bottom, ClientConfig.colour(), opacity * breath);
        }
    }

    private static List<GlowShape.Cell> shape(GlowShape.Offhand offhand, int thickness) {
        return SHAPES.computeIfAbsent(new Key(offhand, thickness), key -> GlowShape.build(key.offhand(), key.thickness()));
    }

    private static void draw(GuiGraphicsExtractor graphics, List<GlowShape.Cell> cells, int x, int y, int rgb, float alpha) {
        for (GlowShape.Cell cell : cells) {
            int a = Math.round(255 * alpha * cell.intensity());
            if (a <= 0) continue;
            graphics.fill(x + cell.x0(), y + cell.y0(), x + cell.x1(), y + cell.y1(), (a << 24) | (rgb & 0xFFFFFF));
        }
    }
}
