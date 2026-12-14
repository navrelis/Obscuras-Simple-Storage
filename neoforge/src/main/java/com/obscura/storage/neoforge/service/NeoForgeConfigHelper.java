package com.obscura.storage.neoforge.service;

import com.obscura.storage.Config;
import com.obscura.storage.neoforge.NeoForgeConfig;
import com.obscura.storage.platform.services.IConfigHelper;

public class NeoForgeConfigHelper implements IConfigHelper {

	@Override
	public void fill(Config target) {
		NeoForgeConfig.fill(target);
	}
}
