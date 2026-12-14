package com.obscura.storage.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.gametest.GameTestHolder;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.BlockFilter;

/**
 * Forge only: an Inventory Configurator filter saved by the Fabric build (Cardinal Components NBT)
 * is read back, and a Forge save carries that NBT too, see FabricDataCompat.
 */
@GameTestHolder(namespace = StorageMod.modid)
public class FabricCompatGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;
	private static final String KEY = "simple_storage_remastered:block_filter";

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
	public void blockFilterSurvivesLoaderSwitch(GameTestHelper h) {
		BlockPos src = new BlockPos(2, 2, 2);
		BlockPos dst = new BlockPos(5, 2, 5);
		h.setBlock(src, Content.connector.get());
		BlockFilter f = BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(src));
		h.assertTrue(f != null, "no block filter at the connector");
		f.setKeepLast(true);
		f.setSkip(true);
		f.setSide(Direction.EAST);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));

		var reg = h.getLevel().registryAccess();
		BlockEntity srcBe = h.getBlockEntity(src);
		CompoundTag tag = srcBe.saveWithFullMetadata(reg);
		// Forge -> Fabric and NeoForge: the save carries the CCA entry both read
		CompoundTag cca = tag.getCompound("cardinal_components").getCompound(KEY);
		h.assertTrue(cca.contains("data", Tag.TAG_COMPOUND), "save lacks cardinal_components/" + KEY + "/data: " + tag);
		h.assertTrue(tag.getCompound("ForgeCaps").contains(KEY, Tag.TAG_COMPOUND), "save lacks ForgeCaps/" + KEY + ": " + tag);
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
		both.getCompound("cardinal_components").getCompound(KEY).getCompound("data").putBoolean("keepLast", false);
		BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(dst), h.getBlockState(dst), both, reg);
		h.assertTrue(loaded != null && GameTestUtil.storedFilter(loaded).isKeepLast(), "ForgeCaps must win over the CCA copy");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
	public void noForgeCapsEntryWithoutFilter(GameTestHelper h) {
		BlockPos connector = new BlockPos(2, 2, 2);
		BlockPos chest = new BlockPos(5, 2, 5);
		h.setBlock(connector, Content.connector.get());
		h.setBlock(chest, Blocks.CHEST);
		var reg = h.getLevel().registryAccess();
		for (BlockPos pos : new BlockPos[] {connector, chest}) {
			BlockEntity be = h.getBlockEntity(pos);
			CompoundTag tag = be.saveWithFullMetadata(reg);
			h.assertTrue(!tag.contains("ForgeCaps"), "save without a filter has ForgeCaps: " + tag);
			BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), h.absolutePos(pos));
			h.assertTrue(f != null, "no block filter at " + pos);
			f.setSkip(true);
			tag = be.saveWithFullMetadata(reg);
			h.assertTrue(tag.getCompound("ForgeCaps").contains(KEY, Tag.TAG_COMPOUND), "a set filter is not saved: " + tag);
			BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(pos), h.getBlockState(pos), tag, reg);
			BlockFilter g = loaded == null ? null : GameTestUtil.storedFilter(loaded);
			h.assertTrue(g != null && g.skip(), "the filter was not loaded: " + tag);
		}
		h.succeed();
	}

	private static void assertFilter(GameTestHelper h, BlockEntity loaded, String from) {
		BlockFilter g = loaded == null ? null : GameTestUtil.storedFilter(loaded);
		h.assertTrue(g != null, "the block filter was not read from " + from);
		h.assertTrue(g.isKeepLast(), "keep last lost from " + from);
		h.assertTrue(g.skip(), "skip lost from " + from);
		h.assertValueEqual(g.getSide(), Direction.EAST, "side from " + from);
		ItemStack fi = g.filter.getItem(0);
		h.assertTrue(fi.is(Content.itemFilter.get()), "filter item lost from " + from + ": " + fi);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
	public void vanillaChestBlockFilterSurvivesLoaderSwitch(GameTestHelper h) {
		// The Fabric build registers the filter component on every block entity, so a filter on a vanilla chest
		// is part of a Fabric chunk as cardinal_components, and a Forge chunk must carry it too. Vanilla block
		// entities have no hook of their own: it goes through the chunk NBT (ChunkDataEvent, FabricDataCompat).
		BlockPos src = new BlockPos(2, 2, 2);
		h.setBlock(src, Blocks.CHEST);
		BlockPos abs = h.absolutePos(src);
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), abs);
		h.assertTrue(f != null, "no block filter at the chest");
		f.setSkip(true);
		f.setKeepLast(true);
		f.filter.setItem(0, GameTestUtil.itemFilter(Items.DIAMOND));

		var reg = h.getLevel().registryAccess();
		LevelChunk chunk = h.getLevel().getChunkAt(abs);
		// Forge -> Fabric and NeoForge: the saved chunk carries the CCA entry next to ForgeCaps
		CompoundTag chunkTag = ChunkSerializer.write(h.getLevel(), chunk);
		MinecraftForge.EVENT_BUS.post(new ChunkDataEvent.Save(chunk, h.getLevel(), chunkTag));
		CompoundTag entry = blockEntityTag(chunkTag, abs);
		h.assertTrue(entry != null, "chest missing from the chunk NBT: " + chunkTag.getList("block_entities", Tag.TAG_COMPOUND));
		CompoundTag cca = entry.getCompound("cardinal_components").getCompound(KEY);
		h.assertTrue(cca.contains("data", Tag.TAG_COMPOUND), "chunk lacks cardinal_components/" + KEY + "/data for the chest: " + entry);
		CompoundTag data = cca.getCompound("data").copy();

		// Fabric -> Forge: a chunk written by the Fabric build has no ForgeCaps
		entry.remove("ForgeCaps");
		MinecraftForge.EVENT_BUS.post(new ChunkDataEvent.Load(chunk, chunkTag, ChunkType.LEVELCHUNK));
		assertChestFilter(h, abs, entry, reg, "the Fabric entry");

		// NeoForge -> Forge: only NeoForge's attachment
		entry.remove("ForgeCaps");
		entry.remove("cardinal_components");
		CompoundTag attachments = new CompoundTag();
		attachments.put(KEY, data);
		entry.put("neoforge:attachments", attachments);
		MinecraftForge.EVENT_BUS.post(new ChunkDataEvent.Load(chunk, chunkTag, ChunkType.LEVELCHUNK));
		assertChestFilter(h, abs, entry, reg, "the NeoForge attachment");

		// An unfiltered block entity keeps no empty entry in the chunk
		BlockPos plain = new BlockPos(5, 2, 5);
		h.setBlock(plain, Blocks.CHEST);
		LevelChunk plainChunk = h.getLevel().getChunkAt(h.absolutePos(plain));
		CompoundTag plainChunkTag = ChunkSerializer.write(h.getLevel(), plainChunk);
		MinecraftForge.EVENT_BUS.post(new ChunkDataEvent.Save(plainChunk, h.getLevel(), plainChunkTag));
		CompoundTag plainTag = blockEntityTag(plainChunkTag, h.absolutePos(plain));
		h.assertTrue(plainTag != null && !plainTag.contains("ForgeCaps"), "an unfiltered chest saves ForgeCaps: " + plainTag);
		h.succeed();
	}

	private static void assertChestFilter(GameTestHelper h, BlockPos abs, CompoundTag entry, HolderLookup.Provider reg, String from) {
		h.assertTrue(entry.getCompound("ForgeCaps").contains(KEY, Tag.TAG_COMPOUND), from + " was not turned into ForgeCaps: " + entry);
		BlockEntity loaded = BlockEntity.loadStatic(abs, Blocks.CHEST.defaultBlockState(), entry, reg);
		h.assertTrue(loaded != null && GameTestUtil.storedFilter(loaded) != null, "the block filter of the chest was not read from " + from);
		BlockFilter g = GameTestUtil.storedFilter(loaded);
		h.assertTrue(g.skip() && g.isKeepLast(), "skip or keep last lost from " + from);
		h.assertTrue(g.filter.getItem(0).is(Content.itemFilter.get()), "filter item lost from " + from);
	}

	private static CompoundTag blockEntityTag(CompoundTag chunkTag, BlockPos pos) {
		ListTag list = chunkTag.getList("block_entities", Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag t = list.getCompound(i);
			if (t.getInt("x") == pos.getX() && t.getInt("y") == pos.getY() && t.getInt("z") == pos.getZ())return t;
		}
		return null;
	}
}
