package com.natorlib.command;

import java.util.Map;
import java.util.function.Supplier;

import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

/**
 * Registers a client-side command like /root and /root sub.
 * Each entry is a Supplier that does the action and returns the chat message to show
 * (return "" for no message).
 */
public final class LibCommands {
	private LibCommands() {
	}

	public static void register(String root, Supplier<String> rootReply, Map<String, Supplier<String>> subs) {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			var cmd = ClientCommands.literal(root).executes(ctx -> reply(ctx, rootReply.get()));
			for (var entry : subs.entrySet()) {
				Supplier<String> action = entry.getValue();
				cmd = cmd.then(ClientCommands.literal(entry.getKey()).executes(ctx -> reply(ctx, action.get())));
			}
			dispatcher.register(cmd);
		});
	}

	private static int reply(CommandContext<FabricClientCommandSource> ctx, String message) {
		if (message != null && !message.isEmpty()) {
			ctx.getSource().sendFeedback(Component.literal(message));
		}
		return 1;
	}
}
