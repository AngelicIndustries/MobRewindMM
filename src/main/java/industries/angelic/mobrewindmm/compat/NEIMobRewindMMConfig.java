package industries.angelic.mobrewindmm.compat;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.recipe.BrewingRecipeHandler;
import codechicken.nei.recipe.BrewingRecipeHandler.BrewingRecipe;
import industries.angelic.mobrewindmm.Tags;
import industries.angelic.mobrewindmm.common.item.MMItems;
import industries.angelic.mobrewindmm.common.item.NagaFang;

public final class NEIMobRewindMMConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        // NEI infers recipes from metadata without firing PotionBrewEvent.
        BrewingRecipeHandler.apotions.removeIf(recipe -> recipe.ingredient.item.getItem() == MMItems.NAGA_FANG);
        ItemStack normal = NagaFang.potion(false, false);
        ItemStack extended = NagaFang.potion(true, false);
        add(MMItems.NAGA_FANG, new ItemStack(Items.potionitem, 1, 16), normal);
        add(Items.redstone, normal, extended);
        add(Items.gunpowder, normal, NagaFang.potion(false, true));
        add(Items.gunpowder, extended, NagaFang.potion(true, true));
    }

    private static void add(Item ingredient, ItemStack input, ItemStack output) {
        BrewingRecipeHandler.apotions.add(new BrewingRecipe(new ItemStack(ingredient), input, output));
        API.addItemListEntry(output);
    }

    @Override
    public String getName() {
        return "Mob Rewind: MM";
    }

    @Override
    public String getVersion() {
        return Tags.VERSION;
    }
}
