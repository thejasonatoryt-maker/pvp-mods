package com.natorlib.stats;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.block.Block;

/**
 * Live "blocks mined" statistics.
 *
 * Minecraft only refreshes stats on the client when asked, so this class asks the
 * server about once a second (the same request the Statistics screen makes).
 * Started automatically by the library; mods just call mined(...).
 */
public final class BlockStats {
	private static final int REFRESH_TICKS = 20;
	private static final int READY_TICKS = 40;

	private static boolean ready = false;
	private static int ticks = 0;
	private static Object lastPlayer = null;

	private BlockStats() {
	}

	/** Called once by NatorLib. Mods should not call this. */
	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(BlockStats::onTick);
	}

	/** True once stats have had a moment to load after joining a world. */
	public static boolean isReady() {
		return ready;
	}

	/** Lifetime number of this block mined in the current world/server. */
	public static int mined(Block block) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return 0;
		}
		return mc.player.getStats().getValue(Stats.BLOCK_MINED.get(block));
	}

	private static void onTick(Minecraft mc) {
		if (mc.player == null || mc.getConnection() == null) {
			lastPlayer = null;
			ready = false;
			return;
		}
		if (mc.player != lastPlayer) {
			lastPlayer = mc.player;
			ready = false;
			ticks = 0;
		}
		ticks++;

		if (ticks % REFRESH_TICKS == 1) {
			mc.getConnection().send(new ServerboundClientCommandPacket(
					ServerboundClientCommandPacket.Action.REQUEST_STATS));
		}
		if (ticks >= READY_TICKS) {
			ready = true;
		}
	}
}
