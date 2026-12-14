package com.obscura.storage.forge.service;

import com.obscura.storage.Config;
import com.obscura.storage.forge.ForgeConfig;
import com.obscura.storage.platform.services.IConfigHelper;

public class ForgeConfigHelper implements IConfigHelper {

	@Override
	public void fill(Config target) {
		ForgeConfig.fill(target);
	}
}
