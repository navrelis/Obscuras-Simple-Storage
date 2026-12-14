package com.obscura.storage.forge;

import com.obscura.storage.rei.REIPlugin;
import me.shedaniel.rei.forge.REIPluginClient;

/** REI on Forge finds client plugins by this annotation (Fabric uses the rei_client entrypoint). */
@REIPluginClient
public class REIPluginForge extends REIPlugin {
}
