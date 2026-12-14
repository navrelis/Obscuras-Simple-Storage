package com.obscura.storage.fabric.service;

import com.obscura.storage.Config;
import com.obscura.storage.fabric.FabricMod;
import com.obscura.storage.platform.services.IConfigHelper;

public class FabricConfigHelper implements IConfigHelper {

	@Override
	public void fill(Config target) {
		FabricMod.LOADED_CONFIG.fill(target);
	}
}
