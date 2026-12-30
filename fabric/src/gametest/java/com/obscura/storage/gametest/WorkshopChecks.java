package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.obscura.storage.Content;
import com.obscura.storage.block.AbstractStorageTerminalBlock;
import com.obscura.storage.block.AbstractStorageTerminalBlock.TerminalPos;
import com.obscura.storage.block.entity.WorkshopTerminalBlockEntity;
import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.menu.workshop.AnvilArea;
import com.obscura.storage.menu.workshop.EnchantingArea;
import com.obscura.storage.menu.workshop.StonecutterArea;
import com.obscura.storage.menu.workshop.WorkArea;
import com.obscura.storage.menu.workshop.WorkshopMode;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.menu.StorageTerminalMenu.SlotAction;

/** The Workshop Terminal. Loader independent, the same file in both trees; the player comes from the loader's test class. */
public final class WorkshopChecks {
	private WorkshopChecks() {}

	static final BlockPos CHEST = new BlockPos(1, 2, 2);
	static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);
	static final BlockPos TERMINAL = new BlockPos(1, 3, 3);

	/** A chest with the stacks, a connector and a Workshop Terminal on top of it. */
	static WorkshopTerminalBlockEntity network(GameTestHelper h, ItemStack... stacks) {
		chest(h, CHEST, stacks);
		h.setBlock(CONNECTOR, Content.connector.get());
		h.setBlock(TERMINAL, Content.workshopTerminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.TERMINAL_POS, TerminalPos.DOWN));
		return be(h, TERMINAL);
	}

	static WorkshopTerminalMenu open(ServerPlayer p, WorkshopTerminalBlockEntity te) {
		WorkshopTerminalMenu m = new WorkshopTerminalMenu(0, p.getInventory(), te);
		p.containerMenu = m;
		return m;
	}

	/** Runs the check once the terminal sees the network (a cobblestone marker in the chest). */
	static void whenReady(GameTestHelper h, WorkshopTerminalBlockEntity te, Runnable check) {
		h.startSequence()
		.thenWaitUntil(() -> eq(terminalCount(te, Items.COBBLESTONE), 1L, "network ready"))
		.thenExecute(check);
	}

	static void install(WorkshopTerminalBlockEntity te, WorkshopMode mode) {
		te.getUpgrades().setItem(mode.upgradeSlot(), new ItemStack(mode.icon));
	}

	static void check(GameTestHelper h, boolean ok, String what) {
		if (!ok)h.fail(what);
	}

	static void checkStack(GameTestHelper h, ItemStack st, Item item, int count, String what) {
		check(h, st.is(item) && st.getCount() == count, what + ": expected " + count + " " + item + ", got " + st);
	}

	/** Each upgrade slot takes one block of its own mode and nothing else. */
	public static void upgradeSlots(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = open(p, te);
		List<Slot> slots = m.getUpgradeSlots();
		check(h, slots.size() == 6, "6 upgrade slots");
		for (int i = 0; i < 6; i++) {
			WorkshopMode mode = WorkshopMode.ofUpgradeSlot(i);
			for (WorkshopMode other : WorkshopMode.VALUES)
				if (other != WorkshopMode.CRAFTING)
					check(h, slots.get(i).mayPlace(new ItemStack(other.icon)) == (other == mode), mode + " slot and " + other.icon);
			check(h, !slots.get(i).mayPlace(new ItemStack(Items.DIRT)), mode + " slot takes dirt");
		}
		check(h, slots.get(0).mayPlace(new ItemStack(Items.DAMAGED_ANVIL)), "a damaged anvil is an anvil");

		m.setCarried(new ItemStack(Items.ANVIL, 2));
		m.clicked(slots.get(0).index, 0, ClickType.PICKUP, p);
		checkStack(h, te.getUpgrades().getItem(0), Items.ANVIL, 1, "anvil slot");
		checkStack(h, m.getCarried(), Items.ANVIL, 1, "cursor");

		m.setCarried(new ItemStack(Items.STONECUTTER));
		m.clicked(slots.get(3).index, 0, ClickType.PICKUP, p);
		check(h, te.getUpgrades().getItem(3).isEmpty(), "grindstone slot took a stonecutter");
		h.succeed();
	}

	/** A mode can be opened only while its block is installed; taking the block out goes back to crafting. */
	public static void tabsFollowUpgrades(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = open(p, te);
		check(h, m.getAvailableModes().equals(List.of(WorkshopMode.CRAFTING)), "only crafting: " + m.getAvailableModes());
		m.clickMenuButton(p, WorkshopTerminalMenu.MODE_BUTTON + WorkshopMode.ANVIL.ordinal());
		check(h, m.getMode() == WorkshopMode.CRAFTING, "anvil mode without an anvil");

		install(te, WorkshopMode.ANVIL);
		install(te, WorkshopMode.ENDER_CHEST);
		check(h, m.getAvailableModes().equals(List.of(WorkshopMode.CRAFTING, WorkshopMode.ANVIL, WorkshopMode.ENDER_CHEST)), "modes: " + m.getAvailableModes());
		m.clickMenuButton(p, WorkshopTerminalMenu.MODE_BUTTON + WorkshopMode.ANVIL.ordinal());
		check(h, m.getMode() == WorkshopMode.ANVIL, "anvil mode");
		check(h, m.getSlot(1).x < -1000 && m.getCraftingResultSlot().x < -1000, "crafting grid shown in anvil mode");

		te.getUpgrades().setItem(WorkshopMode.ANVIL.upgradeSlot(), ItemStack.EMPTY);
		m.broadcastChanges();
		check(h, m.getMode() == WorkshopMode.CRAFTING, "still in anvil mode without an anvil");
		check(h, m.getSlot(1).x > 0, "crafting grid hidden in crafting mode");
		h.succeed();
	}

	/** Crafting mode is the Crafting Terminal: two planks make four sticks. */
	public static void crafting(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = open(p, te);
		te.setCraftSlot(0, 0, new ItemStack(Items.OAK_PLANKS));
		te.setCraftSlot(0, 1, new ItemStack(Items.OAK_PLANKS));
		checkStack(h, m.getCraftingResultSlot().getItem(), Items.STICK, 4, "result");
		m.clicked(m.getCraftingResultSlot().index, 0, ClickType.PICKUP, p);
		checkStack(h, m.getCarried(), Items.STICK, 4, "cursor");
		check(h, te.getCraftingInv().isEmpty(), "planks left in the grid");
		h.succeed();
	}

	static WorkshopTerminalMenu openMode(GameTestHelper h, ServerPlayer p, WorkshopTerminalBlockEntity te, WorkshopMode mode) {
		install(te, mode);
		WorkshopTerminalMenu m = open(p, te);
		m.clickMenuButton(p, WorkshopTerminalMenu.MODE_BUTTON + mode.ordinal());
		check(h, m.getMode() == mode, "mode " + mode);
		return m;
	}

	/** A menu button as a dedicated server gets it: through the vanilla packet, which has one byte for it in 1.20.1. */
	static void click(ServerPlayer p, WorkshopTerminalMenu m, int button) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		new ServerboundContainerButtonClickPacket(m.containerId, button).write(buf);
		m.clickMenuButton(p, new ServerboundContainerButtonClickPacket(buf).getButtonId());
	}

	/** Stonecutter: a shift-click	/** Stonecutter: a shift-click on the network's stone fills the input, the stone bricks recipe cuts it. */
	public static void stonecutter(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h, new ItemStack(Items.STONE), new ItemStack(Items.COBBLESTONE));
		whenReady(h, te, () -> stonecutterReady(h, p, te));
	}

	private static void stonecutterReady(GameTestHelper h, ServerPlayer p, WorkshopTerminalBlockEntity te) {
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.STONECUTTER);
		StonecutterArea a = (StonecutterArea) m.getArea(WorkshopMode.STONECUTTER);
		m.onInteract(new StoredItemStack(new ItemStack(Items.STONE)), SlotAction.SHIFT_PULL, false);
		checkStack(h, a.slots.get(0).getItem(), Items.STONE, 1, "input");
		check(h, count(h, CHEST, Items.STONE) == 0, "stone still in the network");
		int idx = -1;
		var recipes = a.getMenu().getRecipes();
		for (int i = 0; i < recipes.size(); i++)
			if (recipes.get(i).getResultItem(h.getLevel().registryAccess()).is(Items.STONE_BRICKS))idx = i;
		check(h, idx >= 0, "no stone bricks recipe");
		click(p, m, WorkshopTerminalMenu.AREA_BUTTON + idx);
		checkStack(h, a.slots.get(1).getItem(), Items.STONE_BRICKS, 1, "result");
		m.clicked(a.slots.get(1).index, 0, ClickType.PICKUP, p);
		checkStack(h, m.getCarried(), Items.STONE_BRICKS, 1, "cursor");
		check(h, a.slots.get(0).getItem().isEmpty(), "stone left in the input");
		h.succeed();
	}

	/** Stonecutter with a modpack's worth of recipes: each button id that fits the packet selects its recipe, none switches the mode. */
	public static void stonecutterManyRecipes(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.STONECUTTER);
		StonecutterArea a = (StonecutterArea) m.getArea(WorkshopMode.STONECUTTER);
		var manager = h.getLevel().getRecipeManager();
		List<Recipe<?>> before = List.copyOf(manager.getRecipes());
		List<Recipe<?>> more = new ArrayList<>(before);
		for (int i = 0; i < 300; i++)
			more.add(new StonecutterRecipe(new ResourceLocation("simple_storage_remastered", "gametest_" + i), "", Ingredient.of(Items.BEDROCK), new ItemStack(Items.STONE)));
		// The menu keeps its list: the recipes are back before the tick ends
		try {
			manager.replaceRecipes(more);
			a.slots.get(0).set(new ItemStack(Items.BEDROCK));
		} finally {
			manager.replaceRecipes(before);
		}
		check(h, a.getMenu().getRecipes().size() == 300, "recipes " + a.getMenu().getRecipes().size());
		for (int i : new int[] {90, 117, 118, 200, 245}) {
			click(p, m, WorkshopTerminalMenu.AREA_BUTTON + i);
			check(h, m.getMode() == WorkshopMode.STONECUTTER, "recipe " + i + " switched to " + m.getMode());
			check(h, a.getMenu().getSelectedRecipeIndex() == i, "recipe " + i + " selected " + a.getMenu().getSelectedRecipeIndex());
		}
		// Past the byte: the screen does not send it, and unserialized (singleplayer) it does nothing
		check(h, WorkshopTerminalMenu.fitsButton(245) && !WorkshopTerminalMenu.fitsButton(246), "button range");
		m.clickMenuButton(p, WorkshopTerminalMenu.AREA_BUTTON + 246);
		check(h, a.getMenu().getSelectedRecipeIndex() == 245 && m.getMode() == WorkshopMode.STONECUTTER, "button past the byte");
		h.succeed();
	}

	/** Grindstone: the enchantment is removed, the XP appears at the player. */
	public static void grindstone(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h, new ItemStack(Items.COBBLESTONE));
		whenReady(h, te, () -> grindstoneReady(h, p, te));
	}

	private static void grindstoneReady(GameTestHelper h, ServerPlayer p, WorkshopTerminalBlockEntity te) {
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.GRINDSTONE);
		WorkArea a = m.getArea(WorkshopMode.GRINDSTONE);
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.enchant(Enchantments.SHARPNESS, 3);
		a.slots.get(0).set(sword);
		ItemStack result = a.slots.get(2).getItem();
		check(h, result.is(Items.IRON_SWORD) && !result.isEnchanted(), "result " + result);
		m.clicked(a.slots.get(2).index, 0, ClickType.QUICK_MOVE, p);
		check(h, p.getInventory().countItem(Items.IRON_SWORD) == 1 && p.getInventory().items.stream().noneMatch(ItemStack::isEnchanted), "sword in the inventory");
		check(h, a.slots.get(0).getItem().isEmpty(), "enchanted sword left in the input");
		int xp = 0;
		for (ExperienceOrb o : h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(p.blockPosition()).inflate(1)))xp += o.getValue();
		check(h, xp > 0, "no XP at the player");
		h.succeed();
	}

	/** Items in a work area go back into the network when the mode changes or the menu closes; to the player when it is full. */
	public static void workItemsReturned(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h, new ItemStack(Items.COBBLESTONE));
		whenReady(h, te, () -> workItemsReturnedReady(h, p, te));
	}

	private static void workItemsReturnedReady(GameTestHelper h, ServerPlayer p, WorkshopTerminalBlockEntity te) {
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.GRINDSTONE);
		WorkArea a = m.getArea(WorkshopMode.GRINDSTONE);
		a.slots.get(0).set(new ItemStack(Items.IRON_SWORD));
		a.slots.get(1).set(new ItemStack(Items.GOLDEN_SWORD));
		m.clickMenuButton(p, WorkshopTerminalMenu.MODE_BUTTON + WorkshopMode.CRAFTING.ordinal());
		check(h, count(h, CHEST, Items.IRON_SWORD) == 1 && count(h, CHEST, Items.GOLDEN_SWORD) == 1, "swords not back in the network after a mode change");
		check(h, a.slots.get(0).getItem().isEmpty() && a.slots.get(1).getItem().isEmpty(), "swords left in the grindstone");

		m.clickMenuButton(p, WorkshopTerminalMenu.MODE_BUTTON + WorkshopMode.GRINDSTONE.ordinal());
		a.slots.get(0).set(new ItemStack(Items.DIAMOND_SWORD));
		ItemStack[] full = new ItemStack[27];
		for (int i = 0; i < full.length; i++)full[i] = new ItemStack(Items.DIRT, 64);
		full[0] = new ItemStack(Items.COBBLESTONE, 64);
		fill(h, CHEST, full);
		m.removed(p);
		check(h, p.getInventory().countItem(Items.DIAMOND_SWORD) == 1, "sword not given to the player when the network is full");
		check(h, a.slots.get(0).getItem().isEmpty(), "sword left in the grindstone after closing");
		h.succeed();
	}

	/** Anvil: renaming costs 1 level, as in vanilla; the name comes as a menu message. A cost of 40 is too expensive. */
	public static void anvil(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ANVIL);
		AnvilArea a = (AnvilArea) m.getArea(WorkshopMode.ANVIL);
		p.setExperienceLevels(10);
		a.slots.get(0).set(new ItemStack(Items.IRON_SWORD));
		CompoundTag name = new CompoundTag();
		name.putString(WorkshopTerminalMenu.ANVIL_NAME, "Blade");
		m.receive(name);
		check(h, a.getMenu().getCost() == 1, "rename cost " + a.getMenu().getCost());
		ItemStack result = a.slots.get(2).getItem();
		check(h, result.is(Items.IRON_SWORD) && result.getHoverName().getString().equals("Blade"), "result " + result);
		m.clicked(a.slots.get(2).index, 0, ClickType.PICKUP, p);
		check(h, m.getCarried().getHoverName().getString().equals("Blade"), "cursor " + m.getCarried());
		check(h, p.experienceLevel == 9, "levels after renaming: " + p.experienceLevel);
		check(h, a.slots.get(0).getItem().isEmpty(), "sword left in the anvil");
		m.setCarried(ItemStack.EMPTY);

		// Vanilla caps a rename-only cost at 39, even with a work penalty of 39
		ItemStack worn = new ItemStack(Items.IRON_SWORD);
		worn.setRepairCost(39);
		a.slots.get(0).set(worn);
		name.putString(WorkshopTerminalMenu.ANVIL_NAME, "Old");
		m.receive(name);
		check(h, a.getMenu().getCost() == 39, "rename-only cost " + a.getMenu().getCost());
		check(h, !a.slots.get(2).getItem().isEmpty(), "no rename result at cost 39");

		// A combine (here with an enchanted book) whose cost reaches 40 is too expensive in survival: no result
		a.slots.get(1).set(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.SHARPNESS, 1)));
		check(h, a.getMenu().getCost() >= 40, "combine cost " + a.getMenu().getCost());
		check(h, a.slots.get(2).getItem().isEmpty() && !a.slots.get(2).mayPickup(p), "a too expensive result can be taken");
		h.succeed();
	}

	/** Smithing: netherite upgrade of a diamond sword. */
	public static void smithing(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.SMITHING);
		WorkArea a = m.getArea(WorkshopMode.SMITHING);
		a.slots.get(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
		a.slots.get(1).set(new ItemStack(Items.DIAMOND_SWORD));
		a.slots.get(2).set(new ItemStack(Items.NETHERITE_INGOT));
		checkStack(h, a.slots.get(3).getItem(), Items.NETHERITE_SWORD, 1, "result");
		m.clicked(a.slots.get(3).index, 0, ClickType.PICKUP, p);
		checkStack(h, m.getCarried(), Items.NETHERITE_SWORD, 1, "cursor");
		check(h, a.slots.get(0).getItem().isEmpty() && a.slots.get(1).getItem().isEmpty() && a.slots.get(2).getItem().isEmpty(), "inputs left");
		h.succeed();
	}

	static EnchantingArea enchanting(GameTestHelper h, WorkshopTerminalMenu m, Item shelf, int shelves) {
		EnchantingArea a = (EnchantingArea) m.getArea(WorkshopMode.ENCHANTING);
		if (shelves > 0)a.getShelfSlot().set(new ItemStack(shelf, shelves));
		a.slots.get(0).set(new ItemStack(Items.IRON_SWORD));
		return a;
	}

	/** Enchanting: 15 shelves in the slot make the level 30 offer, and taking it costs 3 levels and 3 lapis as in vanilla. */
	public static void enchanting(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENCHANTING);
		EnchantingArea a = enchanting(h, m, Items.BOOKSHELF, 15);
		check(h, a.getMenu().costs[2] == 30, "third offer with 15 shelves: " + a.getMenu().costs[2]);
		a.slots.get(1).set(new ItemStack(Items.LAPIS_LAZULI, 5));
		p.setExperienceLevels(30);
		click(p, m, WorkshopTerminalMenu.AREA_BUTTON + 2);
		check(h, a.slots.get(0).getItem().isEnchanted(), "sword not enchanted");
		check(h, p.experienceLevel == 27, "levels after enchanting: " + p.experienceLevel);
		checkStack(h, a.slots.get(1).getItem(), Items.LAPIS_LAZULI, 2, "lapis left");
		h.succeed();
	}

	/** Each of the three offers enchants and takes its lapis and levels once. */
	public static void enchantingEachOffer(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENCHANTING);
		EnchantingArea a = enchanting(h, m, Items.BOOKSHELF, 15);
		for (int i = 0; i < 3; i++) {
			a.slots.get(0).set(new ItemStack(Items.IRON_SWORD));
			a.slots.get(1).set(new ItemStack(Items.LAPIS_LAZULI, 5));
			p.setExperienceLevels(30);
			check(h, a.getMenu().costs[i] > 0, "no offer " + i);
			click(p, m, WorkshopTerminalMenu.AREA_BUTTON + i);
			check(h, a.slots.get(0).getItem().isEnchanted(), "offer " + i + ": sword not enchanted");
			check(h, p.experienceLevel == 29 - i, "offer " + i + ": levels " + p.experienceLevel);
			checkStack(h, a.slots.get(1).getItem(), Items.LAPIS_LAZULI, 4 - i, "offer " + i + ": lapis left");
		}
		h.succeed();
	}

	/** Too little lapis, also while the network's XP would make up the level: nothing changes anywhere. */
	public static void enchantingNoLapis(GameTestHelper h, ServerPlayer p) {
		TestXp xp = new TestXp(100000);
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENCHANTING);
		EnchantingArea a = enchanting(h, m, Items.BOOKSHELF, 15);
		a.setXpSource(xp);
		a.slots.get(1).set(new ItemStack(Items.LAPIS_LAZULI, 2));
		p.setExperienceLevels(5);
		p.setExperiencePoints(0);
		click(p, m, WorkshopTerminalMenu.AREA_BUTTON + 2);
		check(h, !a.slots.get(0).getItem().isEnchanted(), "sword enchanted");
		check(h, xp.points == 100000, "network points changed " + xp.points);
		check(h, p.experienceLevel == 5, "levels " + p.experienceLevel);
		checkStack(h, a.slots.get(1).getItem(), Items.LAPIS_LAZULI, 2, "lapis");
		h.succeed();
	}

	/**
	 * Two players at one terminal: item and lapis are each player's own, the shelves are shared. A click for a slot that is
	 * empty on the server does nothing, and offers follow shelves the other player takes out.
	 */
	public static void enchantingTwoPlayers(GameTestHelper h, ServerPlayer p, ServerPlayer other) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENCHANTING);
		WorkshopTerminalMenu m2 = openMode(h, other, te, WorkshopMode.ENCHANTING);
		EnchantingArea a = enchanting(h, m, Items.BOOKSHELF, 15);
		EnchantingArea a2 = (EnchantingArea) m2.getArea(WorkshopMode.ENCHANTING);
		a.slots.get(1).set(new ItemStack(Items.LAPIS_LAZULI, 5));
		p.setExperienceLevels(30);
		other.setExperienceLevels(30);
		check(h, a2.slots.get(0).getItem().isEmpty() && a2.slots.get(1).getItem().isEmpty(), "item or lapis shared");
		click(other, m2, WorkshopTerminalMenu.AREA_BUTTON + 2);
		check(h, other.experienceLevel == 30 && !a.slots.get(0).getItem().isEnchanted(), "click on empty slots changed something");
		checkStack(h, a.slots.get(1).getItem(), Items.LAPIS_LAZULI, 5, "the first player's lapis");
		check(h, a.getMenu().costs[2] == 30, "offer before " + a.getMenu().costs[2]);
		a2.getShelfSlot().remove(15);
		m.broadcastChanges();
		check(h, a.getMenu().costs[2] <= 8, "offer after the shelves are gone: " + a.getMenu().costs[2]);
		click(p, m, WorkshopTerminalMenu.AREA_BUTTON + 2);
		check(h, p.experienceLevel == 27, "levels " + p.experienceLevel);
		checkStack(h, a.slots.get(1).getItem(), Items.LAPIS_LAZULI, 2, "lapis left");
		h.succeed();
	}

	/** An in-memory stand-in	/** An in-memory stand-in for the network's XP. */
	static final class TestXp implements EnchantingArea.XpSource {
		long points;

		TestXp(long points) {
			this.points = points;
		}

		@Override
		public long points() {
			return points;
		}

		@Override
		public long take(long n, boolean simulate) {
			long t = Math.min(n, points);
			if (!simulate)points -= t;
			return t;
		}
	}

	/** Level 30 offer 3 with {@code netPoints} in the network and the player at {@code level}: returns the area; the player keeps its points in {@code p}. */
	static EnchantingArea enchantWithNetwork(GameTestHelper h, ServerPlayer p, TestXp xp, int level) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENCHANTING);
		EnchantingArea a = enchanting(h, m, Items.BOOKSHELF, 15);
		a.setXpSource(xp);
		a.slots.get(1).set(new ItemStack(Items.LAPIS_LAZULI, 5));
		p.setExperienceLevels(level);
		p.setExperiencePoints(0);
		click(p, m, WorkshopTerminalMenu.AREA_BUTTON + 2);
		return a;
	}

	/** The network's XP covers the whole price: the player keeps every point. */
	public static void enchantingNetworkCovers(GameTestHelper h, ServerPlayer p) {
		long pay = com.obscura.storage.fluid.XpMath.enchantPoints(30, 2);
		TestXp xp = new TestXp(pay + 500);
		EnchantingArea a = enchantWithNetwork(h, p, xp, 30);
		check(h, a.slots.get(0).getItem().isEnchanted(), "sword not enchanted");
		check(h, com.obscura.storage.fluid.XpTransfer.playerPoints(p) == com.obscura.storage.fluid.XpMath.pointsForLevel(30), "player points " + com.obscura.storage.fluid.XpTransfer.playerPoints(p));
		check(h, xp.points == 500, "network points left " + xp.points);
		checkStack(h, a.slots.get(1).getItem(), Items.LAPIS_LAZULI, 2, "lapis left");
		h.succeed();
	}

	/** The network covers a part, the player pays the rest, and may be below the level requirement. */
	public static void enchantingNetworkPartial(GameTestHelper h, ServerPlayer p) {
		long pay = com.obscura.storage.fluid.XpMath.enchantPoints(30, 2);
		long at30 = com.obscura.storage.fluid.XpMath.pointsForLevel(30);
		TestXp xp = new TestXp(100);
		EnchantingArea a = enchantWithNetwork(h, p, xp, 30);
		check(h, a.slots.get(0).getItem().isEnchanted(), "sword not enchanted");
		check(h, xp.points == 0, "network points left " + xp.points);
		check(h, com.obscura.storage.fluid.XpTransfer.playerPoints(p) == at30 - (pay - 100), "player points " + com.obscura.storage.fluid.XpTransfer.playerPoints(p));
		h.succeed();
	}

	/** Player below the level, the network makes up the points: the player pays only what the network could not. */
	public static void enchantingNetworkMakesUpLevel(GameTestHelper h, ServerPlayer p) {
		long pay = com.obscura.storage.fluid.XpMath.enchantPoints(30, 2);
		long at30 = com.obscura.storage.fluid.XpMath.pointsForLevel(30);
		long own = com.obscura.storage.fluid.XpMath.pointsForLevel(10);
		TestXp xp = new TestXp(at30 - own + 5);
		EnchantingArea a = enchantWithNetwork(h, p, xp, 10);
		check(h, a.slots.get(0).getItem().isEnchanted(), "sword not enchanted");
		check(h, xp.points == at30 - own + 5 - pay, "network points left " + xp.points);
		check(h, com.obscura.storage.fluid.XpTransfer.playerPoints(p) == own, "player points " + com.obscura.storage.fluid.XpTransfer.playerPoints(p));
		h.succeed();
	}

	/** Without network XP it is vanilla: 3 levels. */
	public static void enchantingNoNetworkXp(GameTestHelper h, ServerPlayer p) {
		TestXp xp = new TestXp(0);
		EnchantingArea a = enchantWithNetwork(h, p, xp, 30);
		check(h, a.slots.get(0).getItem().isEnchanted(), "sword not enchanted");
		check(h, p.experienceLevel == 27, "levels after enchanting: " + p.experienceLevel);
		h.succeed();
	}

	/** Too little XP in total: nothing changes anywhere. */
	public static void enchantingInsufficient(GameTestHelper h, ServerPlayer p) {
		TestXp xp = new TestXp(100);
		EnchantingArea a = enchantWithNetwork(h, p, xp, 5);
		check(h, !a.slots.get(0).getItem().isEnchanted(), "sword enchanted");
		check(h, xp.points == 100, "network points changed " + xp.points);
		check(h, com.obscura.storage.fluid.XpTransfer.playerPoints(p) == com.obscura.storage.fluid.XpMath.pointsForLevel(5), "player points " + com.obscura.storage.fluid.XpTransfer.playerPoints(p));
		checkStack(h, a.slots.get(1).getItem(), Items.LAPIS_LAZULI, 5, "lapis");
		h.succeed();
	}

	/** Enchanting without shelves: no offer above level 8, as at a bare vanilla table. More than 15 shelves don't fit. */
	public static void enchantingNoShelves(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENCHANTING);
		EnchantingArea a = enchanting(h, m, Items.BOOKSHELF, 0);
		int[] c = a.getMenu().costs;
		check(h, c[0] > 0 && c[2] <= 8 && c[1] <= 8, "offers without shelves: " + c[0] + " " + c[1] + " " + c[2]);
		check(h, a.getShelfSlot().getMaxStackSize(new ItemStack(Items.BOOKSHELF)) == EnchantingArea.MAX_SHELVES, "shelf slot max");
		check(h, !a.getShelfSlot().mayPlace(new ItemStack(Items.OAK_PLANKS)), "shelf slot takes planks");
		h.succeed();
	}

	/**
	 * A Compressed Bookshelf counts 1, like a bookshelf, also around a vanilla table (1.20.1 has no
	 * enchantment_power_provider tag: Forge asks the block's getEnchantPowerBonus, Fabric a mixin).
	 */
	public static void compressedBookshelf(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENCHANTING);
		EnchantingArea a = enchanting(h, m, Items.BOOKSHELF, 7);
		int[] plain = a.getMenu().costs.clone();
		a.getShelfSlot().set(new ItemStack(Content.compressedBookshelf.get(), 7));
		int[] c = a.getMenu().costs;
		check(h, java.util.Arrays.equals(plain, c), "7 compressed != 7 bookshelves: " + java.util.Arrays.toString(c) + " " + java.util.Arrays.toString(plain));
		check(h, EnchantingArea.shelfCount(a.getShelfSlot().container) == 7, "count");
		BlockPos table = new BlockPos(4, 2, 6), offset = new BlockPos(2, 0, 0);
		h.setBlock(table, Blocks.ENCHANTING_TABLE);
		check(h, !EnchantmentTableBlock.isValidBookShelf(h.getLevel(), h.absolutePos(table), offset), "air counts as a shelf");
		h.setBlock(table.offset(offset), Content.compressedBookshelf.get());
		check(h, EnchantmentTableBlock.isValidBookShelf(h.getLevel(), h.absolutePos(table), offset), "not a shelf for a vanilla table");
		h.succeed();
	}

	/** Closing the menu: sword and lapis go back into the network, the shelves stay in the terminal. */
	public static void enchantingItemsSafe(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h, new ItemStack(Items.COBBLESTONE));
		whenReady(h, te, () -> {
			WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENCHANTING);
			EnchantingArea a = enchanting(h, m, Items.BOOKSHELF, 15);
			a.slots.get(1).set(new ItemStack(Items.LAPIS_LAZULI, 3));
			m.removed(p);
			check(h, count(h, CHEST, Items.IRON_SWORD) == 1 && count(h, CHEST, Items.LAPIS_LAZULI) == 3, "sword/lapis not back in the network");
			checkStack(h, te.getBookshelves().getItem(0), Items.BOOKSHELF, 15, "shelves in the terminal");
			WorkshopTerminalMenu again = open(p, te);
			checkStack(h, ((EnchantingArea) again.getArea(WorkshopMode.ENCHANTING)).getShelfSlot().getItem(), Items.BOOKSHELF, 15, "shelves after reopening");
			h.succeed();
		});
	}

	/** Ender chest mode shows the player's own ender chest: reading and writing reach it, another player sees their own. */
	public static void enderChest(GameTestHelper h, ServerPlayer p, ServerPlayer other) {
		WorkshopTerminalBlockEntity te = network(h);
		p.getEnderChestInventory().clearContent();
		other.getEnderChestInventory().clearContent();
		p.getEnderChestInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
		other.getEnderChestInventory().setItem(0, new ItemStack(Items.EMERALD, 5));
		WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENDER_CHEST);
		WorkArea a = m.getArea(WorkshopMode.ENDER_CHEST);
		check(h, a.slots.size() == 27, "ender slots: " + a.slots.size());
		checkStack(h, a.slots.get(0).getItem(), Items.DIAMOND, 3, "own ender chest");
		m.setCarried(new ItemStack(Items.GOLD_INGOT, 2));
		m.clicked(a.slots.get(26).index, 0, ClickType.PICKUP, p);
		checkStack(h, p.getEnderChestInventory().getItem(26), Items.GOLD_INGOT, 2, "written to the ender chest");

		WorkshopTerminalMenu m2 = openMode(h, other, te, WorkshopMode.ENDER_CHEST);
		checkStack(h, m2.getArea(WorkshopMode.ENDER_CHEST).slots.get(0).getItem(), Items.EMERALD, 5, "the other player's ender chest");
		check(h, m2.getArea(WorkshopMode.ENDER_CHEST).slots.get(26).getItem().isEmpty(), "the other player sees the first one's ender chest");
		m.removed(p);
		checkStack(h, p.getEnderChestInventory().getItem(0), Items.DIAMOND, 3, "ender chest kept on close");
		h.succeed();
	}

	/** Shift-clicks: player inventory -> ender chest, ender chest -> network, network list -> ender chest. */
	public static void enderChestShiftClick(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h, new ItemStack(Items.COBBLESTONE), new ItemStack(Items.IRON_INGOT, 10));
		whenReady(h, te, () -> {
			p.getEnderChestInventory().clearContent();
			WorkshopTerminalMenu m = openMode(h, p, te, WorkshopMode.ENDER_CHEST);
			WorkArea a = m.getArea(WorkshopMode.ENDER_CHEST);
			p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 4));
			Slot hotbar0 = null;
			for (Slot s : m.slots)if (s.container == p.getInventory() && s.getContainerSlot() == 0)hotbar0 = s;
			m.clicked(hotbar0.index, 0, ClickType.QUICK_MOVE, p);
			check(h, p.getEnderChestInventory().countItem(Items.DIAMOND) == 4 && p.getInventory().countItem(Items.DIAMOND) == 0, "inventory -> ender chest");
			int slot = -1;
			for (Slot s : a.slots)if (s.getItem().is(Items.DIAMOND))slot = s.index;
			m.clicked(slot, 0, ClickType.QUICK_MOVE, p);
			check(h, count(h, CHEST, Items.DIAMOND) == 4 && p.getEnderChestInventory().countItem(Items.DIAMOND) == 0, "ender chest -> network");
			m.onInteract(new StoredItemStack(new ItemStack(Items.IRON_INGOT)), SlotAction.SHIFT_PULL, false);
			check(h, p.getEnderChestInventory().countItem(Items.IRON_INGOT) == 10 && count(h, CHEST, Items.IRON_INGOT) == 0, "network -> ender chest");
			h.succeed();
		});
	}

	/** Review fix: the slots of a mode that is not open (here: no grindstone installed) can't be clicked. */
	public static void hiddenSlotsLocked(GameTestHelper h, ServerPlayer p) {
		WorkshopTerminalBlockEntity te = network(h);
		WorkshopTerminalMenu m = open(p, te);
		Slot in = m.getArea(WorkshopMode.GRINDSTONE).slots.get(0);
		m.setCarried(new ItemStack(Items.IRON_SWORD));
		m.clicked(in.index, 0, ClickType.PICKUP, p);
		check(h, !in.hasItem(), "an item went into the hidden grindstone");
		checkStack(h, m.getCarried(), Items.IRON_SWORD, 1, "cursor");
		h.succeed();
	}

	/** The upgrades are saved with the block and dropped when it is broken. */
	public static void upgradesSavedAndDropped(GameTestHelper h) {
		WorkshopTerminalBlockEntity te = network(h);
		install(te, WorkshopMode.GRINDSTONE);
		install(te, WorkshopMode.ENCHANTING);
		te.getBookshelves().setItem(0, new ItemStack(Items.BOOKSHELF, 5));
		CompoundTag tag = te.saveWithFullMetadata();
		BlockEntity copy = BlockEntity.loadStatic(te.getBlockPos(), te.getBlockState(), tag);
		check(h, copy instanceof WorkshopTerminalBlockEntity w && w.isInstalled(WorkshopMode.GRINDSTONE)
				&& w.isInstalled(WorkshopMode.ENCHANTING) && !w.isInstalled(WorkshopMode.ANVIL) && w.getBookshelves().getItem(0).getCount() == 5, "loaded upgrades");
		h.destroyBlock(TERMINAL);
		h.assertItemEntityPresent(Items.GRINDSTONE, TERMINAL, 2);
		h.assertItemEntityPresent(Items.ENCHANTING_TABLE, TERMINAL, 2);
		h.assertItemEntityPresent(Items.BOOKSHELF, TERMINAL, 2);
		h.succeed();
	}
}
