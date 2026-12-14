package com.obscura.storage.platform.services;

import com.obscura.storage.Config;
import com.obscura.storage.platform.Services;

/** The loader's config files. */
public interface IConfigHelper {
	IConfigHelper INSTANCE = Services.load(IConfigHelper.class);

	/** Writes this game's own config files into {@code target}. */
	void fill(Config target);
}
