package com.blocktrackertable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.natorlib.config.ModConfig;
import com.natorlib.stats.BlockStats;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * All state and rules for the Block Tracker Table.
 *
 * - Counts the chosen block from the game's own "mined" statistic.
 * - Player one gets pctOne %, player two gets the rest. Whole blocks only: the side with the
 *   LOWER percentage is rounded down and the other side gets the remainder.
 * - Start: begin (or carry on after Stop). Stop: stop counting, blocks mined meanwhile are skipped.
 * - Freeze: the table display stops changing, counting carries on underneath.
 * - Reset: back to nothing; needs a second press within 3 seconds to confirm.
 */
public final class Tracker {
	public static final int MAX_ROWS = 8;
	private static final String DEFAULT_BLOCK = "minecraft:ancient_debris";

	private static ModConfig config;

	private static Block block = Blocks.ANCIENT_DEBRIS;
	private static String blockId = DEFAULT_BLOCK;
	private static String nameOne = "Player 1";
	private static String nameTwo = "Player 2";
	private static int pctOne = 100;

	private static boolean started = false;
	private static boolean running = false;
	private static boolean frozen = false;
	private static boolean visible = true;

	private static int baseline = 0;   // lifetime stat when tracking began
	private static int ignored = 0;    // blocks mined while stopped
	private static int pausedAt = 0;   // lifetime stat when Stop was pressed
	private static int lastTotal = -1;

	private static final List<Integer> rows = new ArrayList<>();   // running totals, oldest first
	private static List<Integer> frozenRows = new ArrayList<>();

	private static long resetAskedAt = 0;

	private Tracker() {
	}

	// ---------- getters ----------
	public static String nameOne() { return nameOne; }
	public static String nameTwo() { return nameTwo; }
	public static int pctOne() { return pctOne; }
	public static int pctTwo() { return 100 - pctOne; }
	public static String blockId() { return blockId; }
	public static Block currentBlock() { return block; }
	public static boolean isStarted() { return started; }
	public static boolean isRunning() { return running; }
	public static boolean isFrozen() { return frozen; }
	public static boolean isVisible() { return visible; }

	public static String blockLabel() {
		String s = blockId.startsWith("minecraft:") ? blockId.substring(10) : blockId;
		return s.replace('_', ' ');
	}

	/** Running totals to show in the table (the frozen snapshot while frozen). */
	public static List<Integer> displayRows() {
		return frozen ? frozenRows : rows;
	}

	/** Block name with capital letters, e.g. "Ancient Debris". */
	public static String blockTitle() {
		StringBuilder sb = new StringBuilder();
		for (String part : blockLabel().split(" ")) {
			if (part.isEmpty()) {
				continue;
			}
			if (sb.length() > 0) {
				sb.append(' ');
			}
			sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return sb.toString();
	}

	/** The total currently shown (the frozen value while frozen). */
	public static int displayTotal() {
		List<Integer> list = displayRows();
		return list.isEmpty() ? 0 : list.get(list.size() - 1);
	}

	/** {player one's blocks, player two's blocks} for a total. */
	public static int[] split(int total) {
		int two = pctTwo();
		if (pctOne >= two) {
			int shareTwo = total * two / 100;      // lower side rounds down
			return new int[] { total - shareTwo, shareTwo };
		}
		int shareOne = total * pctOne / 100;
		return new int[] { shareOne, total - shareOne };
	}

	private static int total() {
		if (!started) {
			return 0;
		}
		int upTo = running ? BlockStats.mined(block) : pausedAt;
		return Math.max(0, upTo - baseline - ignored);
	}

	// ---------- called every client tick ----------
	public static void tick() {
		if (!started || !running || !BlockStats.isReady()) {
			return;
		}
		int t = total();
		if (t == lastTotal) {
			return;
		}
		lastTotal = t;
		if (t > 0 || !rows.isEmpty()) {
			rows.add(t);
			while (rows.size() > MAX_ROWS) {
				rows.remove(0);
			}
		}
	}

	// ---------- actions (each returns a chat message, "" for none) ----------
	public static String start() {
		if (running) {
			return "Block Tracker Table: already running.";
		}
		if (!BlockStats.isReady()) {
			return "Block Tracker Table: still loading your stats, try again in a moment.";
		}
		int now = BlockStats.mined(block);
		if (!started) {
			started = true;
			running = true;
			baseline = now;
			ignored = 0;
			pausedAt = now;
			lastTotal = -1;
			rows.clear();
			frozenRows = new ArrayList<>();
			save();
			return "Block Tracker Table: started counting " + blockLabel() + ".";
		}
		ignored += Math.max(0, now - pausedAt);
		running = true;
		lastTotal = total();
		save();
		return "Block Tracker Table: carrying on (blocks mined while stopped were skipped).";
	}

	public static String stop() {
		if (!started) {
			return "Block Tracker Table: not started.";
		}
		if (!running) {
			return "Block Tracker Table: already stopped.";
		}
		if (!BlockStats.isReady()) {
			return "Block Tracker Table: still loading your stats, try again in a moment.";
		}
		pausedAt = BlockStats.mined(block);
		running = false;
		save();
		return "Block Tracker Table: stopped. Press Start to carry on.";
	}

	public static String toggleFreeze() {
		if (!started) {
			return "Block Tracker Table: not started.";
		}
		frozen = !frozen;
		if (frozen) {
			frozenRows = new ArrayList<>(rows);
		} else {
			frozenRows = new ArrayList<>();
		}
		return frozen ? "Block Tracker Table: frozen (still counting underneath)."
				: "Block Tracker Table: unfrozen.";
	}

	public static String show() {
		visible = true;
		save();
		return "";
	}

	public static String hide() {
		visible = false;
		save();
		return "";
	}

	public static String reset() {
		long now = System.currentTimeMillis();
		if (now - resetAskedAt > 3000) {
			resetAskedAt = now;
			return "Block Tracker Table: press reset again within 3 seconds to confirm.";
		}
		resetAskedAt = 0;
		resetState();
		save();
		return "Block Tracker Table: reset. Press Start to begin again.";
	}

	public static String status() {
		if (!started) {
			return "Block Tracker Table: not started.";
		}
		int t = total();
		int[] s = split(t);
		return "Block Tracker Table [" + blockLabel() + "]: " + t + " mined | "
				+ nameOne + " " + s[0] + " (" + pctOne + "%) | "
				+ nameTwo + " " + s[1] + " (" + pctTwo() + "%)"
				+ (running ? "" : " | stopped") + (frozen ? " | frozen" : "");
	}

	private static void resetState() {
		started = false;
		running = false;
		frozen = false;
		baseline = 0;
		ignored = 0;
		pausedAt = 0;
		lastTotal = -1;
		rows.clear();
		frozenRows = new ArrayList<>();
	}

	// ---------- settings from the GUI ----------
	public static Optional<Block> resolveBlock(String text) {
		if (text == null) {
			return Optional.empty();
		}
		String t = text.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
		if (t.isEmpty()) {
			return Optional.empty();
		}
		Identifier id = Identifier.tryParse(t.contains(":") ? t : "minecraft:" + t);
		if (id == null) {
			return Optional.empty();
		}
		return BuiltInRegistries.BLOCK.getOptional(id).filter(b -> b != Blocks.AIR);
	}

	/** Returns an error message, or null if everything was saved. */
	public static String apply(String n1, String n2, int pct, String blockText) {
		Optional<Block> b = resolveBlock(blockText);
		if (b.isEmpty()) {
			return "Unknown block: " + (blockText == null ? "" : blockText.trim());
		}
		nameOne = clean(n1, "Player 1");
		nameTwo = clean(n2, "Player 2");
		pctOne = Math.max(0, Math.min(100, pct));
		Block nb = b.get();
		if (nb != block) {
			block = nb;
			blockId = BuiltInRegistries.BLOCK.getKey(nb).toString();
			resetState();
		}
		save();
		return null;
	}

	private static String clean(String s, String fallback) {
		String t = s == null ? "" : s.trim();
		if (t.isEmpty()) {
			return fallback;
		}
		return t.length() > 16 ? t.substring(0, 16) : t;
	}

	// ---------- saving ----------
	public static void load() {
		config = ModConfig.of("block-tracker-table");
		nameOne = config.getString("nameOne", nameOne);
		nameTwo = config.getString("nameTwo", nameTwo);
		pctOne = Math.max(0, Math.min(100, config.getInt("pctOne", 100)));
		Optional<Block> b = resolveBlock(config.getString("block", DEFAULT_BLOCK));
		if (b.isPresent()) {
			block = b.get();
			blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
		}
		started = config.getBoolean("started", false);
		running = started && config.getBoolean("running", false);
		visible = config.getBoolean("visible", true);
		baseline = config.getInt("baseline", 0);
		ignored = config.getInt("ignored", 0);
		pausedAt = config.getInt("pausedAt", 0);
		lastTotal = -1;
	}

	private static void save() {
		if (config == null) {
			return;
		}
		config.setString("nameOne", nameOne);
		config.setString("nameTwo", nameTwo);
		config.setInt("pctOne", pctOne);
		config.setString("block", blockId);
		config.setBoolean("started", started);
		config.setBoolean("running", running);
		config.setBoolean("visible", visible);
		config.setInt("baseline", baseline);
		config.setInt("ignored", ignored);
		config.setInt("pausedAt", pausedAt);
	}
}
