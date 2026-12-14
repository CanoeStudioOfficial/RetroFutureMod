package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import com.canoestudio.retrofuturecore.presentation.option.ToggleOption;
import com.canoestudio.retrofuturecore.recipe.book.SmeltingBook;
import com.canoestudio.retrofuturecore.recipe.book.SmeltingBooks;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class Look113 {

    private static final String UA = "retrofutureupdateaquatic";

    public static final SliderOption BIOME_BLEND = new SliderOption(UA + ":biome_blend_radius", "options.biomeBlendRadius",
            OptionScreen.VIDEO, 0.0, 7.0, 1.0, 2.0);

    public static final ToggleOption AUTO_SUGGEST = new ToggleOption(UA + ":auto_suggestions", "options.autoSuggestCommands",
            OptionScreen.CHAT, true);

    public static volatile boolean furnaceBook;

    private Look113() {
    }

    static void register() {
        Contribution v113 = Presentation.core("1.13");
        v113.addSplashes("Thank you for the fish!", "All rumors are true!", "Truly gone fishing!")
                .gameOptionDefault("snooperEnabled", "false")
                .vanillaText(new ResourceLocation("retrofuturecore", "look/1.13/vanilla_text"));
        BIOME_BLEND.zeroKey("options.off").valueText(v -> {
            int side = 2 * (int) Math.round(v) + 1;
            return side + "x" + side;
        });
        v113.option(BIOME_BLEND.after("ENTITY_SHADOWS"));
        v113.option(AUTO_SUGGEST.after("REDUCED_DEBUG_INFO")).commandSuggestions(AUTO_SUGGEST);
        v113.replaceAsset("textures/gui/recipe_book.png", new ResourceLocation("retrofuturecore", "look/1.13/textures/gui/recipe_book.png"))
                .replaceAsset("textures/gui/recipe_button.png", new ResourceLocation("retrofuturecore", "look/1.13/textures/gui/recipe_button.png"));
        // The furnace book is registered once the backports have declared their versions (pre-init); the registry
        // events come after every mod's pre-init.
        MinecraftForge.EVENT_BUS.register(new Look113());
    }

    public static int biomeBlendRadius() {
        return (int) Math.round(BIOME_BLEND.get());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!furnaceBook && Presentation.installedNewest().isAtLeast("1.13")) {
            furnaceBook = true;
            // An older Update Aquatic jar registers the same book; the same id replaces it, so there is one.
            SmeltingBooks.register(SmeltingBook.furnace());
        }
    }
}
