package com.blocktrackertable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;
import com.natorlib.command.LibCommands;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Block Tracker Table. Keybinds (change them in Options > Controls > Key Binds):
 * open settings, start, stop, freeze, show, hide, reset.
 * Commands: /btt start | stop | freeze | show | hide | reset | status | gui
 */
public class BlockTrackerTableClient implements ClientModInitializer {
	private static final String MOD_ID = "blocktrackertable";

	private static KeyMapping keyOpen;
	private static KeyMapping keyStart;
	private static KeyMapping keyStop;
	private static KeyMapping keyFreeze;
	private static KeyMapping keyShow;
	private static KeyMapping keyHide;
	private static KeyMapping keyReset;

	private static boolean openRequested = false;

	@Override
	public void onInitializeClient() {
		Tracker.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		keyOpen = key("open", InputConstants.KEY_J, category);
		keyStart = key("start", InputConstants.KEY_K, category);
		keyStop = key("stop", InputConstants.KEY_U, category);
		keyFreeze = key("freeze", InputConstants.KEY_I, category);
		keyShow = key("show", InputConstants.KEY_N, category);
		keyHide = key("hide", InputConstants.KEY_M, category);
		keyReset = key("reset", InputConstants.KEY_Z, category);

		CounterHud.register();
		ClientTickEvents.END_CLIENT_TICK.register(BlockTrackerTableClient::onTick);

		Map<String, Supplier<String>> subs = new LinkedHashMap<>();
		subs.put("start", Tracker::start);
		subs.put("stop", Tracker::stop);
		subs.put("freeze", Tracker::toggleFreeze);
		subs.put("show", Tracker::show);
		subs.put("hide", Tracker::hide);
		subs.put("reset", Tracker::reset);
		subs.put("status", Tracker::status);
		subs.put("gui", () -> {
			openRequested = true;
			return "";
		});
		LibCommands.register("btt", Tracker::status, subs);
	}

	private static KeyMapping key(String name, int code, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key." + MOD_ID + "." + name,
				InputConstants.Type.KEYBOARD,
				code,
				category));
	}

	private static void onTick(Minecraft mc) {
		Tracker.tick();

		while (keyStart.consumeClick()) {
			say(mc, Tracker.start());
		}
		while (keyStop.consumeClick()) {
			say(mc, Tracker.stop());
		}
		while (keyFreeze.consumeClick()) {
			say(mc, Tracker.toggleFreeze());
		}
		while (keyShow.consumeClick()) {
			say(mc, Tracker.show());
		}
		while (keyHide.consumeClick()) {
			say(mc, Tracker.hide());
		}
		while (keyReset.consumeClick()) {
			say(mc, Tracker.reset());
		}

		boolean wantOpen = openRequested;
		openRequested = false;
		while (keyOpen.consumeClick()) {
			wantOpen = true;
		}
		if (wantOpen && mc.player != null) {
			mc.gui.setScreen(new TrackerScreen());
		}
	}

	private static void say(Minecraft mc, String message) {
		if (mc.player != null && message != null && !message.isEmpty()) {
			mc.player.sendSystemMessage(Component.literal(message));
		}
	}
}
