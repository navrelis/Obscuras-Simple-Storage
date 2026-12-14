package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.obscura.storage.Config;
import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.InventoryCableConnectorBlock;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.doctor.DoctorCommand;
import com.obscura.storage.doctor.DoctorScan;
import com.obscura.storage.doctor.NetworkReport;
import com.obscura.storage.doctor.NetworkStats;

/** Network Doctor: analysis, timing and the commands, run through the real command dispatcher. */
public final class DoctorChecks {
	private DoctorChecks() {}

	// Connector with a terminal on top, a chest north of it and an enchanting table (a block entity
	// without an inventory) south of it; cables east to a cable connector facing a second chest.
	static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);

	static final BlockPos TERMINAL = new BlockPos(1, 3, 3);

	static final BlockPos LOCAL_CHEST = new BlockPos(1, 2, 2);

	static final BlockPos TABLE = new BlockPos(1, 2, 4);

	static final BlockPos CABLE_CONNECTOR = new BlockPos(5, 2, 3);

	static final BlockPos REMOTE_CHEST = new BlockPos(6, 2, 3);

	static void buildNetwork(GameTestHelper h) {
		chest(h, LOCAL_CHEST, new ItemStack(Items.GOLD_INGOT, 7));
		chest(h, REMOTE_CHEST, new ItemStack(Items.DIAMOND, 11), new ItemStack(Items.EMERALD, 3));
		h.setBlock(TABLE, Blocks.ENCHANTING_TABLE);
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
		h.setBlock(CABLE_CONNECTOR, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.EAST));
		for (int x = 2; x <= 4; x++)place(h, new BlockPos(x, 2, 3), Content.invCable.get());
		refreshShape(h, CABLE_CONNECTOR);
	}

	/** Command output: the messages and the command's result. */
	record Run(int result, List<Component> lines, String text) {}

	/** Runs {@code command} (without slash) as a permission level 2 source without a player, like the console. */
	static Run run(GameTestHelper h, String command) {
		List<Component> lines = new ArrayList<>();
		CommandSource sink = new CommandSource() {
			@Override
			public void sendSystemMessage(Component c) {
				lines.add(c);
			}

			@Override
			public boolean acceptsSuccess() {
				return true;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		};
		ServerLevel l = h.getLevel();
		CommandSourceStack src = new CommandSourceStack(sink, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)), Vec2.ZERO, l, LevelBasedPermissionSet.GAMEMASTER, Component.literal("doctor-test"), l.getServer());
		// 26.4 keeps the dispatcher private: run it like a typed command; the callback stays unset if it does not parse
		int[] result = {Integer.MIN_VALUE};
		l.getServer().getCommands().performPrefixedCommand(src.withCallback((success, value) -> result[0] = value), command);
		int r = result[0];
		if (r == Integer.MIN_VALUE) {
			throw h.assertionException(Component.literal("/" + command + " failed: " + lines.stream().map(Component::getString).toList()));
		}
		StringBuilder sb = new StringBuilder();
		StringBuilder shown = new StringBuilder();
		for (Component c : lines) {
			flatten(c, sb.append('\n'));
			shown.append('\n').append(c.getString());
		}
		// As the console would print it, for the log
		StorageMod.LOGGER.info("[DoctorGameTests] /{} -> {}{}", command, r, shown);
		return new Run(r, lines, sb.toString());
	}

	/**
	 * The text of a component with the translation keys and all arguments spelled out, so the checks do
	 * not depend on the server having loaded the language files.
	 */
	static void flatten(Component c, StringBuilder sb) {
		if (c.getContents() instanceof TranslatableContents t) {
			sb.append('<').append(t.getKey()).append('>');
			for (Object a : t.getArgs()) {
				sb.append(' ');
				if (a instanceof Component ac)flatten(ac, sb);
				else sb.append(a);
			}
		} else if (c.getContents() instanceof PlainTextContents p) {
			sb.append(p.text());
		}
		for (Component s : c.getSiblings())flatten(s, sb);
	}

	static String abs(GameTestHelper h, BlockPos rel) {
		BlockPos p = h.absolutePos(rel);
		return p.getX() + " " + p.getY() + " " + p.getZ();
	}

	static String bracket(GameTestHelper h, BlockPos rel) {
		BlockPos p = h.absolutePos(rel);
		return "[" + p.getX() + ", " + p.getY() + ", " + p.getZ() + "]";
	}

	static InventoryConnectorBlockEntity connector(GameTestHelper h, BlockPos rel) {
		return blockEntity(h, rel);
	}

	public static void doctorAtReportsNetwork(GameTestHelper h) {
		buildNetwork(h);
		InventoryConnectorBlockEntity c = connector(h, CONNECTOR);
		h.startSequence()
		.thenWaitUntil(() -> {
			assertTrue(h, c.getDoctorStats() != null, "connector has not ticked yet");
			assertValueEqual(h, c.getInventoryCount(), 2, "inventories (local chest + chest behind the cable connector)");
		})
		.thenWaitUntil(() -> {
			NetworkStats s = c.getDoctorStats();
			long now = h.getLevel().getGameTime();
			assertTrue(h, s.windowTicks(now) > 0 && s.samples(now) > 0, "no timing entries after ticking");
		})
		.thenExecute(() -> {
			NetworkReport r = DoctorScan.full(c, h.getLevel().getServer());
			NetworkReport.Details d = r.details();
			assertValueEqual(h, r.inventories(), 2, "report inventories");
			assertValueEqual(h, r.slots(), 54, "report slots");
			assertValueEqual(h, r.slotsUsed(), 3, "report used slots");
			assertValueEqual(h, d.uniqueItems(), 3, "unique items");
			assertValueEqual(h, d.cables(), 3, "cables");
			assertValueEqual(h, d.cableConnectors(), 1, "cable connectors");
			assertValueEqual(h, d.terminals(), 1, "attached terminals");
			assertValueEqual(h, d.cap(), 0, "cap is off by default");
			BlockPos table = h.absolutePos(TABLE);
			assertTrue(h, d.skipped().stream().anyMatch(s -> s.x() == table.getX() && s.y() == table.getY() && s.z() == table.getZ() && s.reason().equals(NetworkReport.Reasons.NOT_INVENTORY)),
					"enchanting table must be skipped as not an inventory: " + d.skipped());
			assertTrue(h, r.windowSeconds() > 0, "timing window is empty");

			// The command finds the network from the connector, a cable, the terminal and a chest behind the cable connector
			Run at = run(h, "simple_storage_remastered doctor at " + abs(h, CONNECTOR));
			assertValueEqual(h, at.result(), 2, "doctor at result (inventories)");
			assertTrue(h, at.text().contains("chat.simple_storage_remastered.doctor.at.inventories> 2"), "inventories line: " + at.text());
			assertTrue(h, at.text().contains("chat.simple_storage_remastered.doctor.at.slots> 3 54"), "slots line: " + at.text());
			assertTrue(h, at.text().contains("chat.simple_storage_remastered.doctor.reason.not_inventory"), "skipped reason: " + at.text());
			assertTrue(h, at.text().contains(bracket(h, TABLE)), "skipped position: " + at.text());
			assertTrue(h, at.text().contains("chat.simple_storage_remastered.doctor.footnote"), "footnote");
			for (BlockPos p : List.of(new BlockPos(3, 2, 3), TERMINAL, REMOTE_CHEST, LOCAL_CHEST, CABLE_CONNECTOR)) {
				assertValueEqual(h, run(h, "simple_storage_remastered doctor at " + abs(h, p)).result(), 2, "doctor at from " + p);
			}
			assertValueEqual(h, run(h, "simple_storage_remastered doctor at " + abs(h, new BlockPos(7, 5, 7))).result(), 0, "no network in the air");

			Run top = run(h, "simple_storage_remastered doctor top 100");
			assertTrue(h, top.result() >= 1, "top lists networks");
			assertTrue(h, top.text().contains(bracket(h, CONNECTOR)), "top lists this network: " + top.text());
			assertTrue(h, top.text().contains("chat.simple_storage_remastered.doctor.top.total"), "top total line");
		})
		.thenSucceed();
	}

	public static void doctorExportWritesFiles(GameTestHelper h) {
		buildNetwork(h);
		InventoryConnectorBlockEntity c = connector(h, CONNECTOR);
		h.startSequence()
		.thenWaitUntil(() -> {
			assertTrue(h, c.getDoctorStats() != null, "connector has not ticked yet");
			assertValueEqual(h, c.getInventoryCount(), 2, "inventories");
		})
		.thenExecute(() -> {
			Run ex = run(h, "simple_storage_remastered doctor export");
			assertTrue(h, ex.result() >= 1, "export result");
			Path dir = DoctorCommand.exportDir(h.getLevel().getServer());
			try (Stream<Path> files = Files.list(dir)) {
				List<Path> json = files.filter(p -> p.getFileName().toString().endsWith(".json")).toList();
				assertTrue(h, !json.isEmpty(), "no JSON export in " + dir);
				BlockPos abs = h.absolutePos(CONNECTOR);
				boolean found = false;
				for (Path p : json) {
					JsonObject o = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
					JsonArray nets = o.getAsJsonArray("networks");
					for (JsonElement e : nets) {
						JsonObject n = e.getAsJsonObject();
						if (n.get("x").getAsInt() == abs.getX() && n.get("y").getAsInt() == abs.getY() && n.get("z").getAsInt() == abs.getZ()) {
							found = true;
							assertValueEqual(h, n.get("inventories").getAsInt(), 2, "exported inventories");
							assertValueEqual(h, n.getAsJsonObject("blocks").get("cables").getAsInt(), 3, "exported cables");
						}
					}
					String name = p.getFileName().toString();
					Path csv = p.resolveSibling(name.substring(0, name.length() - 5) + ".csv");
					assertTrue(h, Files.exists(csv), "CSV next to " + p);
					assertTrue(h, Files.readAllLines(csv, StandardCharsets.UTF_8).get(0).startsWith("rank,dimension,x,y,z"), "CSV header");
				}
				assertTrue(h, found, "this network is not in the export");
			} catch (IOException e) {
				throw h.assertionException(Component.literal("export unreadable: " + e));
			}
			Run cfg = run(h, "simple_storage_remastered doctor config");
			assertTrue(h, cfg.result() > 5, "config lists the options");
			assertTrue(h, cfg.text().contains("invConnectorScanRange = "), "config value line: " + cfg.text());
			assertTrue(h, cfg.text().contains("doctorMaxInventories = 0"), "doctor cap option");
			assertTrue(h, cfg.text().contains("#simple_storage_remastered:inventory_connector_skip"), "skip tag listed");
			assertTrue(h, cfg.text().contains("simple_storage_remastered:inventory_connector"), "skip tag contents listed");
		})
		.thenSucceed();
	}

	public static void doctorBlockExplains(GameTestHelper h) {
		buildNetwork(h);
		InventoryConnectorBlockEntity c = connector(h, CONNECTOR);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, c.getInventoryCount(), 2, "inventories"))
		.thenExecute(() -> {
			Run chestId = run(h, "simple_storage_remastered doctor block minecraft:chest");
			assertValueEqual(h, chestId.result(), DoctorScan.Verdict.JOINS.ordinal() + 1, "chest by id");
			assertTrue(h, chestId.text().contains("chat.simple_storage_remastered.doctor.block.container"), "chest decided by its class: " + chestId.text());
			assertValueEqual(h, run(h, "simple_storage_remastered doctor block minecraft:barrel").result(), DoctorScan.Verdict.JOINS.ordinal() + 1, "barrel by id");
			// By id no block entity is created: a block entity that is not a known vanilla container is unknown until placed
			Run proxyId = run(h, "simple_storage_remastered doctor block simple_storage_remastered:inventory_proxy");
			assertValueEqual(h, proxyId.result(), DoctorScan.Verdict.CHECK_PLACED.ordinal() + 1, "mod block entity by id");
			assertTrue(h, proxyId.text().contains("chat.simple_storage_remastered.doctor.block.block_entity"), "block entity finding: " + proxyId.text());
			assertValueEqual(h, run(h, "simple_storage_remastered doctor block minecraft:ender_chest").result(), DoctorScan.Verdict.CHECK_PLACED.ordinal() + 1, "vanilla non-container block entity by id");
			assertValueEqual(h, run(h, "simple_storage_remastered doctor block simple_storage_remastered:storage_terminal").result(), DoctorScan.Verdict.NETWORK_BLOCK.ordinal() + 1, "terminal by id");
			assertValueEqual(h, run(h, "simple_storage_remastered doctor block simple_storage_remastered:inventory_cable").result(), DoctorScan.Verdict.NETWORK_BLOCK.ordinal() + 1, "cable by id");
			assertValueEqual(h, run(h, "simple_storage_remastered doctor block simple_storage_remastered:trim").result(), DoctorScan.Verdict.TRIM.ordinal() + 1, "trim by id");
			Run table = run(h, "simple_storage_remastered doctor block at " + abs(h, TABLE));
			assertValueEqual(h, table.result(), DoctorScan.Verdict.CANNOT_JOIN.ordinal() + 1, "placed enchanting table");
			assertTrue(h, table.text().contains("chat.simple_storage_remastered.doctor.block.no_inventory"), "no inventory finding: " + table.text());
			Run chest = run(h, "simple_storage_remastered doctor block at " + abs(h, REMOTE_CHEST));
			assertValueEqual(h, chest.result(), DoctorScan.Verdict.JOINS.ordinal() + 1, "placed chest");
			assertTrue(h, chest.text().contains("chat.simple_storage_remastered.doctor.block.in_network") && chest.text().contains(bracket(h, CONNECTOR)), "network of the chest: " + chest.text());
			DoctorScan.BlockCheck conn = DoctorScan.checkBlock(Content.connector.get(), null, null);
			assertValueEqual(h, conn.verdict(), DoctorScan.Verdict.NETWORK_BLOCK, "connector");
		})
		.thenSucceed();
	}

	/**
	 * The inventory cap. Its own batch: the cap is a server-wide option, no other test may run while it
	 * is set.
	 */
	public static void doctorCapSkipsOverCap(GameTestHelper h) {
		BlockPos conn = new BlockPos(3, 2, 3);
		List<BlockPos> chests = List.of(new BlockPos(2, 2, 3), new BlockPos(4, 2, 3), new BlockPos(3, 2, 2));
		for (BlockPos p : chests)chest(h, p, new ItemStack(Items.IRON_INGOT, 1));
		h.setBlock(conn, Content.connector.get());
		InventoryConnectorBlockEntity c = connector(h, conn);
		int before = Config.get().doctorMaxInventories;
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, c.getInventoryCount(), 3, "inventories without a cap"))
		.thenExecute(() -> Config.get().doctorMaxInventories = 2)
		.thenWaitUntil(() -> assertValueEqual(h, c.getInventoryCount(), 2, "inventories with cap 2"))
		.thenExecute(() -> {
			NetworkReport r = DoctorScan.full(c, h.getLevel().getServer());
			assertValueEqual(h, r.details().cap(), 2, "cap in the report");
			assertValueEqual(h, r.details().overCap(), 1, "over cap");
			assertTrue(h, r.details().skipped().stream().filter(s -> s.reason().equals(NetworkReport.Reasons.OVER_CAP)).count() == 1, "one skipped over cap: " + r.details().skipped());
			assertTrue(h, r.details().hints().contains(NetworkReport.Hints.OVER_CAP), "over cap hint");
			Run at = run(h, "simple_storage_remastered doctor at " + abs(h, conn));
			assertTrue(h, at.text().contains("chat.simple_storage_remastered.doctor.at.cap> 2 1"), "cap line: " + at.text());
			assertTrue(h, at.text().contains("chat.simple_storage_remastered.doctor.reason.over_cap"), "over cap reason: " + at.text());
			Config.get().doctorMaxInventories = before;
		})
		.thenWaitUntil(() -> assertValueEqual(h, c.getInventoryCount(), 3, "inventories after the cap was lifted"))
		.thenExecute(() -> {
			Run reset = run(h, "simple_storage_remastered doctor reset");
			assertTrue(h, reset.result() >= 1, "reset clears at least this network");
			assertValueEqual(h, c.getDoctorStats().samples(h.getLevel().getGameTime()), 0, "samples after reset");
		})
		.thenSucceed();
	}
}
