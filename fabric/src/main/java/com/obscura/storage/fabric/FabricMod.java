package com.obscura.storage.fabric;

import com.obscura.storage.util.WorldStates;
import com.obscura.storage.util.TickerUtil.OnLoadListener;
import com.obscura.storage.inventory.VanillaMultiblockInventories;
import com.obscura.storage.api.MultiblockInventoryAPI;
import net.minecraft.server.TickTask;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.StorageTags;
import com.obscura.storage.fabric.service.FabricRegistryHelper;
import com.obscura.storage.Config;

import java.io.IOException;
import java.io.OutputStreamWriter;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import com.obscura.storage.doctor.DoctorCommand;
import com.obscura.storage.doctor.NetworkDoctor;
import com.obscura.storage.tidy.TidyManager;
import com.obscura.storage.item.ILeftClickListener;
import com.obscura.storage.item.InventoryConfiguratorItem;
import com.obscura.storage.inventory.BlockFilterData;
import com.obscura.storage.util.BuildersReach;
import com.obscura.storage.util.ConditionSnapshots;
import com.obscura.storage.inventory.FrameLabels;

import io.netty.buffer.ByteBufOutputStream;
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
		// A config file of an older version (config/obscuras_storage.json or toms_storage.json) moves to the new name first
		LegacyConfigFiles.migrate(FabricLoader.getInstance().getConfigDir());
		return AutoConfig.register(FabricConfig.class, GsonConfigSerializer::new);
	}

	@SuppressWarnings("unchecked")
	@Override
	public void onInitialize() {
		StorageMod.LOGGER.info("Simple Storage Remastered setup starting");
		Content.init();

		FabricRegistryHelper.runRegistration();

		FabricItemStorages.register();
		FabricFluidStorages.register();

		ResourceLocation leftClickId = StorageMod.id("left_click_item_on_block");
		AttackBlockCallback.EVENT.register(leftClickId, (player, world, hand, pos, direction) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (stack.getItem() instanceof ILeftClickListener listener) {
				if (listener.onLeftClick(stack, pos, player)) {
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
		AttackBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, leftClickId);

		// Runs before the block's use and the item's useOn (Basic Inventory Hopper mode/amount)
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> InventoryConfiguratorItem.onRightClickBlock(player, world, hand, hit.getBlockPos()));

		FabricNetwork.register();

		// A block filter goes with its block: drop its filter item and forget it when a player breaks the block.
		// (Other ways of removing the block are caught by the next inventory connector scan.)
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
			if(!world.isClientSide)BlockFilterData.get(world).onBlockRemoved(world, pos);
		});

		// Builder's Reach
		ServerTickEvents.END_SERVER_TICK.register(BuildersReach::tickRestock);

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
			FriendlyByteBuf packet = PacketByteBufs.create();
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
		});
		// The Condition Filter caches fuel and smelting recipe item sets, refresh them with the datapacks.
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (success)ConditionSnapshots.reload(server);
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, w) -> {
			if (be instanceof OnLoadListener l)
				w.getServer().tell(new TickTask(0, () -> {
					if (!be.isRemoved()) l.onLoad();
				}));
		});

		MultiblockInventoryAPI.EVENT.register(VanillaMultiblockInventories::checkChest);
		MultiblockInventoryAPI.EVENT.register(VanillaMultiblockInventories::checkConfigured);

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ConditionSnapshots.clear());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WorldStates.clearWorldStates());
		// Nothing of a closed world may survive into the next one
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			NetworkDoctor.clear();
			FrameLabels.clear();
			TidyManager.clear();
		});
		// Network Doctor: /simple_storage_remastered doctor ...
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> DoctorCommand.register(dispatcher));

		StorageTags.init();

		StorageMod.polymorph = FabricLoader.getInstance().isModLoaded("polymorph");
		configHolder.registerSaveListener((a, b) -> {
			LOADED_CONFIG.fill(SERVER_CONFIG);
			return InteractionResult.PASS;
		});
	}
}
