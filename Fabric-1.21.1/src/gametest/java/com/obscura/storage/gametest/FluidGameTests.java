package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.material.Fluids;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.FluidConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.fluid.FluidKey;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.fluid.XpMath;
import com.obscura.storage.fluid.XpTransfer;
import com.obscura.storage.menu.StorageTerminalMenu;

/**
 * v6.0 FLUID: Fluid Connector, terminal fluid actions and XP. Vanilla cauldrons are the tanks (1000 mB each); the XP
 * checks use an in-memory tank with water standing in for liquid experience. Loader independent except for the
 * class header, the fake player and the test tank.
 */
public class FluidGameTests implements FabricGameTest {
	private static final BlockPos CONN = new BlockPos(2, 2, 2);
	private static final FluidKey WATER = FluidKey.of(Fluids.WATER);

	private static long mb(long n) {
		return n * FluidNetwork.MB;
	}

	private static ServerPlayer player(GameTestHelper h) {
		return FakePlayer.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "fluid-test"));
	}

	/** An in-memory tank of {@code capacity} mB as the only tank of a network; returns a reader of its amount in mB. */
	private static Supplier<Long> testTank(FluidNetwork net, long capacity) {
		SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
			@Override
			protected FluidVariant getBlankVariant() {
				return FluidVariant.blank();
			}

			@Override
			protected long getCapacity(FluidVariant variant) {
				return mb(capacity);
			}
		};
		net.setTanks(List.<Supplier<Storage<FluidVariant>>>of(() -> tank));
		return () -> tank.amount / FluidNetwork.MB;
	}

	private static void fullWater(GameTestHelper h, BlockPos p) {
		h.setBlock(p, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void connectorJoinsCauldronsThroughTrim(GameTestHelper h) {
		h.setBlock(CONN, Content.fluidConnector.get());
		h.setBlock(CONN.west(), Blocks.CAULDRON);
		h.setBlock(CONN.east(), Content.inventoryTrim.get());
		h.setBlock(CONN.east(2), Blocks.CAULDRON);
		// Not a tank: a chest next to the connector is ignored
		h.setBlock(CONN.north(), Blocks.CHEST);
		FluidConnectorBlockEntity c = h.getBlockEntity(CONN);
		h.succeedWhen(() -> h.assertValueEqual(c.getNetwork().tankCount(), 2, "tanks in the network"));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void insertExtractNothingLostWhenFull(GameTestHelper h) {
		h.setBlock(CONN, Content.fluidConnector.get());
		h.setBlock(CONN.west(), Blocks.CAULDRON);
		h.setBlock(CONN.east(), Blocks.CAULDRON);
		FluidConnectorBlockEntity c = h.getBlockEntity(CONN);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(c.getNetwork().tankCount(), 2, "tanks"))
		.thenExecute(() -> {
			FluidNetwork n = c.getNetwork();
			h.assertValueEqual(n.insert(WATER, mb(3000), true), mb(2000), "simulated insert into two cauldrons");
			h.assertValueEqual(n.contents().size(), 0, "a simulation changes nothing");
			h.assertValueEqual(n.insert(WATER, mb(3000), false), mb(2000), "insert into two cauldrons");
			h.assertValueEqual(n.contents().get(WATER), mb(2000), "water in the network");
			h.assertValueEqual(n.insert(WATER, mb(1000), false), 0L, "a full network takes nothing");
			h.assertValueEqual(n.extract(WATER, mb(1000), false), mb(1000), "extract one bucket");
			h.assertValueEqual(n.contents().get(WATER), mb(1000), "water left");
		})
		.thenSucceed();
	}

	/** Terminal on an Inventory Connector; the Fluid Connector touches that connector: one network. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void bucketFillAndEmptyThroughTerminal(GameTestHelper h) {
		BlockPos tank = CONN.east(2);
		h.setBlock(CONN, Content.connector.get());
		terminalAbove(h, CONN.above());
		h.setBlock(CONN.east(), Content.fluidConnector.get());
		fullWater(h, tank);
		StorageTerminalBlockEntity te = terminal(h, CONN.above());
		ServerPlayer p = player(h);
		StorageTerminalMenu m = new StorageTerminalMenu(0, p.getInventory(), te);
		p.containerMenu = m;
		CompoundTag fill = new CompoundTag();
		fill.put("fl_fill", WATER.save(h.getLevel().registryAccess()));
		CompoundTag empty = new CompoundTag();
		empty.putBoolean("fl_empty", true);
		h.startSequence()
		.thenWaitUntil(() -> {
			FluidNetwork n = te.fluids.network(h.getLevel(), te.getBlockPos());
			h.assertTrue(n != null && n.tankCount() == 1, "the terminal sees the cauldron");
		})
		.thenExecute(() -> {
			m.setCarried(new ItemStack(Items.BUCKET));
			m.receiveFluidAction(fill);
			h.assertTrue(m.getCarried().is(Items.WATER_BUCKET), "filled bucket: " + m.getCarried());
			h.assertBlockPresent(Blocks.CAULDRON, tank);
			m.receiveFluidAction(empty);
			h.assertTrue(m.getCarried().is(Items.BUCKET), "emptied bucket: " + m.getCarried());
			h.assertBlockPresent(Blocks.WATER_CAULDRON, tank);
			// Full network: the water bucket stays full, nothing is lost
			m.setCarried(new ItemStack(Items.WATER_BUCKET));
			m.receiveFluidAction(empty);
			m.receiveFluidAction(fill);
			h.assertTrue(m.getCarried().is(Items.WATER_BUCKET), "the bucket kept its water: " + m.getCarried());
			// A stack of buckets: one is filled and goes to the inventory
			m.setCarried(new ItemStack(Items.BUCKET, 2));
			m.receiveFluidAction(fill);
			h.assertValueEqual(m.getCarried().getCount(), 1, "empty buckets left on the cursor");
			h.assertTrue(p.getInventory().contains(new ItemStack(Items.WATER_BUCKET)), "the filled bucket is in the inventory");
			h.assertBlockPresent(Blocks.CAULDRON, tank);
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void xpDepositWithdrawExactLevels(GameTestHelper h) {
		FluidNetwork net = new FluidNetwork();
		Supplier<Long> tank = testTank(net, 1_000_000);
		ServerPlayer p = player(h);
		p.setExperienceLevels(30);
		p.setExperiencePoints(0);
		long at30 = XpMath.pointsForLevel(30);
		List<FluidKey> water = List.of(WATER);
		h.assertValueEqual(XpTransfer.deposit(p, net, 1, k -> k.equals(WATER), water), at30 - XpMath.pointsForLevel(29), "points for one level");
		h.assertValueEqual(p.experienceLevel, 29, "level after depositing one");
		h.assertValueEqual(p.experienceProgress, 0f, "progress after depositing one");
		XpTransfer.deposit(p, net, -1, k -> k.equals(WATER), water);
		h.assertValueEqual(XpTransfer.playerPoints(p), 0L, "points after depositing all");
		h.assertValueEqual(tank.get(), at30 * XpMath.MB_PER_POINT, "mB in the tank: 20 per point");
		XpTransfer.withdraw(p, net, 1, k -> k.equals(WATER));
		h.assertValueEqual(p.experienceLevel, 1, "level after withdrawing one");
		h.assertValueEqual(p.experienceProgress, 0f, "progress after withdrawing one");
		XpTransfer.withdraw(p, net, 10, k -> k.equals(WATER));
		h.assertValueEqual(p.experienceLevel, 11, "level after withdrawing ten");
		XpTransfer.withdraw(p, net, -1, k -> k.equals(WATER));
		h.assertValueEqual(XpTransfer.playerPoints(p), at30, "all points back");
		h.assertValueEqual(p.experienceLevel, 30, "level after withdrawing all");
		h.assertValueEqual(tank.get(), 0L, "tank empty");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void xpFullNetworkKeepsPlayerXp(GameTestHelper h) {
		FluidNetwork net = new FluidNetwork();
		// 110 mB: room for 5 points and half of one more
		Supplier<Long> tank = testTank(net, 110);
		ServerPlayer p = player(h);
		p.setExperienceLevels(30);
		p.setExperiencePoints(0);
		long at30 = XpMath.pointsForLevel(30);
		h.assertValueEqual(XpTransfer.deposit(p, net, 1, k -> k.equals(WATER), List.of(WATER)), 5L, "points that fit");
		h.assertValueEqual(XpTransfer.playerPoints(p), at30 - 5, "the player keeps the rest");
		h.assertValueEqual(tank.get(), 100L, "only whole points in the tank");
		h.assertValueEqual(XpTransfer.deposit(p, net, 1, k -> k.equals(WATER), List.of(WATER)), 0L, "nothing fits any more");
		h.assertValueEqual(XpTransfer.playerPoints(p), at30 - 5, "the player keeps everything");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void removedTankAndUnloadedChunk(GameTestHelper h) {
		h.setBlock(CONN, Content.fluidConnector.get());
		fullWater(h, CONN.west());
		FluidConnectorBlockEntity c = h.getBlockEntity(CONN);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(c.getNetwork().tankCount(), 1, "tanks"))
		.thenExecute(() -> {
			h.setBlock(CONN.west(), Blocks.AIR);
			h.assertValueEqual(c.getNetwork().contents().size(), 0, "a removed cauldron holds nothing");
			h.assertValueEqual(c.getNetwork().insert(WATER, mb(1000), false), 0L, "nothing goes into a removed cauldron");
			// A tank in a chunk that is not loaded: never looked up, never loads the chunk
			BlockPos far = h.absolutePos(CONN).offset(40_000, 0, 40_000);
			FluidNetwork n = new FluidNetwork();
			n.setTanks(List.of(FluidNetwork.tank(h.getLevel(), far, Direction.UP)));
			h.assertValueEqual(n.contents().size(), 0, "contents of an unloaded tank");
			h.assertValueEqual(n.insert(WATER, mb(1000), false), 0L, "insert into an unloaded tank");
			h.assertFalse(h.getLevel().getChunkSource().hasChunk(far.getX() >> 4, far.getZ() >> 4), "the far chunk was loaded");
		})
		.thenSucceed();
	}
}
