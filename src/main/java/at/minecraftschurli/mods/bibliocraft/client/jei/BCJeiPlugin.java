package at.minecraftschurli.mods.bibliocraft.client.jei;

import at.minecraftschurli.mods.bibliocraft.BCConfig;
import at.minecraftschurli.mods.bibliocraft.api.BibliocraftApi;
import at.minecraftschurli.mods.bibliocraft.api.woodtype.BibliocraftWoodType;
import at.minecraftschurli.mods.bibliocraft.client.screen.FancyCrafterScreen;
import at.minecraftschurli.mods.bibliocraft.client.screen.PrintingTableScreen;
import at.minecraftschurli.mods.bibliocraft.content.fancycrafter.FancyCrafterMenu;
import at.minecraftschurli.mods.bibliocraft.content.printingtable.PrintingTableMenu;
import at.minecraftschurli.mods.bibliocraft.content.printingtable.PrintingTableRecipe;
import at.minecraftschurli.mods.bibliocraft.init.BCFluids;
import at.minecraftschurli.mods.bibliocraft.init.BCItems;
import at.minecraftschurli.mods.bibliocraft.init.BCMenus;
import at.minecraftschurli.mods.bibliocraft.init.BCRecipes;
import at.minecraftschurli.mods.bibliocraft.util.BCUtil;
import at.minecraftschurli.mods.bibliocraft.util.CompatUtil;
import at.minecraftschurli.mods.bibliocraft.util.Translations;
import at.minecraftschurli.mods.bibliocraft.util.holder.GroupedHolder;
import at.minecraftschurli.mods.bibliocraft.util.holder.GroupingDeferredHolder;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.fabric.constants.FabricTypes;
import mezz.jei.api.fabric.ingredients.fluids.JeiFluidIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import at.minecraftschurli.mods.bibliocraft.util.Lazy;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

@JeiPlugin
public final class BCJeiPlugin implements IModPlugin {
    private static final Identifier UID = BCUtil.bcLoc("jei_plugin");
    private static final Lazy<BibliocraftWoodType> OAK = Lazy.of(() -> BCUtil.nonNull(BibliocraftApi.getWoodTypeRegistry().get(BCUtil.mcLoc("oak"))));
    private static final DyeColor WHITE = DyeColor.WHITE;
    private static final Lazy<List<GroupedHolder<BibliocraftWoodType, Item, ?>>> WOOD_TYPE_DEFERRED_HOLDERS =
            Lazy.of(() -> List.of(BCItems.BOOKCASE, BCItems.FANCY_ARMOR_STAND, BCItems.FANCY_CLOCK, BCItems.FANCY_CRAFTER, BCItems.GRANDFATHER_CLOCK, BCItems.LABEL, BCItems.POTION_SHELF, BCItems.SHELF, BCItems.TABLE, BCItems.TOOL_RACK));
    private static final Lazy<List<GroupedHolder<DyeColor, Item, ?>>> COLORED_DEFERRED_HOLDERS =
            Lazy.of(() -> List.of(BCItems.FANCY_GOLD_LAMP, BCItems.FANCY_IRON_LAMP, BCItems.FANCY_GOLD_LANTERN, BCItems.FANCY_IRON_LANTERN));
    private static final Lazy<List<GroupedHolder.Nested<BibliocraftWoodType, DyeColor, Item, ?>>> COLORED_WOOD_TYPE_DEFERRED_HOLDERS =
            Lazy.of(() -> List.of(BCItems.DISPLAY_CASE, BCItems.SEAT, BCItems.SMALL_SEAT_BACK, BCItems.RAISED_SEAT_BACK, BCItems.FLAT_SEAT_BACK, BCItems.TALL_SEAT_BACK, BCItems.FANCY_SEAT_BACK));
    private static Collection<RecipeHolder<?>> synchronizedRecipes = List.of();

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(BCItems.SWORD_PEDESTAL.get(), DyedColorSubtypeInterpreter.INSTANCE);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new PrintingTableRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!BCConfig.JEI_SHOW_WOOD_TYPES) {
            for (GroupedHolder<BibliocraftWoodType, Item, ?> holder : WOOD_TYPE_DEFERRED_HOLDERS.get()) {
                registration.addIngredientInfo(holder.get(OAK.get()), Translations.ALL_WOOD_TYPES);
            }
        }
        if (!BCConfig.JEI_SHOW_COLOR_TYPES) {
            if (!BCConfig.JEI_SHOW_WOOD_TYPES) {
                for (GroupedHolder.Nested<BibliocraftWoodType, DyeColor, Item, ?> holder : COLORED_WOOD_TYPE_DEFERRED_HOLDERS.get()) {
                    registration.addIngredientInfo(holder.get(OAK.get(), WHITE), Translations.ALL_COLORS_AND_WOOD_TYPES);
                }
            } else {
                for (GroupedHolder.Nested<BibliocraftWoodType, DyeColor, Item, ?> holder : COLORED_WOOD_TYPE_DEFERRED_HOLDERS.get()) {
                    for (BibliocraftWoodType woodType : BibliocraftApi.getWoodTypeRegistry().getAll()) {
                        registration.addIngredientInfo(holder.get(woodType, WHITE), Translations.ALL_COLORS);
                    }
                }
            }
            for (GroupedHolder<DyeColor, Item, ?> holder : COLORED_DEFERRED_HOLDERS.get()) {
                registration.addIngredientInfo(holder.get(WHITE), Translations.ALL_COLORS);
            }
        }
        @SuppressWarnings("unchecked")
        List<RecipeHolder<PrintingTableRecipe>> printingTableRecipes = synchronizedRecipes.stream()
                .filter(holder -> holder.value().getType().equals(BCRecipes.PRINTING_TABLE.get()))
                .map(holder -> (RecipeHolder<PrintingTableRecipe>) holder)
                .toList();
        registration.addRecipes(PrintingTableRecipeCategory.TYPE, printingTableRecipes);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(FancyCrafterMenu.class, BCMenus.FANCY_CRAFTER.get(), RecipeTypes.CRAFTING, 0, 9, 10, 44);
        registration.addRecipeTransferHandler(PrintingTableMenu.class, BCMenus.PRINTING_TABLE.get(), PrintingTableRecipeCategory.TYPE, 0, 10, 11, 36);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (BCConfig.JEI_SHOW_WOOD_TYPES) {
            registration.addCraftingStation(RecipeTypes.CRAFTING, BCItems.FANCY_CRAFTER.values().toArray(ItemLike[]::new));
        } else {
            registration.addCraftingStation(RecipeTypes.CRAFTING, BCItems.FANCY_CRAFTER.get(OAK.get()));
        }
        registration.addCraftingStation(PrintingTableRecipeCategory.TYPE, BCItems.PRINTING_TABLE, BCItems.IRON_PRINTING_TABLE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(FancyCrafterScreen.class, 88, 32, 28, 23, RecipeTypes.CRAFTING);
        registration.addRecipeClickArea(PrintingTableScreen.class, 108, 28, 28, 23, PrintingTableRecipeCategory.TYPE);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        if (!BCConfig.JEI_SHOW_WOOD_TYPES) {
            for (GroupedHolder<BibliocraftWoodType, Item, ?> holder : WOOD_TYPE_DEFERRED_HOLDERS.get()) {
                removeAllExcept(runtime, holder, holder.get(OAK.get()));
            }
        }
        if (!BCConfig.JEI_SHOW_COLOR_TYPES) {
            if (!BCConfig.JEI_SHOW_WOOD_TYPES) {
                for (GroupedHolder.Nested<BibliocraftWoodType, DyeColor, Item, ?> holder : COLORED_WOOD_TYPE_DEFERRED_HOLDERS.get()) {
                    removeAllExcept(runtime, holder, holder.get(OAK.get(), WHITE));
                }
            } else {
                for (GroupedHolder.Nested<BibliocraftWoodType, DyeColor, Item, ?> holder : COLORED_WOOD_TYPE_DEFERRED_HOLDERS.get()) {
                    for (BibliocraftWoodType woodType : BibliocraftApi.getWoodTypeRegistry().getAll()) {
                        removeAllExcept(runtime, holder, holder.get(woodType, WHITE));
                    }
                }
            }
            for (GroupedHolder<DyeColor, Item, ?> holder : COLORED_DEFERRED_HOLDERS.get()) {
                removeAllExcept(runtime, holder, holder.get(WHITE));
            }
        }
        if (!CompatUtil.hasSoulCandles()) {
            remove(runtime, Stream.of(BCItems.SOUL_FANCY_GOLD_LANTERN, BCItems.SOUL_FANCY_IRON_LANTERN).map(Supplier::get).map(ItemStack::new).toList());
        }
        runtime.getIngredientManager().removeIngredientsAtRuntime(FabricTypes.FLUID_STACK, List.of(new JeiFluidIngredient(FluidVariant.of(BCFluids.EXPERIENCE.get()), 1000)));
    }

    public static void setRecipeMap(Collection<RecipeHolder<?>> synchronizedRecipes) {
        BCJeiPlugin.synchronizedRecipes = synchronizedRecipes;
    }

    private void remove(IJeiRuntime runtime, List<ItemStack> list) {
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, list);
    }

    private void removeAllExcept(IJeiRuntime runtime, GroupingDeferredHolder<Item, ?> holder, Item except) {
        remove(runtime, holder.values().stream().filter(e -> e != except).map(ItemStack::new).toList());
    }
}
