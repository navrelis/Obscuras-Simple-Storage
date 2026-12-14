package com.obscura.storage.forge;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.api.MultiblockInventoryAPI;
import com.obscura.storage.forge.service.ForgeRegistryHelper;
import com.obscura.storage.forge.client.ForgeModClient;
import com.obscura.storage.inventory.VanillaMultiblockInventories;

//The value here should match an entry in the META-INF/mods.toml file
@Mod(StorageMod.modid)
public class ForgeMod {

	public ForgeMod(FMLJavaModLoadingContext context) {
		IEventBus bus = context.getModEventBus();
		bus.addListener(this::setup);

		// Config files written before v5.0.0 (old mod id in the file name) move to the new names first
		LegacyConfigFiles.migrateAtStartup();
		context.registerConfig(ModConfig.Type.COMMON, ForgeConfig.commonSpec);
		context.registerConfig(ModConfig.Type.SERVER, ForgeConfig.serverSpec);
		context.registerConfig(ModConfig.Type.CLIENT, ForgeConfig.clientSpec);
		bus.register(new ForgeConfig());
		ForgeNetwork.init();
		ForgeItemStorages.register(MinecraftForge.EVENT_BUS);
		ForgeFluidStorages.register(MinecraftForge.EVENT_BUS);
		ForgeBlockFilters.register(MinecraftForge.EVENT_BUS);

		Content.init();

		ForgeRegistryHelper.register(bus);

		StorageMod.polymorph = ModList.get().isLoaded("polymorph");

		if (FMLEnvironment.dist.isClient())
			ForgeModClient.preInit(bus);
	}

	private void setup(final FMLCommonSetupEvent event) {
		StorageMod.LOGGER.info("Simple Storage Remastered Setup starting");
		MultiblockInventoryAPI.EVENT.register(VanillaMultiblockInventories::checkChest);
	}
}
