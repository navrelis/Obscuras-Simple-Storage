package com.obscura.storage.jei;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.menu.WorkshopTerminalMenu;
import com.obscura.storage.menu.workshop.WorkshopMode;
import com.obscura.storage.screen.AbstractFilteredScreen;
import com.obscura.storage.screen.CraftingTerminalScreen;
import com.obscura.storage.screen.PlatformContainerScreen;
import com.obscura.storage.util.IAutoFillTerminal;
import com.obscura.storage.util.IAutoFillTerminal.ISearchHandler;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

@JeiPlugin
public class JEIHandler implements IModPlugin {

	@Override
	public Identifier getPluginUid() {
		return Identifier.tryBuild(StorageMod.modid, "jei");
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		registration.addGuiContainerHandler(CraftingTerminalScreen.class, new IGuiContainerHandler<CraftingTerminalScreen>() {
			@SuppressWarnings("rawtypes")
			private IRecipeType<?>[] rt = new IRecipeType<?>[] { RecipeTypes.CRAFTING };

			@Override
			public Collection<IGuiClickableArea> getGuiClickableAreas(CraftingTerminalScreen containerScreen, double mouseX, double mouseY) {
				// the other Workshop modes have no crafting arrow, their own controls sit there
				if(containerScreen.getMenu() instanceof WorkshopTerminalMenu workshop && workshop.getMode() != WorkshopMode.CRAFTING)return List.of();
				int rowCount = containerScreen.getRowCount();
				IGuiClickableArea clickableArea = IGuiClickableArea.createBasic(83, 35 + rowCount * 18, 28, 23, rt);
				return List.of(clickableArea);
			}
		});
		registration.addGhostIngredientHandler(AbstractFilteredScreen.class, new JeiGhostIngredientHandler());
		registration.addGenericGuiContainerHandler(PlatformContainerScreen.class, new IGuiContainerHandler<PlatformContainerScreen<?>>() {

			@Override
			public List<Rect2i> getGuiExtraAreas(PlatformContainerScreen<?> s) {
				List<Rect2i> rects = new ArrayList<>();
				s.getExclusionAreas(b -> rects.add(new Rect2i(b.x(), b.y(), b.width(), b.height())));
				return rects;
			}
		});
	}

	@Override
	public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
		CraftingTerminalTransferHandler.registerTransferHandlers(registration);
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalyst(new ItemStack(Content.craftingTerminal.get()), new IRecipeType<?>[] { RecipeTypes.CRAFTING });
		registration.addRecipeCatalyst(new ItemStack(Content.workshopTerminal.get()), new IRecipeType<?>[] { RecipeTypes.CRAFTING });
	}

	private static IJeiRuntime jeiRuntime;
	@Override
	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		JEIHandler.jeiRuntime = jeiRuntime;
		// No longer craftable, kept registered only for old worlds
		jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(new ItemStack(Content.basicInvHopper.get())));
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
