package com.obscura.storage.neoforge;


import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;

import com.obscura.storage.neoforge.service.NeoForgeRegistryHelper;
import com.obscura.storage.StorageMod;
import com.obscura.storage.Content;
import com.obscura.storage.neoforge.client.NeoForgeModClient;
import com.obscura.storage.api.MultiblockInventoryAPI;
import com.obscura.storage.inventory.VanillaMultiblockInventories;
import com.obscura.storage.platform.services.IRecipeChoiceIntegration;

//The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(StorageMod.modid)
public class NeoForgeMod {

	public NeoForgeMod(ModContainer mc, IEventBus bus) {
		bus.addListener(this::setup);
		bus.addListener(this::doClientStuff);
		if (FMLEnvironment.getDist() == Dist.CLIENT)NeoForgeModClient.preInit(mc, bus);
		bus.addListener(NeoForgeItemStorages::register);
		bus.addListener(NeoForgeFluidStorages::register);

		// Config files written before v5.0.0 (old mod id in the file name) move to the new names first
		LegacyConfigFiles.migrateAtStartup();
		mc.registerConfig(ModConfig.Type.COMMON, NeoForgeConfig.commonSpec);
		mc.registerConfig(ModConfig.Type.SERVER, NeoForgeConfig.serverSpec);
		mc.registerConfig(ModConfig.Type.CLIENT, NeoForgeConfig.clientSpec);
		bus.register(new NeoForgeConfig());
		bus.register(NeoForgeNetwork.class);

		Content.init();

		NeoForgeRegistryHelper.register(bus);

		StorageMod.polymorph = ModList.get().isLoaded("polymorph");
	}

	private void setup(final FMLCommonSetupEvent event) {
		StorageMod.LOGGER.info("Simple Storage Remastered Setup starting");
		MultiblockInventoryAPI.EVENT.register(VanillaMultiblockInventories::checkChest);
	}

	private void doClientStuff(final FMLClientSetupEvent event) {
		event.enqueueWork(NeoForgeModClient::clientSetup);
		if (StorageMod.polymorph)IRecipeChoiceIntegration.INSTANCE.registerClient();
	}
}
