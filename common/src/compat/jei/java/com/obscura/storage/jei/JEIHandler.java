package com.obscura.storage.jei;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.menu.workshop.WorkshopMode;
import com.obscura.storage.screen.AbstractFilteredScreen;
import com.obscura.storage.screen.CraftingTerminalScreen;
import com.obscura.storage.util.IAutoFillTerminal;
import com.obscura.storage.util.IAutoFillTerminal.ISearchHandler;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

@JeiPlugin
public class JEIHandler implements IModPlugin {

	@Override
	public ResourceLocation getPluginUid() {
		return new ResourceLocation(StorageMod.modid, "jei");
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		registration.addGuiContainerHandler(CraftingTerminalScreen.class, new mezz.jei.api.gui.handlers.IGuiContainerHandler<CraftingTerminalScreen>() {
			@Override
			public java.util.Collection<mezz.jei.api.gui.handlers.IGuiClickableArea> getGuiClickableAreas(CraftingTerminalScreen containerScreen, double mouseX, double mouseY) {
				// the other Workshop modes have no crafting arrow, their own controls sit there
				if(containerScreen.getMenu() instanceof WorkshopTerminalMenu workshop && workshop.getMode() != WorkshopMode.CRAFTING)return List.of();
				return List.of(mezz.jei.api.gui.handlers.IGuiClickableArea.createBasic(83, 35 + containerScreen.getRowCount() * 18, 28, 23, RecipeTypes.CRAFTING));
			}
		});
		registration.addGhostIngredientHandler(AbstractFilteredScreen.class, new JeiGhostIngredientHandler());
		// v6.0 FLUID: the Items/Fluids tabs of the terminals
		registration.addGenericGuiContainerHandler(com.obscura.storage.screen.AbstractStorageTerminalScreen.class, new mezz.jei.api.gui.handlers.IGuiContainerHandler<com.obscura.storage.screen.AbstractStorageTerminalScreen<?>>() {
			@Override
			public List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(com.obscura.storage.screen.AbstractStorageTerminalScreen<?> screen) {
				List<net.minecraft.client.renderer.Rect2i> l = new java.util.ArrayList<>();
				screen.getExclusionAreas(l::add);
				return l;
			}
		});
	}

	@Override
	public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
		CraftingTerminalTransferHandler.registerTransferHandlers(registration);
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalyst(new ItemStack(Content.craftingTerminal.get()), new RecipeType[] { RecipeTypes.CRAFTING });
		registration.addRecipeCatalyst(new ItemStack(Content.workshopTerminal.get()), new RecipeType[] { RecipeTypes.CRAFTING });
	}
	private static IJeiRuntime jeiRuntime;
	@Override
	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		JEIHandler.jeiRuntime = jeiRuntime;
		// Legacy filtered connector is no longer obtainable, hide it
		jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(new ItemStack(Content.invCableConnectorFiltered.get())));
		// No longer craftable, kept registered only for old worlds
		jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(new ItemStack(Content.invHopperBasic.get())));
	}

	static {
		IAutoFillTerminal.updateSearch.add(new ISearchHandler() {

			@Override
			public void setSearch(String text) {
				if (jeiRuntime != null) {
					if (jeiRuntime.getIngredientFilter() != null) {
						jeiRuntime.getIngredientFilter().setFilterText(text);
					}
				}
			}

			@Override
			public String getSearch() {
				if (jeiRuntime != null) {
					if (jeiRuntime.getIngredientFilter() != null) {
						return jeiRuntime.getIngredientFilter().getFilterText();
					}
				}
				return "";
			}

			@Override
			public String getName() {
				return "JEI";
			}
		});
	}
}
