package com.obscura.storage.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.obscura.storage.platform.RegistryIds;
import com.obscura.storage.components.StackData;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.obscura.storage.Content;
import com.obscura.storage.block.BasicInventoryHopperBlock;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.client.ClientUtil;
import com.obscura.storage.components.ConfiguratorComponent;
import com.obscura.storage.doctor.DoctorCommand;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.PlatformInventoryAccess;
import com.obscura.storage.menu.InventoryConfiguratorMenu;
import com.obscura.storage.migration.LegacyItemComponents;
import com.obscura.storage.platform.PlatformItem;

public class InventoryConfiguratorItem extends PlatformItem implements ILeftClickListener, ListTooltip , VerifiesComponents {

	/** Settings saved by the 1.20.1 builds (custom data) move to their components, see LegacyItemComponents. */
	@Override
	public void verifyComponentsAfterLoad(ItemStack stack) {
		LegacyItemComponents.onLoad(stack);
	}

	public InventoryConfiguratorItem() {
		super(RegistryIds.item().stacksTo(1).component(Content.configuratorComponent.get(), ConfiguratorComponent.empty()));
	}

	@Override
	public InteractionResult onRightClick(Player player, ItemStack stack, BlockPos pos, InteractionHand hand) {
		//Right click
		// Runs before the block's useItemOn. The Basic Inventory Hopper (in the inventory_configurator_skip tag,
		// it has no block filter) uses the configurator to switch its mode/amount, handle it here and stop
		// so the configurator neither becomes the hopper filter nor runs its own action.
		if (!player.isSpectator() && player.level().getBlockState(pos).getBlock() instanceof BasicInventoryHopperBlock) {
			if (!player.level().isClientSide())
				BasicInventoryHopperBlock.useConfigurator(player.level(), pos, player);
			return InteractionResult.SUCCESS;
		}
		if (!player.level().isClientSide())
			action(player.level(), player, stack, true, pos, hand);
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		action(level, player, player.getItemInHand(hand), true, null, hand);
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity entity) {
		return false;
	}

	@Override
	public boolean onLeftClick(ItemStack itemstack, BlockPos pos, Player player) {
		//Left Click
		if (!player.level().isClientSide())
			action(player.level(), player, itemstack, false, pos, InteractionHand.MAIN_HAND);
		return true;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
		if (!level.isClientSide() && entity instanceof Player player) {
			if (stack != player.getItemInHand(InteractionHand.MAIN_HAND) && stack != player.getItemInHand(InteractionHand.OFF_HAND)) {
				ConfiguratorComponent c = StackData.get(stack, StackData.CONFIGURATOR);
				if (c.showInvBox() || c.massSelect()) {
					StackData.set(stack, StackData.CONFIGURATOR, c.hiddenItem(level.getGameTime()));
				}
			}
		}
	}

	private void action(Level level, Player player, ItemStack stack, boolean rclk, BlockPos useOn, InteractionHand hand) {
		var c = new ConfiguratorComponent.Configurator(stack, level.getGameTime());
		if (c.debounce()) {
			return;
		}
		if (c.isBound()) {
			int x = c.bound().getX();
			int y = c.bound().getY();
			int z = c.bound().getZ();
			BlockPos pos = new BlockPos(x, y, z);
			if (player.distanceToSqr(x, y, z) < 16*16 && level.isLoaded(pos)) {
				BlockFilter f = BlockFilter.getOrCreateFilterAt(level, pos);
				if (f == null) {
					StackData.set(stack, StackData.CONFIGURATOR, ConfiguratorComponent.empty());
				} else if (useOn != null && c.selecting() && !(player.isSecondaryUseActive() && rclk)) {
					if (rclk) {
						if (!useOn.equals(pos)) {
							if (!f.removeConnected(useOn))
								f.addConnected(level, useOn);
							c.setSelection(f.getConnectedBlocks());
							return;
						}
					} else if (!player.isSecondaryUseActive()) {
						//box select
						if (c.massSelect()) {
							int sx = c.boxStart().getX();
							int sy = c.boxStart().getY();
							int sz = c.boxStart().getZ();

							AABB bb = new AABB(sx, sy, sz, useOn.getX(), useOn.getY(), useOn.getZ());

							if (bb.getXsize() * bb.getYsize() * bb.getZsize() < 64) {
								BlockPos.betweenClosedStream(bb).forEach(p -> f.addConnected(level, p));
								c.massSelectEnd(f.getConnectedBlocks());
							} else {
								player.displayClientMessage(Component.translatable("chat.simple_storage_remastered.area_too_big"), true);
								c.massSelectEnd();
							}
						} else {
							c.massSelectStart(useOn);
						}
						return;
					} else {
						c.massSelectEnd();
						return;
					}
					c.clear();
				} else if(rclk) {
					openMenu(level, player, pos, f, hand);
					c.clear();
					return;
				}
			}
		}
		if (useOn != null && player.distanceToSqr(useOn.getX(), useOn.getY(), useOn.getZ()) < 256) {
			if (!rclk && level.getBlockEntity(useOn) instanceof InventoryConnectorBlockEntity ic) {
				c.clear();
				c.showInvBox(ic.getConnectedBlocks());
				// One line network summary for everyone (Network Doctor, no timings)
				if (player instanceof ServerPlayer sp && ic.getDoctorStats() != null)
					sp.sendSystemMessage(DoctorCommand.summaryLine(ic, sp.level().getServer()));
				return;
			}
			BlockFilter f = BlockFilter.findBlockFilterAt(level, useOn);
			if (f == null)return;
			if (rclk) {
				//Open UI
				openMenu(level, player, useOn, f, hand);
				f.getConnectedBlocks().forEach(pos -> {
					if (!pos.equals(f.getMainPos()))
						PlatformInventoryAccess.removeBlockFilterAt(level, pos);
				});
			}
			c.showInvBox(f.getConnectedBlocks());
		}
		if (rclk) {
			player.displayClientMessage(Component.translatable("tooltip.simple_storage_remastered.inventory_configurator.selection"), true);
		}
	}

	private void openMenu(Level level, Player player, BlockPos pos, BlockFilter f, InteractionHand hand) {
		BlockEntity be = level.getBlockEntity(pos);
		Component blockName = null;
		if (be instanceof Nameable n)blockName = n.getDisplayName();
		if (blockName == null)blockName = level.getBlockState(pos).getBlock().getName();
		final var fbn = blockName;
		player.openMenu(new MenuProvider() {

			@Override
			public AbstractContainerMenu createMenu(int p_39954_, Inventory p_39955_, Player p_39956_) {
				return new InventoryConfiguratorMenu(p_39954_, p_39955_, pos, f, hand);
			}

			@Override
			public Component getDisplayName() {
				return Component.translatable("menu.simple_storage_remastered.inventory_configurator", fbn);
			}
		});
	}

	@Override
	public void appendTooltip(ItemStack itemStack, TooltipContext tooltipContext, List<Component> tooltip,
			TooltipFlag tooltipFlag) {
		ClientUtil.tooltip("inventory_configurator", tooltip);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
		ListTooltip.add(this, stack, context, out, flag);
	}
}
