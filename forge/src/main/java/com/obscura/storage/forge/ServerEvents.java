package com.obscura.storage.forge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.TickEvent;

import net.minecraftforge.registries.MissingMappingsEvent;

import com.obscura.storage.Config;
import com.obscura.storage.StorageMod;
import com.obscura.storage.doctor.DoctorCommand;
import com.obscura.storage.doctor.NetworkDoctor;
import com.obscura.storage.inventory.FrameLabels;
import com.obscura.storage.inventory.PlatformInventoryAccess;
import com.obscura.storage.inventory.filter.TagFilter;
import com.obscura.storage.item.ILeftClickListener;
import com.obscura.storage.migration.LegacyBlockFilters;
import com.obscura.storage.migration.LegacyItemComponents;
import com.obscura.storage.tidy.TidyManager;
import com.obscura.storage.util.BuildersReach;
import com.obscura.storage.util.WorldStates;

/** Game bus events, the Forge counterparts of the Fabric callbacks registered in StorageMod. */
@Mod.EventBusSubscriber(modid = StorageMod.modid)
public class ServerEvents {

	/** A broken block drops the filter item of its Inventory Configurator filter (Fabric: PlayerBlockBreakEvents.AFTER). */
	@SubscribeEvent(priority = Priority.LOWEST)
	public static void onBlockBreak(BreakEvent event) {
		if (!(event.getLevel() instanceof Level level) || level.isClientSide())return;
		PlatformInventoryAccess.removeBlockFilterAt(level, event.getPos());
	}

	@SubscribeEvent(priority = Priority.LOW)
	public static boolean onLeftClick(LeftClickBlock event) {
		if (event.getEntity().level().isClientSide())return false;
		ItemStack is = event.getEntity().getItemInHand(InteractionHand.MAIN_HAND);
		if (is.getItem() instanceof ILeftClickListener l) {
			if (l.onLeftClick(is, event.getPos(), event.getEntity()))
				return true;
		}
		return false;
	}

	/** A world server config override written under the old mod id, see LegacyConfigFiles. */
	@SubscribeEvent
	public static void onServerAboutToStart(ServerAboutToStartEvent event) {
		LegacyConfigFiles.migrateWorld(event.getServer());
		// Worlds upgraded from Minecraft 1.20.1: before any world or player data is read
		LegacyItemComponents.setRegistries(event.getServer().registryAccess());
		LegacyBlockFilters.load(event.getServer().getWorldPath(LevelResource.ROOT).resolve("data"));
	}

	@SubscribeEvent
	public static void onServerStarting(ServerStartingEvent event) {
		// Every mod's blocks are registered by now
		Config.get().invalidateBlockedBlocks();
	}

	/** Nothing of a closed world may survive into the next one (integrated server: same JVM). */
	@SubscribeEvent
	public static void onServerStopping(ServerStoppingEvent event) {
		WorldStates.clearWorldStates();
		NetworkDoctor.clear();
		FrameLabels.clear();
		TidyManager.clear();
	}

	/** After every chunk was saved: the 1.20.1 filters that are safe in their chunks leave their file. */
	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		LegacyBlockFilters.save();
		LegacyItemComponents.setRegistries(null);
	}

	/** Network Doctor: /simple_storage_remastered doctor ... (Fabric: CommandRegistrationCallback). */
	@SubscribeEvent
	public static void onRegisterCommands(RegisterCommandsEvent event) {
		DoctorCommand.register(event.getDispatcher());
	}

	/** Tag contents change in place on /reload; tag filters cache their resolved item sets. */
	@SubscribeEvent
	public static void onTagsUpdated(TagsUpdatedEvent event) {
		TagFilter.onTagsReloaded();
	}

	/** Builder's Reach: Restock, end of every server tick. */
	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
		BuildersReach.tickRestock(event.server());
		FrameLabels.tick(event.server());
		// Tidy: the running jobs, a bounded slice of work per network and tick
		TidyManager.tick(event.server());
	}

	/** Frame Labels: glow item frames are indexed by the block they hang on (Fabric: ServerEntityEvents.ENTITY_LOAD). */
	@SubscribeEvent(priority = Priority.LOWEST)
	public static void onEntityJoin(EntityJoinLevelEvent event) {
		FrameLabels.onEntityLoad(event.getEntity(), event.getLevel());
	}

	/** Also fired when a frame is broken or its chunk unloads (Fabric: ServerEntityEvents.ENTITY_UNLOAD). */
	@SubscribeEvent
	public static void onEntityLeave(EntityLeaveLevelEvent event) {
		FrameLabels.onEntityUnload(event.getEntity(), event.getLevel());
	}

	/** A player puts an item into a glow frame or rotates it (Fabric: UseEntityCallback). */
	@SubscribeEvent(priority = Priority.LOWEST)
	public static void onEntityInteract(PlayerInteractEvent.EntityInteractSpecific event) {
		FrameLabels.onFrameInteract(event.getEntity(), event.getTarget());
	}

		@SubscribeEvent
	public static void onMissingMappings(MissingMappingsEvent event) {
		LegacyRegistryAliases.onMissingMappings(event);
	}

	/** A player knocks the item out of a glow frame (Fabric: AttackEntityCallback). */
	@SubscribeEvent(priority = Priority.LOWEST)
	public static void onAttackEntity(AttackEntityEvent event) {
		FrameLabels.onFrameInteract(event.getEntity(), event.getTarget());
	}

	/** Inventory Configurator filters of a world upgraded from Minecraft 1.20.1 (Fabric: ServerChunkEvents.CHUNK_LOAD). */
	@SubscribeEvent
	public static void onChunkLoaded(ChunkEvent.Load event) {
		if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk)
			LegacyBlockFilters.onChunkLoaded(level, chunk);
	}
}
