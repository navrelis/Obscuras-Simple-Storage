package com.obscura.storage.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import com.obscura.storage.Content;
import com.obscura.storage.block.InventoryCableBlock;
import com.obscura.storage.block.entity.CraftingTerminalBlockEntity;
import com.obscura.storage.block.entity.FilteredInventoryCableConnectorBlockEntity;
import com.obscura.storage.block.entity.InventoryCableConnectorBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.block.entity.WorkshopTerminalBlockEntity;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.BlockFilterData;
import com.obscura.storage.inventory.RemoteConnections;
import com.obscura.storage.util.Priority;

/**
 * Block entities and saved data exactly as version 6.3.0 wrote them (dumped from a run of tag {@code p1-base};
 * Fabric and Forge write the same), loaded by this version: every value is there, and saving again writes the same.
 * Same file in both loaders' gametest sources.
 */
public final class SavedBy630Checks {
	private SavedBy630Checks() {}

	private static final String CONNECTOR = "{id:\"simple_storage_remastered:inventory_connector\",x:100,y:64,z:-20}";
	private static final String CABLE_CONNECTOR = "{id:\"simple_storage_remastered:inventory_cable_connector\",x:100,y:64,z:-20}";
	private static final String CABLE_CONNECTOR_CHANNEL = "{channel:[I;1594632766,461196373,-1710212053,437231245],id:\"simple_storage_remastered:inventory_cable_connector\",x:100,y:64,z:-20}";
	private static final String CABLE_CONNECTOR_FRAMED = "{block:{Name:\"simple_storage_remastered:inventory_cable\",Properties:{down:\"false\",east:\"true\",north:\"false\",south:\"false\",up:\"false\",waterlogged:\"false\",west:\"false\"}},channel:[I;1594632766,461196373,-1710212053,437231245],id:\"simple_storage_remastered:inventory_cable_connector\",x:100,y:64,z:-20}";
	private static final String CABLE_CONNECTOR_FILTERED = "{filter:[{Count:1b,id:\"minecraft:diamond\"},{Count:1b,id:\"minecraft:diamond_sword\",tag:{Damage:12,Enchantments:[{id:\"minecraft:sharpness\",lvl:5s}],display:{Name:'{\"text\":\"Cutter\"}'}}}],id:\"simple_storage_remastered:inventory_cable_connector_filtered\",x:100,y:64,z:-20}";
	private static final String STORAGE_TERMINAL = "{id:\"simple_storage_remastered:storage_terminal\",sort:1234567,x:100,y:64,z:-20}";
	private static final String CRAFTING_TERMINAL = "{CraftingTable:[{Count:33b,Slot:0b,id:\"minecraft:oak_log\"},{Count:1b,Slot:8b,id:\"minecraft:diamond_sword\",tag:{Damage:12,Enchantments:[{id:\"minecraft:sharpness\",lvl:5s}],display:{Name:'{\"text\":\"Cutter\"}'}}}],id:\"simple_storage_remastered:crafting_terminal\",sort:257,x:100,y:64,z:-20}";
	private static final String WORKSHOP_TERMINAL = "{Bookshelves:{Items:[{Count:15b,Slot:0b,id:\"minecraft:bookshelf\"}]},CraftingTable:[{Count:2b,Slot:4b,id:\"minecraft:stick\"}],Upgrades:{Items:[{Count:1b,Slot:0b,id:\"minecraft:anvil\"},{Count:1b,Slot:5b,id:\"minecraft:enchanting_table\"}]},id:\"simple_storage_remastered:workshop_terminal\",sort:3,x:100,y:64,z:-20}";
	private static final String RC = "{connections:[{id:[I;-1825843235,1220363704,-1639152383,-786275140],name:\"Main base\",owner:[I;-459582249,-319206145,-1414552290,1617090332],owner_name:\"test-mock-player\",public:1b},{id:[I;405782978,51463883,-1396582553,-1212733394],name:\"Secret \u00a76vault\",owner:[I;-459582249,-319206145,-1414552290,1617090332],owner_name:\"test-mock-player\",public:0b}]}";
	private static final String BLOCK_FILTERS = "{filters:[{data:{connected:[{x:0,y:0,z:0}],keepLast:0b,priority:0,side:\"down\",skip:1b},dim:\"minecraft:overworld\",x:-7,y:-60,z:300},{data:{connected:[{x:0,y:0,z:0}],filter:{Count:1b,id:\"minecraft:diamond_sword\",tag:{Damage:12,Enchantments:[{id:\"minecraft:sharpness\",lvl:5s}],display:{Name:'{\"text\":\"Cutter\"}'}}},keepLast:0b,priority:2,side:\"down\",skip:0b},dim:\"minecraft:overworld\",x:5,y:70,z:5},{data:{connected:[{x:1,y:0,z:0},{x:0,y:0,z:0}],filter:{Count:1b,id:\"simple_storage_remastered:item_filter\",tag:{Filter:[{Count:1b,id:\"minecraft:diamond\"},{Count:1b,id:\"simple_storage_remastered:storage_terminal\"}],allowlist:1b,matchNBT:0b}},keepLast:1b,priority:3,side:\"east\",skip:0b},dim:\"minecraft:overworld\",x:100,y:64,z:-20}]}";

	private static final UUID CHANNEL = UUID.fromString("5f0c2a3e-1b7d-4c55-9a10-3c2b1a0f9e8d");

	private static CompoundTag nbt(String snbt) {
		try {
			return TagParser.parseTag(snbt);
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException(snbt, e);
		}
	}

	/** Loads {@code snbt} like a chunk does and checks that saving it again gives the same. */
	private static <T extends BlockEntity> T load(GameTestHelper h, Block block, Class<T> type, String snbt) {
		CompoundTag tag = nbt(snbt);
		BlockEntity be = BlockEntity.loadStatic(new BlockPos(100, 64, -20), block.defaultBlockState(), tag.copy());
		GameTestUtil.assertTrue(h, be != null && be.getClass() == type, "loaded as " + be + " from " + snbt);
		CompoundTag again = be.saveWithFullMetadata();
		// A block entity without paint is loaded as painted with air and writes that, also in 6.3.0
		if (!tag.contains("block") && again.getCompound("block").getString("Name").equals("minecraft:air"))again.remove("block");
		GameTestUtil.eq(again, tag, "saved again");
		return type.cast(be);
	}

	private static void assertSword(GameTestHelper h, ItemStack s) {
		GameTestUtil.assertTrue(h, s.is(Items.DIAMOND_SWORD) && s.getCount() == 1, "sword: " + s);
		GameTestUtil.eq(s.getDamageValue(), 12, "damage");
		GameTestUtil.eq(s.getHoverName().getString(), "Cutter", "name");
		GameTestUtil.eq(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, s), 5, "sharpness");
	}

	private static void assertStack(GameTestHelper h, ItemStack s, ItemStack expected) {
		GameTestUtil.assertTrue(h, ItemStack.matches(s, expected), "expected " + expected + ", got " + s);
	}

	public static void checkConnectors(GameTestHelper h) {
		load(h, Content.connector.get(), InventoryConnectorBlockEntity.class, CONNECTOR);

		InventoryCableConnectorBlockEntity c = load(h, Content.invCableConnector.get(), InventoryCableConnectorBlockEntity.class, CABLE_CONNECTOR);
		GameTestUtil.assertTrue(h, c.getChannel() == null, "channel without one saved");
		c = load(h, Content.invCableConnector.get(), InventoryCableConnectorBlockEntity.class, CABLE_CONNECTOR_CHANNEL);
		GameTestUtil.eq(c.getChannel(), CHANNEL, "channel");
		c = load(h, Content.invCableConnectorFramed.get(), InventoryCableConnectorBlockEntity.class, CABLE_CONNECTOR_FRAMED);
		GameTestUtil.eq(c.getChannel(), CHANNEL, "channel of the framed connector");
		GameTestUtil.eq(c.getPaintedBlockState(), Content.invCable.get().defaultBlockState().setValue(InventoryCableBlock.EAST, true), "paint");

		FilteredInventoryCableConnectorBlockEntity f = load(h, Content.invCableConnectorFiltered.get(), FilteredInventoryCableConnectorBlockEntity.class, CABLE_CONNECTOR_FILTERED);
		ListTag items = f.saveWithoutMetadata().getList("filter", Tag.TAG_COMPOUND);
		GameTestUtil.eq(items.size(), 2, "filter items of the Filtered Connector");
		assertStack(h, ItemStack.of(items.getCompound(0)), new ItemStack(Items.DIAMOND));
		assertSword(h, ItemStack.of(items.getCompound(1)));
	}

	public static void checkTerminals(GameTestHelper h) {
		StorageTerminalBlockEntity t = load(h, Content.terminal.get(), StorageTerminalBlockEntity.class, STORAGE_TERMINAL);
		GameTestUtil.eq(t.getSorting(), 1234567, "sorting");

		CraftingTerminalBlockEntity c = load(h, Content.craftingTerminal.get(), CraftingTerminalBlockEntity.class, CRAFTING_TERMINAL);
		GameTestUtil.eq(c.getSorting(), 257, "sorting of the crafting terminal");
		assertStack(h, c.getCraftingInv().getItem(0), new ItemStack(Items.OAK_LOG, 33));
		for (int i = 1; i < 8; i++)GameTestUtil.assertTrue(h, c.getCraftingInv().getItem(i).isEmpty(), "crafting slot " + i);
		assertSword(h, c.getCraftingInv().getItem(8));

		WorkshopTerminalBlockEntity w = load(h, Content.workshopTerminal.get(), WorkshopTerminalBlockEntity.class, WORKSHOP_TERMINAL);
		GameTestUtil.eq(w.getSorting(), 3, "sorting of the workshop terminal");
		assertStack(h, w.getCraftingInv().getItem(4), new ItemStack(Items.STICK, 2));
		assertStack(h, w.getUpgrades().getItem(0), new ItemStack(Items.ANVIL));
		for (int i = 1; i < 5; i++)GameTestUtil.assertTrue(h, w.getUpgrades().getItem(i).isEmpty(), "upgrade slot " + i);
		assertStack(h, w.getUpgrades().getItem(5), new ItemStack(Items.ENCHANTING_TABLE));
		assertStack(h, w.getBookshelves().getItem(0), new ItemStack(Items.BOOKSHELF, 15));
	}

	/** {@code <world>/data/simple_storage_remastered_rc.dat} and {@code simple_storage_remastered_block_filters.dat}. */
	public static void checkSavedData(GameTestHelper h) {
		Path dir = null;
		try {
			dir = Files.createTempDirectory("obscura-630-data");
			write(dir, "simple_storage_remastered_rc", RC);
			write(dir, "simple_storage_remastered_block_filters", BLOCK_FILTERS);
			DimensionDataStorage storage = new DimensionDataStorage(dir.toFile(), h.getLevel().getServer().getFixerUpper());

			RemoteConnections rc = RemoteConnections.load(storage);
			ListTag saved = nbt(RC).getList("connections", Tag.TAG_COMPOUND);
			UUID owner = saved.getCompound(0).getUUID("owner");
			assertChannel(h, rc.getChannel(saved.getCompound(0).getUUID("id")), "Main base", true, owner);
			assertChannel(h, rc.getChannel(saved.getCompound(1).getUUID("id")), "Secret \u00a76vault", false, owner);
			assertSameEntries(rc, RC, "connections");

			BlockFilterData data = BlockFilterData.load(storage);
			var level = h.getLevel().getServer().overworld();
			BlockPos main = new BlockPos(100, 64, -20);
			BlockFilter f = data.getFilterAt(level, main, false);
			GameTestUtil.eq(Set.copyOf(f.getConnectedBlocks()), Set.of(main, main.east()), "connected blocks");
			GameTestUtil.assertTrue(h, data.findContaining(level, main.east()) == f, "the second block is not covered");
			GameTestUtil.eq(f.getSide(), Direction.EAST, "side");
			GameTestUtil.eq(f.getPriority(), Priority.HIGH, "priority");
			GameTestUtil.assertTrue(h, f.isKeepLast() && !f.skip(), "keep last, skip");
			assertStack(h, f.filter.getItem(0), GameTestUtil.itemFilter(Items.DIAMOND, Content.terminal.get().asItem()));

			f = data.getFilterAt(level, new BlockPos(-7, -60, 300), false);
			GameTestUtil.assertTrue(h, f.skip() && !f.isKeepLast() && f.filter.getItem(0).isEmpty(), "skipped block");
			GameTestUtil.eq(f.getPriority(), Priority.LOWEST, "priority of the skipped block");
			GameTestUtil.eq(f.getSide(), Direction.DOWN, "side of the skipped block");

			f = data.getFilterAt(level, new BlockPos(5, 70, 5), false);
			assertSword(h, f.filter.getItem(0));
			GameTestUtil.eq(f.getPriority(), Priority.NORMAL, "priority of the third filter");
			assertSameEntries(data, BLOCK_FILTERS, "filters");
		} catch (IOException e) {
			throw new RuntimeException(e);
		} finally {
			LegacyMigrationChecks.delete(dir);
		}
	}

	private static void write(Path dir, String name, String snbt) throws IOException {
		CompoundTag root = new CompoundTag();
		root.put("data", nbt(snbt));
		root.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
		NbtIo.writeCompressed(root, dir.resolve(name + ".dat").toFile());
	}

	private static void assertChannel(GameTestHelper h, RemoteConnections.Channel c, String name, boolean pub, UUID owner) {
		GameTestUtil.assertTrue(h, c != null, "channel lost: " + name);
		GameTestUtil.eq(c.displayName, name, "channel name");
		GameTestUtil.eq(c.publicChannel, pub, "public flag of " + name);
		GameTestUtil.eq(c.owner, owner, "owner of " + name);
		GameTestUtil.eq(c.ownerName, "test-mock-player", "owner name of " + name);
	}

	/** Saving again writes the same entries; their order (and that of the connected blocks) is the order of a hash map. */
	private static void assertSameEntries(SavedData data, String snbt, String list) {
		CompoundTag again = data.save(new CompoundTag());
		GameTestUtil.eq(again.getAllKeys(), Set.of(list), "keys");
		GameTestUtil.eq(entries(again, list), entries(nbt(snbt), list), list + " saved again");
	}

	private static Set<Object> entries(CompoundTag tag, String list) {
		Set<Object> out = new java.util.HashSet<>();
		for (Tag t : tag.getList(list, Tag.TAG_COMPOUND)) {
			CompoundTag c = ((CompoundTag) t).copy();
			if (c.contains("data")) {
				out.add(java.util.Map.entry(c.getInt("x"), Set.copyOf(c.getCompound("data").getList("connected", Tag.TAG_COMPOUND))));
				c.getCompound("data").remove("connected");
			}
			out.add(c);
		}
		return out;
	}
}
