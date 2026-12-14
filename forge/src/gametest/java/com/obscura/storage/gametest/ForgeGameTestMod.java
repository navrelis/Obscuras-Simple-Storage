package com.obscura.storage.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.gametest.ForgeGameTestHooks;
import net.minecraftforge.registries.DeferredRegister;

import com.obscura.storage.StorageMod;

/**
 * The GameTests are a mod of their own: every source set's folder is one in the Forge dev runtime. Never packaged.
 * <p>
 * Forge registers no GameTests itself: the test functions are registered here, their test instances and environments go
 * into a datapack that the game test server loads.
 */
@Mod("simple_storage_remastered_gametest")
public class ForgeGameTestMod {
	private static final Class<?>[] TEST_CLASSES = { BuildersReachGameTests.class, ConfigFileGameTests.class, ConfiguratorSaveGameTests.class, ContainerLookupGameTests.class, DataLoadGameTests.class, DeviceGameTests.class, DoctorGameTests.class, DoubleChestGameTests.class, EdgeChunkGameTests.class, ExporterKeepGameTests.class, ExtractorGameTests.class, FabricCompatGameTests.class, FilterBlockGameTests.class, FilterDropGameTests.class, FluidGameTests.class, FrameLabelGameTests.class, FurnaceFuelGameTests.class, HighlightNetworkGameTests.class, HopperGameTests.class, InventoryPlatformGameTests.class, LegacyFilterCrashGameTests.class, MigrationGameTests.class, NetworkGameTests.class, NetworkLoopGameTests.class, OpacGameTests.class, OpenCrateGameTests.class, PolyFilterGameTests.class, RedstoneGameTests.class, RemovedBlockGameTests.class, RemovedSourceGameTests.class, ShulkerDockGameTests.class, SlotTransferGameTests.class, StaleSlotGameTests.class, TerminalSafetyGameTests.class, TerminalSyncGameTests.class, TidyGameTests.class, Upgrade1201GameTests.class, WorkshopGameTests.class };

	public ForgeGameTestMod(FMLJavaModLoadingContext context) {
		// NeoForge's test-only furnace_fuels data map: dirt is a fuel no hard-coded list knows
		FurnaceFuelBurnTimeEvent.BUS.addListener((FurnaceFuelBurnTimeEvent e) -> {
			if (e.getItemStack().is(Items.DIRT))e.setBurnTime(100);
		});
		if (!ForgeGameTestHooks.isGametestServer())return;

		Map<Identifier, ForgeGameTestHooks.TestReference> tests = new LinkedHashMap<>();
		for (Class<?> cls : TEST_CLASSES) {
			tests.putAll(ForgeGameTestHooks.gatherTests(cls, newInstance(cls)));
		}
		var functions = DeferredRegister.create(Registries.TEST_FUNCTION, StorageMod.modid);
		tests.forEach((name, test) -> functions.register(name.getPath(), () -> test.consumer()));
		functions.register(context.getModBusGroup());
		Path pack = FMLPaths.GAMEDIR.get().resolve("gametest-pack");
		writeDatapack(pack, tests);
		// A required pack: the game test server only loads the selected ones
		AddPackFindersEvent.BUS.addListener((AddPackFindersEvent e) -> {
			if (e.getPackType() == PackType.SERVER_DATA)e.addRepositorySource(source -> source.accept(Pack.readMetaAndCreate(
					new PackLocationInfo("gametests", Component.literal("GameTests"), PackSource.BUILT_IN, Optional.empty()),
					new PathPackResources.PathResourcesSupplier(pack), PackType.SERVER_DATA, new PackSelectionConfig(true, Pack.Position.TOP, false))));
		});

	}

	private static Object newInstance(Class<?> cls) {
		try {
			return cls.getConstructor().newInstance();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void writeDatapack(Path pack, Map<Identifier, ForgeGameTestHooks.TestReference> tests) {
		write(pack.resolve("pack.mcmeta"), "{\"pack\":{\"min_format\":94,\"max_format\":94,\"description\":\"GameTests\"}}");
		tests.forEach((name, test) -> {
			var data = test.data();
			Identifier env = data.environment();
			if (!env.getNamespace().equals("minecraft")) {
				write(pack.resolve("data/" + env.getNamespace() + "/test_environment/" + env.getPath() + ".json"),
						"{\"type\":\"minecraft:all_of\",\"definitions\":[]}");
			}
			write(pack.resolve("data/" + name.getNamespace() + "/test_instance/" + name.getPath() + ".json"),
					"{\"type\":\"minecraft:function\",\"function\":\"" + name + "\",\"environment\":\"" + env
					+ "\",\"structure\":\"" + data.structure() + "\",\"max_ticks\":" + data.maxTicks()
					+ ",\"setup_ticks\":" + data.setupTicks() + ",\"required\":" + data.required()
					+ ",\"rotation\":\"" + data.rotation().getSerializedName() + "\",\"max_attempts\":" + data.maxAttempts()
					+ ",\"required_successes\":" + data.requiredSuccesses() + ",\"sky_access\":" + data.skyAccess() + "}");
		});
	}

	private static void write(Path file, String content) {
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, content);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
