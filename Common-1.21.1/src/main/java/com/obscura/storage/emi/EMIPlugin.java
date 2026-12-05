package com.obscura.storage.emi;

import com.obscura.storage.Content;
import com.obscura.storage.screen.AbstractStorageTerminalScreen;
import com.obscura.storage.screen.IScreen;
import com.obscura.storage.screen.WorkshopTerminalScreen;
import com.obscura.storage.util.IAutoFillTerminal;
import com.obscura.storage.util.IAutoFillTerminal.ISearchHandler;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.api.widget.Bounds;

@EmiEntrypoint
public class EMIPlugin implements EmiPlugin {

	@Override
	public void register(EmiRegistry registry) {
		registry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, EmiStack.of(Content.craftingTerminal.get()));
		// No longer craftable, kept registered only for old worlds
		registry.removeEmiStacks(EmiStack.of(Content.basicInvHopper.get()));
		registry.addRecipeHandler(Content.craftingTerminalMenu.get(), new EmiTransferHandler());
		registry.addRecipeHandler(WorkshopTerminalScreen.menuType(), new EmiTransferHandler());
		registry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, EmiStack.of(Content.workshopTerminal.get()));
		registry.addGenericDragDropHandler(new EmiGhostIngredientHandler());
		registry.addGenericStackProvider((scr, x, y) -> {
			if(scr instanceof AbstractStorageTerminalScreen<?> t) {
				net.minecraft.world.inventory.Slot sl = t.getSlotUnderMouse();
				if(sl != null)return new EmiStackInteraction(EmiStack.of(sl.getItem()), null, false);
			}
			return EmiStackInteraction.EMPTY;
		});
		registry.addGenericExclusionArea((s, r) -> {
			if (s instanceof IScreen sc) {
				sc.getExclusionAreas(b -> r.accept(new Bounds(b.x(), b.y(), b.width(), b.height())));
			}
		});
	}

	static {
		IAutoFillTerminal.updateSearch.add(new ISearchHandler() {

			@Override
			public void setSearch(String set) {
				EmiApi.setSearchText(set);
			}

			@Override
			public String getSearch() {
				return EmiApi.getSearchText();
			}

			@Override
			public String getName() {
				return "EMI";
			}
		});
	}
}
