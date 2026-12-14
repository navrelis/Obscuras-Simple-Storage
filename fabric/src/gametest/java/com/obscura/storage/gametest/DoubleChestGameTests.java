package com.obscura.storage.gametest;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** See {@link DoubleChestChecks}. */
public class DoubleChestGameTests {
	@GameTest(maxTicks = 200)
	public void vanillaDoubleChests(GameTestHelper h) {
		DoubleChestChecks.vanillaDoubleChests(h);
	}

	@GameTest(maxTicks = 200)
	public void chestsWithSlotsPerHalf(GameTestHelper h) {
		DoubleChestChecks.chestsWithSlotsPerHalf(h);
	}

	@GameTest(maxTicks = 200)
	public void chestsOfAnotherClassWithSlotsPerHalf(GameTestHelper h) {
		DoubleChestChecks.chestsOfAnotherClassWithSlotsPerHalf(h);
	}

	/** The real Sophisticated Storage, whose halves share one inventory. Only runs with -PcompatMods, see build.gradle. */
	@GameTest(maxTicks = 200)
	public void sophisticatedStorageDoubleChests(GameTestHelper h) {
		if (!FabricLoader.getInstance().isModLoaded("sophisticatedstorage")) {
			h.succeed();
			return;
		}
		DoubleChestChecks.network(h);
		Block chest = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("sophisticatedstorage", "chest"));
		for (BlockPos p : DoubleChestChecks.HALVES)placeByHand(h, chest, p);
		DoubleChestChecks.check(h, 2, 0);
	}

	/** Places the block like a player does: Sophisticated Storage joins two halves only then. */
	private static void placeByHand(GameTestHelper h, Block block, BlockPos rel) {
		h.setBlock(rel.below(), Blocks.STONE);
		Player player = h.makeMockPlayer(GameType.CREATIVE);
		ItemStack st = new ItemStack(block);
		BlockPos below = h.absolutePos(rel.below());
		((BlockItem) st.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, st,
				new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false)));
	}

	/** Registers the test chests ("main" entrypoint of the test mod). */
	public static class Setup implements ModInitializer {

		@Override
		public void onInitialize() {
			Registry.register(BuiltInRegistries.BLOCK, DoubleChestChecks.id("half_chest"), DoubleChestChecks.halfChest());
			Registry.register(BuiltInRegistries.BLOCK, DoubleChestChecks.id("other_chest"), DoubleChestChecks.otherChest());
			Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, DoubleChestChecks.id("half_chest"), DoubleChestChecks.TYPE = FabricBlockEntityTypeBuilder.create(DoubleChestChecks.HalfChestBlockEntity::new,
					DoubleChestChecks.HALF_CHEST, DoubleChestChecks.OTHER_CHEST).build());
		}
	}
}
