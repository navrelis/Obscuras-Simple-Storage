package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestHelpers.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.neoforged.neoforge.common.NeoForge;

import com.obscura.storage.neoforge.service.NeoForgeRegistryHelper;
import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.BlockFilter;

/**
 * NeoForge only: an Inventory Configurator filter saved by the Fabric build (Cardinal Components NBT)
 * is read back, and a NeoForge save carries that NBT too, see FabricDataCompat.
 */
public class FabricCompatGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
	public void blockFilterSurvivesLoaderSwitch(GameTestHelper h) {
		BlockPos src = new BlockPos(2, 2, 2);
		BlockPos dst = new BlockPos(5, 2, 5);
		h.setBlock(src, Content.connector.get());
		BlockFilter f = BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(src));
		assertTrue(h, f != null, "no block filter at the connector");
		f.setKeepLast(true);
		f.setSkip(true);
		f.setSide(Direction.EAST);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));

		var reg = h.getLevel().registryAccess();
		BlockEntity srcBe = blockEntity(h, src);
		CompoundTag tag = srcBe.saveWithFullMetadata(reg);
		// NeoForge -> Fabric: the save carries the CCA entry the Fabric build reads
		CompoundTag cca = tag.getCompoundOrEmpty("cardinal_components").getCompoundOrEmpty("simple_storage_remastered:block_filter");
		assertTrue(h, cca.getCompound("data").isPresent(), "save lacks cardinal_components/simple_storage_remastered:block_filter/data: " + tag);

		// Fabric -> NeoForge: a save without NeoForge's attachment, like the Fabric build writes it
		tag.remove("neoforge:attachments");
		h.setBlock(dst, Content.connector.get());
		BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(dst), h.getBlockState(dst), tag, reg);
		assertTrue(h, loaded != null && loaded.hasData(NeoForgeRegistryHelper.BLOCK_FILTER), "the Fabric block filter was not read");
		BlockFilter g = loaded.getData(NeoForgeRegistryHelper.BLOCK_FILTER).getFilter();
		assertTrue(h, g.isKeepLast(), "keep last lost");
		assertTrue(h, g.skip(), "skip lost");
		assertValueEqual(h, g.getSide(), Direction.EAST, "side");
		ItemStack fi = g.filter.getItem(0);
		assertTrue(h, fi.is(Content.itemFilter.get()), "filter item lost: " + fi);

		// The block entity's own NeoForge attachment wins over the CCA copy
		CompoundTag both = srcBe.saveWithFullMetadata(reg);
		both.getCompoundOrEmpty("cardinal_components").getCompoundOrEmpty("simple_storage_remastered:block_filter").getCompoundOrEmpty("data").putBoolean("keepLast", false);
		BlockEntity loaded2 = BlockEntity.loadStatic(h.absolutePos(dst), h.getBlockState(dst), both, reg);
		assertTrue(h, loaded2 != null && loaded2.getData(NeoForgeRegistryHelper.BLOCK_FILTER).getFilter().isKeepLast(), "the attachment must win over the CCA copy");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
	public void vanillaChestBlockFilterSurvivesLoaderSwitch(GameTestHelper h) {
		// The Fabric build registers the filter component on every block entity, so a filter on a vanilla chest
		// is part of a Fabric chunk as cardinal_components, and a NeoForge chunk must carry it too. Vanilla block
		// entities have no hook of their own: it goes through the chunk NBT (SerializableChunkDataMixin, FabricDataCompat).
		BlockPos src = new BlockPos(2, 2, 2);
		h.setBlock(src, Blocks.CHEST);
		BlockPos abs = h.absolutePos(src);
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), abs);
		assertTrue(h, f != null, "no block filter at the chest");
		f.setSkip(true);
		f.setKeepLast(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));

		var reg = h.getLevel().registryAccess();
		LevelChunk chunk = h.getLevel().getChunkAt(abs);
		// NeoForge -> Fabric: the saved chunk carries the CCA entry next to the attachment
		CompoundTag chunkTag = SerializableChunkData.copyOf(h.getLevel(), chunk).write();
		CompoundTag entry = blockEntityTag(chunkTag, abs);
		assertTrue(h, entry != null, "chest missing from the chunk NBT: " + chunkTag.getListOrEmpty("block_entities"));
		CompoundTag cca = entry.getCompoundOrEmpty("cardinal_components").getCompoundOrEmpty("simple_storage_remastered:block_filter");
		assertTrue(h, cca.getCompound("data").isPresent(), "chunk lacks cardinal_components/simple_storage_remastered:block_filter/data for the chest: " + entry);

		// Fabric -> NeoForge: a chunk written by the Fabric build has no attachment
		entry.remove("neoforge:attachments");
		SerializableChunkData.parse(h.getLevel(), h.getLevel().palettedContainerFactory(), chunkTag);
		assertTrue(h, entry.getCompoundOrEmpty("neoforge:attachments").getCompound("simple_storage_remastered:block_filter").isPresent(), "the Fabric filter was not turned into the attachment: " + entry);
		BlockEntity loaded = BlockEntity.loadStatic(abs, Blocks.CHEST.defaultBlockState(), entry, reg);
		assertTrue(h, loaded != null && loaded.hasData(NeoForgeRegistryHelper.BLOCK_FILTER), "the Fabric block filter of the chest was not read");
		BlockFilter g = loaded.getData(NeoForgeRegistryHelper.BLOCK_FILTER).getFilter();
		assertTrue(h, g.skip() && g.isKeepLast(), "skip or keep last lost");
		assertTrue(h, g.filter.getItem(0).is(Content.itemFilter.get()), "filter item lost");
		h.succeed();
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
