package com.obscura.storage.gametest;

import net.minecraft.core.Registry;
import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegisterEvent;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.util.DoubleChests;
import com.obscura.storage.util.ItemLocator;

/**
 * Double chests whose short end touches a column of trims: all slots count, and the highlight finds both halves.
 * Vanilla chests, and chests of other mods that only give the slots of one half or are no vanilla chest class.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class DoubleChestGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY;
	private static final BlockPos CONNECTOR = new BlockPos(1, 2, 1);
	private static final BlockPos TERMINAL = new BlockPos(1, 3, 1);
	private static final BlockPos FIRST = new BlockPos(2, 2, 3);
	private static final BlockPos SECOND = new BlockPos(2, 2, 5);
	private static final List<BlockPos> HALVES = List.of(FIRST, FIRST.east(), SECOND, SECOND.east());

	private static Block HALF_CHEST, OTHER_CHEST;
	private static BlockEntityType<HalfChestBlockEntity> TYPE;

	private static ResourceLocation id(String name) {
		return new ResourceLocation("simple_storage_remastered_gametest", name);
	}

	/** Connector and terminal, and trims that touch the short end of both double chests. */
	private static void network(GameTestHelper h) {
		h.setBlock(CONNECTOR, Content.connector.get());
		for (int z = 2; z <= 5; z++)h.setBlock(new BlockPos(1, 2, z), Content.inventoryTrim.get());
		terminalAbove(h, TERMINAL);
	}

	/** One iron ingot in each half of two double chests of {@code block}. */
	private static void chests(GameTestHelper h, Block block) {
		BlockState base = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
		for (BlockPos left : List.of(FIRST, SECOND)) {
			h.setBlock(left, base.setValue(BlockStateProperties.CHEST_TYPE, ChestType.LEFT));
			h.setBlock(left.east(), base.setValue(BlockStateProperties.CHEST_TYPE, ChestType.RIGHT));
		}
		for (BlockPos p : HALVES)fill(h, p, new ItemStack(Items.IRON_INGOT));
	}

	private static void check(GameTestHelper h, int inventories, int iron) {
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		InventoryConnectorBlockEntity connector = (InventoryConnectorBlockEntity) h.getBlockEntity(CONNECTOR);
		h.succeedWhen(() -> {
			InventoryConnectorBlockEntity.UsageInfo usage = connector.getUsage();
			GameTestUtil.assertTrue(h, usage.all() == 4 * 27 && usage.free() == 4 * 27 - iron && usage.blocks() == inventories, "connector: " + usage);
			GameTestUtil.assertTrue(h, terminalCount(te, Items.IRON_INGOT) == iron, "iron in the terminal: " + terminalCount(te, Items.IRON_INGOT));
			GameTestUtil.assertTrue(h, te.getSlotCount() == 4 * 27, "slots in the terminal: " + te.getSlotCount());
			// What the client outlines: every position found, and the other half of its double chest
			Set<BlockPos> outlined = new HashSet<>();
			for (ItemLocator.Location l : ItemLocator.searchAll(te, h.getLevel()).located()) {
				outlined.add(l.pos());
				BlockPos other = DoubleChests.partner(h.getLevel(), l.pos(), h.getLevel().getBlockState(l.pos()));
				if (other != null)outlined.add(other);
			}
			Set<BlockPos> expected = new HashSet<>();
			for (BlockPos p : HALVES)expected.add(h.absolutePos(p));
			GameTestUtil.assertTrue(h, outlined.equals(expected), "outlined: " + outlined + ", expected " + expected);
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void vanillaDoubleChests(GameTestHelper h) {
		network(h);
		chests(h, Blocks.CHEST);
		check(h, 2, 4);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void chestsWithSlotsPerHalf(GameTestHelper h) {
		network(h);
		chests(h, HALF_CHEST);
		check(h, 4, 4);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void chestsOfAnotherClassWithSlotsPerHalf(GameTestHelper h) {
		network(h);
		chests(h, OTHER_CHEST);
		check(h, 4, 4);
	}

	/** A vanilla chest class whose block entity is no vanilla chest: each half only gives its own 27 slots. */
	private static class HalfChestBlock extends ChestBlock {

		HalfChestBlock() {
			super(BlockBehaviour.Properties.copy(Blocks.CHEST), () -> BlockEntityType.CHEST);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new HalfChestBlockEntity(pos, state);
		}
	}

	/** A chest that only shares the chest properties with the vanilla one. */
	private static class OtherChestBlock extends BaseEntityBlock {

		OtherChestBlock() {
			super(BlockBehaviour.Properties.copy(Blocks.CHEST));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.CHEST_TYPE);
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new HalfChestBlockEntity(pos, state);
		}
	}

	private static class HalfChestBlockEntity extends RandomizableContainerBlockEntity {
		private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);

		HalfChestBlockEntity(BlockPos pos, BlockState state) {
			super(TYPE, pos, state);
		}

		@Override
		public int getContainerSize() {
			return 27;
		}

		@Override
		protected NonNullList<ItemStack> getItems() {
			return items;
		}

		@Override
		protected void setItems(NonNullList<ItemStack> items) {
			this.items = items;
		}

		@Override
		protected Component getDefaultName() {
			return Component.literal("Half chest");
		}

		@Override
		protected AbstractContainerMenu createMenu(int id, Inventory inv) {
			return ChestMenu.threeRows(id, inv, this);
		}
	}

	/** Registers the test chests. */
	@Mod.EventBusSubscriber(modid = StorageMod.modid, bus = Mod.EventBusSubscriber.Bus.MOD)
	public static class Setup {

		@SubscribeEvent
		public static void register(RegisterEvent event) {
			event.register(Registry.BLOCK_REGISTRY, id("half_chest"), () -> HALF_CHEST = new HalfChestBlock());
			event.register(Registry.BLOCK_REGISTRY, id("other_chest"), () -> OTHER_CHEST = new OtherChestBlock());
			event.register(Registry.BLOCK_ENTITY_TYPE_REGISTRY, id("half_chest"), () -> TYPE = BlockEntityType.Builder.of(HalfChestBlockEntity::new, HALF_CHEST, OTHER_CHEST).build(null));
		}
	}
}
