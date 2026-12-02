package com.natorlib.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Tiny settings file stored at config/&lt;name&gt;.properties.
 * Every set...() call saves immediately.
 *
 * Usage: ModConfig cfg = ModConfig.of("my-mod"); int n = cfg.getInt("count", 0);
 */
public final class ModConfig {
	private final Path file;
	private final String name;
	private final Properties props = new Properties();

	private ModConfig(String name) {
		this.name = name;
		this.file = FabricLoader.getInstance().getConfigDir().resolve(name + ".properties");
	}

	public static ModConfig of(String name) {
		ModConfig c = new ModConfig(name);
		c.load();
		return c;
	}

	public int getInt(String key, int fallback) {
		try {
			return Integer.parseInt(props.getProperty(key));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public boolean getBoolean(String key, boolean fallback) {
		String v = props.getProperty(key);
		return v == null ? fallback : Boolean.parseBoolean(v);
	}

	public String getString(String key, String fallback) {
		return props.getProperty(key, fallback);
	}

	public void setInt(String key, int value) {
		props.setProperty(key, Integer.toString(value));
		save();
	}

	public void setBoolean(String key, boolean value) {
		props.setProperty(key, Boolean.toString(value));
		save();
	}

	public void setString(String key, String value) {
		props.setProperty(key, value);
		save();
	}

	private void load() {
		if (!Files.exists(file)) {
			return;
		}
		try (Reader r = Files.newBufferedReader(file)) {
			props.load(r);
		} catch (IOException ignored) {
		}
	}

	private void save() {
		try (Writer w = Files.newBufferedWriter(file)) {
			props.store(w, name);
		} catch (IOException ignored) {
		}
	}
}
