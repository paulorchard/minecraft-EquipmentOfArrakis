package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ClientConfig;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ShieldControls;
import com.paulorchard.islandcraft.equipmentofarrakis.client.arm.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShimmerLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.FrameGraphSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The held-item shimmer: which method is switched on, whom it applies to, how it looks now, and one log line for
 * each new combination.
 */
public final class ItemShimmer {
    public enum Method {
        OFF("off", "no item effect"),
        SHIMMER("shimmer", "render-state layer: an amber stripe sweeping over the item, alpha blended"),
        GLINT("glint", "render-state layer: our texture through vanilla's glint pipeline, additive"),
        TINT("tint", "the colour tint of 0.1.0: vanilla's hand replayed, and PAL's model"),
        OUTLINE("outline", "render-state layer: amber outline, in F5 and PAL's first-person model only");

        public final String id;
        public final String description;

        Method(String id, String description) {
            this.id = id;
            this.description = description;
        }

        /** Whether the method works by adding layers to the item's render state. */
        boolean addsLayers() {
            return this == SHIMMER || this == GLINT || this == OUTLINE;
        }
    }

    /** Items listed here never shimmer. */
    private static final TagKey<Item> NO_SHIMMER =
            TagKey.create(Registries.ITEM, EquipmentOfArrakis.id("no_shield_shimmer"));

    private static final Set<String> logged = new HashSet<>();
    private static Method method = Method.OFF;
    /** True while a screen or the HUD is being laid out, where the player may be drawn as a picture. */
    private static boolean inGui;

    private ItemShimmer() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        ShimmerTypes.register(modBus);
        modBus.addListener((ModelEvent.ModifyBakingResult event) ->
                event.getBakingResult().itemStackModels().replaceAll((id, model) -> new ShimmerModel(model)));
        // Lowest priority: a cancelled Pre is not seen, so its Post, which then never comes, is not waited for.
        gameBus.addListener(EventPriority.LOWEST, (RenderGuiEvent.Pre event) -> inGui = true);
        gameBus.addListener((RenderGuiEvent.Post event) -> inGui = false);
        gameBus.addListener(EventPriority.LOWEST, (ScreenEvent.Render.Pre event) -> inGui = true);
        gameBus.addListener((ScreenEvent.Render.Post event) -> inGui = false);
        gameBus.addListener((FrameGraphSetupEvent event) -> {
            if (method == Method.OUTLINE && look().visible()) event.enableOutlineProcessing();
        });
    }

    public static Method method() {
        return method;
    }

    public static void select(Method next) {
        method = next;
        logged.clear();
        EquipmentOfArrakis.LOGGER.info("ShieldFX item method selected: {}", next.id);
    }

    /** How the shimmer looks now, from the shield state and the config. */
    static ShimmerLook look() {
        long now = Util.getMillis();
        ShieldState state = ShieldControls.state();
        ShieldState.Phase phase = state.phase(now);
        return ShimmerLook.of(phase, state.elapsed(now), state.progress(now), ClientConfig.shimmer());
    }

    /** Whether a render state being resolved is an item the local player holds, in a hand and in the world. */
    static boolean attaches(ItemStack item, ItemDisplayContext context, @Nullable ItemOwner owner) {
        if (!method.addsLayers() || inGui || item.isEmpty() || item.is(NO_SHIMMER)) return false;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        return switch (context) {
            // Only the local view is first person, so a caller that names no owner still means this player.
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> owner == null || owner.asLivingEntity() == player;
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> owner != null && owner.asLivingEntity() == player;
            default -> false;
        };
    }

    static int washColour(ShimmerLook look) {
        int rgb = ARGB.srgbLerp(look.paleness(), ARGB.opaque(ClientConfig.colour()),
                ARGB.opaque(ClientConfig.flashColour()));
        return ARGB.color(Math.round(255 * look.wash()), rgb);
    }

    /** Outlines have no alpha: the pulse is carried by brightness. */
    static int outlineColour(ShimmerLook look) {
        return ARGB.srgbLerp(Math.min(1, 0.25F + look.band()), 0xFF000000, ARGB.opaque(washColour(look)));
    }

    // The tint method: its replay and layer code live with the arm routes.

    /** Whether the tint method should draw on this stack now. */
    public static boolean tints(ItemStack stack) {
        return method == Method.TINT && !stack.isEmpty() && !stack.is(NO_SHIMMER) && look().visible();
    }

    /** The tint as a colour to multiply a texture by. */
    public static int tintMultiply() {
        ShimmerLook look = look();
        return ARGB.srgbLerp(tintStrength(look), -1, ARGB.opaque(washColour(look)));
    }

    /** The tint as a layer drawn over something. */
    public static int tintOverlay() {
        ShimmerLook look = look();
        return ARGB.color(Math.round(255 * tintStrength(look)), washColour(look));
    }

    private static float tintStrength(ShimmerLook look) {
        return Math.min(1, look.wash() * 3.5F);
    }

    public static void drewTint(String route, InteractionHand hand) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        String item = BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem()).toString();
        write("drew", hand, arm, item, route.equals("item-layer") ? "pal_model" : "vanilla_replay", "player");
    }

    /** {@code event} is "attached" (a layer went into a render state) or "drew" (it was submitted). */
    static void log(String event, String item, ItemDisplayContext context, boolean playerOwned) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        HumanoidArm arm = context.leftHand() ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        write(event, hand, arm, item, context.name().toLowerCase(Locale.ROOT), playerOwned ? "player" : "none");
    }

    private static void write(String event, InteractionHand hand, HumanoidArm arm, String item, String context,
            String owner) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        String line = event + " method=" + method.id
                + " hand=" + (hand == InteractionHand.MAIN_HAND ? "main" : "off")
                + "(" + arm.name().toLowerCase(Locale.ROOT) + ")"
                + " item=" + item
                + " context=" + context
                + " owner=" + owner
                + " camera=" + (Minecraft.getInstance().options.getCameraType().isFirstPerson() ? "first" : "third")
                + " palAnimating=" + OtherMods.palAnimating(player)
                + " punchy=" + (OtherMods.punchyPresent() ? "present" : "absent");
        if (logged.add(line)) EquipmentOfArrakis.LOGGER.info("ShieldFX item {}", line);
    }
}
