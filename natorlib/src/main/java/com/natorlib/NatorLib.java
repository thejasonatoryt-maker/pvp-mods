package com.natorlib;

import com.natorlib.stats.BlockStats;

import net.fabricmc.api.ClientModInitializer;

/** Entrypoint of the library mod itself. Starts the shared services. */
public class NatorLib implements ClientModInitializer {
	public static final String MOD_ID = "natorlib";

	@Override
	public void onInitializeClient() {
		BlockStats.init();
	}
}
