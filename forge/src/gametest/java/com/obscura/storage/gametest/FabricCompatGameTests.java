package com.obscura.storage.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.BlockFilter;

/**
 * Forge only: an Inventory Configurator filter saved by the Fabric build (Cardinal Components NBT)
 * is read back, and a Forge save carries that NBT too, see FabricDataCompat.
 */
@GameTestNamespace(StorageMod.modid)
public class FabricCompatGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;
	private static final String KEY = "simple_storage_remastered:block_filter";

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void blockFilterSurvivesLoaderSwitch(GameTestHelper h) {
		BlockPos src = new BlockPos(2, 2, 2);
		BlockPos dst = new BlockPos(5, 2, 5);
		h.setBlock(src, Content.connector.get());
		BlockFilter f = BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(src));
		GameTestHelpers.assertTrue(h, f != null, "no block filter at the connector");
		f.setKeepLast(true);
		f.setSkip(true);
		f.setSide(Direction.EAST);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));

		var reg = h.getLevel().registryAccess();
		BlockEntity srcBe = GameTestHelpers.blockEntity(h, src);
		CompoundTag tag = srcBe.saveWithFullMetadata(reg);
		// Forge -> Fabric and NeoForge: the save carries the CCA entry both read
		CompoundTag cca = tag.getCompoundOrEmpty("cardinal_components").getCompoundOrEmpty(KEY);
		GameTestHelpers.assertTrue(h, cca.getCompound("data").isPresent(), "save lacks cardinal_components/" + KEY + "/data: " + tag);
		GameTestHelpers.assertTrue(h, tag.getCompoundOrEmpty("ForgeCaps").getCompound(KEY).isPresent(), "save lacks ForgeCaps/" + KEY + ": " + tag);
		h.setBlock(dst, Content.connector.get());

		// Forge's own round trip: ForgeCaps alone
		CompoundTag own = tag.copy();
		own.remove("cardinal_components");
		assertFilter(h, BlockEntity.loadStatic(h.absolutePos(dst), h.getBlockState(dst), own, reg), "ForgeCaps");

		// Fabric -> Forge: a save without ForgeCaps, like the Fabric build writes it
		tag.remove("ForgeCaps");
		assertFilter(h, BlockEntity.loadStatic(h.absolutePos(dst), h.getBlockState(dst), tag, reg), "the Fabric entry");

		// The block entity's own ForgeCaps wins over the CCA copy
		CompoundTag both = srcBe.saveWithFullMetadata(reg);
		both.getCompoundOrEmpty("cardinal_components").getCompoundOrEmpty(KEY).getCompoundOrEmpty("data").putBoolean("keepLast", false);
		BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(dst), h.getBlockState(dst), both, reg);
		GameTestHelpers.assertTrue(h, loaded != null && GameTestUtil.storedFilter(loaded).isKeepLast(), "ForgeCaps must win over the CCA copy");
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void noForgeCapsEntryWithoutFilter(GameTestHelper h) {
		BlockPos connector = new BlockPos(2, 2, 2);
		BlockPos chest = new BlockPos(5, 2, 5);
		h.setBlock(connector, Content.connector.get());
		h.setBlock(chest, Blocks.CHEST);
		var reg = h.getLevel().registryAccess();
		for (BlockPos pos : new BlockPos[] {connector, chest}) {
			BlockEntity be = GameTestHelpers.blockEntity(h, pos);
			CompoundTag tag = be.saveWithFullMetadata(reg);
			GameTestHelpers.assertTrue(h, !tag.contains("ForgeCaps"), "save without a filter has ForgeCaps: " + tag);
			BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), h.absolutePos(pos));
			GameTestHelpers.assertTrue(h, f != null, "no block filter at " + pos);
			f.setSkip(true);
			tag = be.saveWithFullMetadata(reg);
			GameTestHelpers.assertTrue(h, tag.getCompoundOrEmpty("ForgeCaps").getCompound(KEY).isPresent(), "a set filter is not saved: " + tag);
			BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(pos), h.getBlockState(pos), tag, reg);
			BlockFilter g = loaded == null ? null : GameTestUtil.storedFilter(loaded);
			GameTestHelpers.assertTrue(h, g != null && g.skip(), "the filter was not loaded: " + tag);
		}
		h.succeed();
	}

	private static void assertFilter(GameTestHelper h, BlockEntity loaded, String from) {
		BlockFilter g = loaded == null ? null : GameTestUtil.storedFilter(loaded);
		GameTestHelpers.assertTrue(h, g != null, "the block filter was not read from " + from);
		GameTestHelpers.assertTrue(h, g.isKeepLast(), "keep last lost from " + from);
		GameTestHelpers.assertTrue(h, g.skip(), "skip lost from " + from);
		GameTestHelpers.assertValueEqual(h, g.getSide(), Direction.EAST, "side from " + from);
		ItemStack fi = g.filter.getItem(0);
		GameTestHelpers.assertTrue(h, fi.is(Content.itemFilter.get()), "filter item lost from " + from + ": " + fi);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void vanillaChestBlockFilterSurvivesLoaderSwitch(GameTestHelper h) {
		// The Fabric build registers the filter component on every block entity, so a filter on a vanilla chest
		// is part of a Fabric chunk as cardinal_components, and a Forge chunk must carry it too. Vanilla block
		// entities have no hook of their own: it goes through the chunk NBT (SerializableChunkDataMixin, FabricDataCompat).
		BlockPos src = new BlockPos(2, 2, 2);
		h.setBlock(src, Blocks.CHEST);
		BlockPos abs = h.absolutePos(src);
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), abs);
		GameTestHelpers.assertTrue(h, f != null, "no block filter at the chest");
		f.setSkip(true);
		f.setKeepLast(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));

		var reg = h.getLevel().registryAccess();
		LevelChunk chunk = h.getLevel().getChunkAt(abs);
		// Forge -> Fabric and NeoForge: the saved chunk carries the CCA entry next to ForgeCaps
		CompoundTag chunkTag = SerializableChunkData.copyOf(h.getLevel(), chunk).write();
		CompoundTag entry = blockEntityTag(chunkTag, abs);
		GameTestHelpers.assertTrue(h, entry != null, "chest missing from the chunk NBT: " + chunkTag.getListOrEmpty("block_entities"));
		CompoundTag cca = entry.getCompoundOrEmpty("cardinal_components").getCompoundOrEmpty(KEY);
		GameTestHelpers.assertTrue(h, cca.getCompound("data").isPresent(), "chunk lacks cardinal_components/" + KEY + "/data for the chest: " + entry);
		CompoundTag data = cca.getCompoundOrEmpty("data").copy();

		// Fabric -> Forge: a chunk written by the Fabric build has no ForgeCaps
		entry.remove("ForgeCaps");
		SerializableChunkData.parse(h.getLevel(), PalettedContainerFactory.create(h.getLevel().registryAccess()), chunkTag);
		assertChestFilter(h, abs, entry, reg, "the Fabric entry");

		// NeoForge -> Forge: only NeoForge's attachment
		entry.remove("ForgeCaps");
		entry.remove("cardinal_components");
		CompoundTag attachments = new CompoundTag();
		attachments.put(KEY, data);
		entry.put("neoforge:attachments", attachments);
		SerializableChunkData.parse(h.getLevel(), PalettedContainerFactory.create(h.getLevel().registryAccess()), chunkTag);
		assertChestFilter(h, abs, entry, reg, "the NeoForge attachment");

		// An unfiltered block entity keeps no empty entry in the chunk
		BlockPos plain = new BlockPos(5, 2, 5);
		h.setBlock(plain, Blocks.CHEST);
		CompoundTag plainTag = blockEntityTag(SerializableChunkData.copyOf(h.getLevel(), h.getLevel().getChunkAt(h.absolutePos(plain))).write(), h.absolutePos(plain));
		GameTestHelpers.assertTrue(h, plainTag != null && !plainTag.contains("ForgeCaps"), "an unfiltered chest saves ForgeCaps: " + plainTag);
		h.succeed();
	}

	private static void assertChestFilter(GameTestHelper h, BlockPos abs, CompoundTag entry, HolderLookup.Provider reg, String from) {
		GameTestHelpers.assertTrue(h, entry.getCompoundOrEmpty("ForgeCaps").getCompound(KEY).isPresent(), from + " was not turned into ForgeCaps: " + entry);
		BlockEntity loaded = BlockEntity.loadStatic(abs, Blocks.CHEST.defaultBlockState(), entry, reg);
		GameTestHelpers.assertTrue(h, loaded != null && GameTestUtil.storedFilter(loaded) != null, "the block filter of the chest was not read from " + from);
		BlockFilter g = GameTestUtil.storedFilter(loaded);
		GameTestHelpers.assertTrue(h, g.skip() && g.isKeepLast(), "skip or keep last lost from " + from);
		GameTestHelpers.assertTrue(h, g.filter.getItem(0).is(Content.itemFilter.get()), "filter item lost from " + from);
	}

	private static CompoundTag blockEntityTag(CompoundTag chunkTag, BlockPos pos) {
		ListTag list = chunkTag.getListOrEmpty("block_entities");
		for (int i = 0; i < list.size(); i++) {
			CompoundTag t = list.getCompoundOrEmpty(i);
			if (t.getIntOr("x", 0) == pos.getX() && t.getIntOr("y", 0) == pos.getY() && t.getIntOr("z", 0) == pos.getZ())return t;
		}
		return null;
	}
}
