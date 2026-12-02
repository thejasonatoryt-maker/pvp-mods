package com.blocktrackertable;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws the grey metal "X | Y" table frame used by both the HUD and the settings screen. */
public final class TableArt {
	private TableArt() {
	}

	public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int headerH, int rowH, int rows) {
		int h = headerH + rows * rowH;

		// outer metal frame
		g.fill(x - 5, y - 5, x + w + 5, y + h + 5, 0xFF16161A);
		g.fill(x - 4, y - 4, x + w + 4, y + h + 4, 0xFF8C8C96);
		g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF3A3A42);

		// dark header band
		g.fill(x, y, x + w, y + headerH, 0xFF2A2A30);
		g.fill(x, y, x + w, y + 1, 0xFF55555C);
		g.fill(x, y + headerH - 1, x + w, y + headerH, 0xFF101014);

		// light rows with dark separators
		for (int i = 0; i < rows; i++) {
			int ry = y + headerH + i * rowH;
			g.fill(x, ry, x + w, ry + rowH, 0xFFD9D9DC);
			g.fill(x, ry + rowH - 1, x + w, ry + rowH, 0xFF2A2A30);
		}

		// centre divider
		int mid = x + w / 2;
		g.fill(mid, y, mid + 1, y + h, 0xFF101014);
	}

	public static void centered(GuiGraphicsExtractor g, Font font, String s, int centreX, int y, int color, boolean shadow) {
		g.text(font, s, centreX - font.width(s) / 2, y, color, shadow);
	}

	public static String fit(Font font, String s, int maxWidth) {
		if (font.width(s) <= maxWidth) {
			return s;
		}
		String t = s;
		while (t.length() > 1 && font.width(t + "..") > maxWidth) {
			t = t.substring(0, t.length() - 1);
		}
		return t + "..";
	}
}
