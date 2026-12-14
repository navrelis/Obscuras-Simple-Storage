package com.obscura.storage.emi;

import com.obscura.storage.Content;
import com.obscura.storage.screen.AbstractStorageTerminalScreen;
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

@EmiEntrypoint
public class EMIPlugin implements EmiPlugin {

	@Override
	public void register(EmiRegistry registry) {
		registry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, EmiStack.of(Content.craftingTerminal.get()));
		registry.addWorkstation(VanillaEmiRecipeCategories.CRAFTING, EmiStack.of(Content.workshopTerminal.get()));
		// Legacy filtered connector is no longer obtainable, hide it
		registry.removeEmiStacks(EmiStack.of(Content.invCableConnectorFiltered.get()));
		// No longer craftable, kept registered only for old worlds
		registry.removeEmiStacks(EmiStack.of(Content.invHopperBasic.get()));
		registry.addRecipeHandler(Content.craftingTerminalCont.get(), new EmiTransferHandler());
		registry.addRecipeHandler(WorkshopTerminalScreen.menuType(), new EmiTransferHandler());
		registry.addGenericDragDropHandler(new EmiGhostIngredientHandler());
		// v6.0 FLUID: the Items/Fluids tabs of the terminals
		// generic: EMI matches a class exactly, the terminal screens are subclasses
		registry.addGenericExclusionArea((screen, consumer) -> {
			if(screen instanceof AbstractStorageTerminalScreen<?> t)t.getExclusionAreas(r -> consumer.accept(new dev.emi.emi.api.widget.Bounds(r.getX(), r.getY(), r.getWidth(), r.getHeight())));
		});
		registry.addGenericStackProvider((scr, x, y) -> {
			if(scr instanceof AbstractStorageTerminalScreen<?> t) {
				net.minecraft.world.inventory.Slot sl = t.getSlotUnderMouse();
				if(sl != null)return new EmiStackInteraction(EmiStack.of(sl.getItem()), null, false);
			}
			return EmiStackInteraction.EMPTY;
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
