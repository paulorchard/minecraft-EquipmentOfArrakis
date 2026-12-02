package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamPath;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** The render types the beam is drawn with, by whether a shader pack is in use (see {@link BeamPath}). */
public final class BeamTypes {
    private static final Identifier WHITE = EquipmentOfArrakis.id("textures/misc/white.png");
    /** Set only by a test harness, to draw every candidate in one run. */
    static BeamPath.@Nullable Kind override;

    private BeamTypes() {}

    public static BeamPath.Kind kind() {
        return override != null ? override : BeamPath.choose(OtherMods.irisShaderPack());
    }

    /** The core and the white square. */
    public static RenderType solid() {
        return switch (kind()) {
            case DEBUG -> RenderTypes.debugQuads();
            case BEACON -> RenderTypes.beaconBeam(WHITE, false);
            case LIGHTNING -> RenderTypes.lightning();
            case EYES -> RenderTypes.eyes(WHITE);
        };
    }

    /** The glow round the core and round the square. */
    public static RenderType glow() {
        return switch (kind()) {
            case DEBUG -> RenderTypes.debugQuads();
            case BEACON -> RenderTypes.beaconBeam(WHITE, true);
            case LIGHTNING -> RenderTypes.lightning();
            case EYES -> RenderTypes.eyes(WHITE);
        };
    }
}
