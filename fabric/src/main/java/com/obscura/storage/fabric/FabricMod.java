package com.obscura.storage.fabric;

import net.fabricmc.fabric.api.event.player.PlayerPickItemEvents;
import java.io.IOException;
import java.io.OutputStreamWriter;


import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.TickTask;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import com.obscura.storage.fabric.service.FabricRegistryHelper;
import com.obscura.storage.StorageMod;
import com.obscura.storage.Content;
import com.obscura.storage.Config;
import com.obscura.storage.fabric.StorageModComponents;
import com.obscura.storage.api.MultiblockInventoryAPI;
import com.obscura.storage.doctor.DoctorCommand;
import com.obscura.storage.doctor.NetworkDoctor;
import com.obscura.storage.tidy.TidyManager;
import com.obscura.storage.fabric.BlockFilterComponent;
import com.obscura.storage.inventory.FrameLabels;
import com.obscura.storage.inventory.VanillaMultiblockInventories;
import com.obscura.storage.inventory.filter.TagFilter;
import com.obscura.storage.item.ILeftClickListener;
import com.obscura.storage.migration.LegacyBlockFilters;
import com.obscura.storage.migration.LegacyItemComponents;
import com.obscura.storage.platform.PlatformItem;
import com.obscura.storage.util.BuildersReach;
import com.obscura.storage.util.TickerUtil.OnLoadListener;
import com.obscura.storage.util.WorldStates;

import io.netty.buffer.ByteBufOutputStream;
import io.netty.buffer.Unpooled;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigHolder;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;

public class FabricMod implements ModInitializer {
	public static final Gson gson = new GsonBuilder().create();
	public static ConfigHolder<FabricConfig> configHolder = registerConfig();
	public static FabricConfig LOADED_CONFIG = configHolder.getConfig();
	static {
		// A config file from an older version was migrated while loading, write it back in the new format.
		if (LOADED_CONFIG.wasMigrated())configHolder.save();
	}

	/** This game's own options as {@link Config#get()} while its server runs; saved changes apply to it at once. */
	private static final Config SERVER_CONFIG = new Config();

	public FabricMod() {
	}

	private static ConfigHolder<FabricConfig> registerConfig() {
		// A config file written before v5.0.0 (config/toms_storage.json) moves to the new name first
		LegacyConfigFiles.migrate(FabricLoader.getInstance().getConfigDir());
		return AutoConfig.register(FabricConfig.class, GsonConfigSerializer::new);
	}

	@Override
	public void onInitialize() {
		StorageMod.LOGGER.info("Simple Storage Remastered Setup starting");
		Content.init();

		FabricRegistryHelper.runRegistration();

		FabricNetwork.register();

		// Builder's Reach
		ServerTickEvents.END_SERVER_TICK.register(BuildersReach::tickRestock);
		// Builder's Reach: the server picks since 1.21.4. Vanilla goes on and selects what was taken from storage.
		PlayerPickItemEvents.BLOCK.register((player, pos, state, includeData) -> {
			BuildersReach.pickFromStorage(player, pos);
			return null;
		});


		// Frame Labels: glow item frames indexed by the block they hang on (no entity scans), the
		// player clicks on them (action bar feedback), and the Configurator status push
		ServerEntityEvents.ENTITY_LOAD.register(FrameLabels::onEntityLoad);
		ServerEntityEvents.ENTITY_UNLOAD.register(FrameLabels::onEntityUnload);
		UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			FrameLabels.onFrameInteract(player, entity);
			return InteractionResult.PASS;
		});
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			FrameLabels.onFrameInteract(player, entity);
			return InteractionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(FrameLabels::tick);
		// Tidy: the running jobs, a bounded slice of work per network and tick
		ServerTickEvents.END_SERVER_TICK.register(TidyManager::tick);

		ServerLoginNetworking.registerGlobalReceiver(StorageMod.id("config"), (server, handler, understood, buf, sync, respSender) -> {
		});

		ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, sync) -> {
			FriendlyByteBuf packet = new FriendlyByteBuf(Unpooled.buffer());
			try (OutputStreamWriter writer = new OutputStreamWriter(new ByteBufOutputStream(packet))){
				gson.toJson(LOADED_CONFIG, writer);
			} catch (IOException e) {
				StorageMod.LOGGER.warn("Error sending config sync", e);
			}
			sender.sendPacket(StorageMod.id("config"), packet);
		});

		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			LOADED_CONFIG.fill(SERVER_CONFIG);
			Config.use(SERVER_CONFIG);
			// Worlds upgraded from Minecraft 1.20.1: before any world or player data is read
			LegacyItemComponents.setRegistries(server.registryAccess());
			LegacyBlockFilters.load(server.getWorldPath(LevelResource.ROOT).resolve("data"));
		});

		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			WorldStates.clearWorldStates();
			NetworkDoctor.clear();
			FrameLabels.clear();
			TidyManager.clear();
		});
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> LegacyBlockFilters.onChunkLoaded(level, chunk));
		// After every chunk was saved: the 1.20.1 filters that are safe in their chunks leave their file
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LegacyBlockFilters.save();
			LegacyItemComponents.setRegistries(null);
		});
		// Network Doctor: /simple_storage_remastered doctor ...
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> DoctorCommand.register(dispatcher));
		// Tag contents change in place on /reload; tag filters cache their resolved item sets.
		CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> TagFilter.onTagsReloaded());

		FabricItemStorages.register();
		FabricFluidStorages.register();

		Identifier at = Identifier.tryBuild(StorageMod.modid, "left_click_item_on_block");
		Identifier rl = Identifier.tryBuild(StorageMod.modid, "use_item_first");
		AttackBlockCallback.EVENT.register(at, (player, world, hand, pos, direction) -> {
			ItemStack is = player.getItemInHand(hand);
			if (is.getItem() instanceof ILeftClickListener l)
				if (l.onLeftClick(is, pos, player))
					return InteractionResult.SUCCESS;
			return InteractionResult.PASS;
		});
		AttackBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, at);

		UseBlockCallback.EVENT.register(rl, (player, world, hand, hitResult) -> {
			BlockPos pos = hitResult.getBlockPos();
			ItemStack is = player.getItemInHand(hand);
			if (is.getItem() instanceof PlatformItem l)
				return l.onRightClick(player, is, pos, hand);
			return InteractionResult.PASS;
		});
		UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, rl);

		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, entity) -> {
			if (entity != null) {
				BlockFilterComponent comp = StorageModComponents.BLOCK_FILTER.getNullable(entity);
				if (comp != null) {
					comp.remove(world, pos);
				}
			}
		});

		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, w) -> {
			if (be instanceof OnLoadListener l)
				w.getServer().schedule(new TickTask(0, () -> {
					if (!be.isRemoved()) l.onLoad();
				}));
		});

		StorageMod.polymorph = FabricLoader.getInstance().isModLoaded("polymorph");

		configHolder.registerSaveListener((a, b) -> {
			LOADED_CONFIG.fill(SERVER_CONFIG);
			return InteractionResult.PASS;
		});

		MultiblockInventoryAPI.EVENT.register(VanillaMultiblockInventories::checkChest);
	}
}
