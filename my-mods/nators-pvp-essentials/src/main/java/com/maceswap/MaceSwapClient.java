package com.maceswap;

import com.mojang.blaze3d.platform.InputConstants;
import com.natorlib.command.LibCommands;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Client entrypoint: keybinds, attack hook, tick hook, /maceswap commands. */
public class MaceSwapClient implements ClientModInitializer {
    public static final String MOD_ID = "maceswap";

    private static KeyMapping toggleKey;
    private static KeyMapping swapKey;
    private static KeyMapping guiKey;
    private static boolean openGuiRequested = false;

    @Override
    public void onInitializeClient() {
        // ---- keybinds (both unbound by default; set them in Options > Controls) ----
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.maceswap.toggle", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        swapKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.maceswap.swap", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        guiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.maceswap.gui", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category));

        // ---- flint and steel: remember where the fire goes so Auto Cart can build in front of it ----
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player instanceof LocalPlayer
                    && hand == InteractionHand.MAIN_HAND
                    && SwapConfig.autoCartFlint()
                    && player.getItemInHand(hand).is(Items.FLINT_AND_STEEL)) {
                CartLogic.onFlintUsed(hit, player.getDirection());
            }
            return InteractionResult.PASS;
        });

        // ---- the swap itself: fires the moment the client registers an attack on an entity ----
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) ->
                SwapLogic.onAttack(player, entity));

        // ---- per-tick: keybinds + swap-back countdown ----
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggleKey.consumeClick()) {
                boolean now = !SwapConfig.enabled();
                SwapConfig.setEnabled(now);
                if (!now) SwapLogic.reset();
                if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal(
                            "Nator's Pvp Essentials: Mace Swap " + (now ? "ON" : "OFF")));
                }
            }
            while (swapKey.consumeClick()) {
                SwapLogic.manualSwap(mc);
            }
            SwapLogic.tick(mc);
            CartLogic.tick(mc);
            StunSlamLogic.tick(mc);

            boolean wantGui = openGuiRequested;
            openGuiRequested = false;
            while (guiKey.consumeClick()) wantGui = true;
            if (wantGui && mc.player != null && mc.gui.screen() == null) {
                mc.gui.setScreen(new ModulesScreen());
            }
        });

        registerCommands();
    }

    /**
     * /maceswap (status) and /maceswap <toggle|swords|axes|onlyplayers|onlyshield|ignorepets|delay_up|delay_down>
     * natorlib's LibCommands only supports plain literal subcommands, so the swap-back
     * delay is changed in steps of 5 ticks. For an exact value edit config/maceswap.properties.
     */
    private static void registerCommands() {
        Map<String, Supplier<String>> subs = new LinkedHashMap<>();
        subs.put("toggle", () -> { SwapConfig.setEnabled(!SwapConfig.enabled()); SwapLogic.reset(); return SwapConfig.summary(); });
        subs.put("swords", () -> { SwapConfig.setSwords(!SwapConfig.swords()); return SwapConfig.summary(); });
        subs.put("axes", () -> { SwapConfig.setAxes(!SwapConfig.axes()); return SwapConfig.summary(); });
        subs.put("onlyplayers", () -> { SwapConfig.setOnlyPlayers(!SwapConfig.onlyPlayers()); return SwapConfig.summary(); });
        subs.put("onlyshield", () -> { SwapConfig.setOnlyShielding(!SwapConfig.onlyShielding()); return SwapConfig.summary(); });
        subs.put("ignorepets", () -> { SwapConfig.setIgnorePetsVillagers(!SwapConfig.ignorePetsVillagers()); return SwapConfig.summary(); });
        subs.put("cartbow", () -> { SwapConfig.setAutoCartBow(!SwapConfig.autoCartBow()); return SwapConfig.summary(); });
        subs.put("cartflint", () -> { SwapConfig.setAutoCartFlint(!SwapConfig.autoCartFlint()); return SwapConfig.summary(); });
        subs.put("stunslam", () -> { SwapConfig.setStunSlam(!SwapConfig.stunSlam()); return SwapConfig.summary(); });
        subs.put("gui", () -> { openGuiRequested = true; return ""; });
        subs.put("delay_up", () -> { SwapConfig.setSwapBackDelay(SwapConfig.swapBackDelay() + 5); return SwapConfig.summary(); });
        subs.put("delay_down", () -> { SwapConfig.setSwapBackDelay(SwapConfig.swapBackDelay() - 5); return SwapConfig.summary(); });

        LibCommands.register("maceswap", SwapConfig::summary, subs);
    }
}
