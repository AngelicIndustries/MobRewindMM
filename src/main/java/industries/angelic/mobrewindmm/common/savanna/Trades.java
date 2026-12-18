package industries.angelic.mobrewindmm.common.savanna;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.mobrewindmm.common.ClawedLog;

final class Trades {

    private static final Item GOLD = Items.gold_nugget;
    private static final Item LOG = Item.getItemFromBlock(ClawedLog.INSTANCE);
    private static final Item F = Items.feather;
    private static final Offer[] OFFERS = { new Offer(GOLD, 4, LOG, 1, 9), new Offer(GOLD, 7, LOG, 2, 9),
        new Offer(GOLD, 5, Items.cooked_chicken, 2, 2), new Offer(GOLD, 4, Items.cooked_chicken, 1, 2),
        new Offer(GOLD, 7, Items.cooked_porkchop, 2, 2), new Offer(GOLD, 4, Items.cooked_porkchop, 1, 2),
        new Offer(GOLD, 1, F, 4, 2), new Offer(GOLD, 1, Items.stick, 12, 2),
        new Offer(GOLD, 3, GameRegistry.findItem("campfirebackport", "campfire"), 1, 2),
        new Offer(Items.melon, 3, GOLD, 5, 2), new Offer(Items.chicken, 1, GOLD, 3, 2),
        new Offer(Items.chicken, 1, GOLD, 4, 2), new Offer(Items.porkchop, 1, GOLD, 6, 2),
        new Offer(GameRegistry.findItem("etfuturum", "beetroot"), 3, GOLD, 6, 2),
        new Offer(Items.fish, 2, 1, GOLD, 8, 1), new Offer(Items.fish, 2, GOLD, 7, 1),
        new Offer(Items.flint, 2, F, 5, 2), new Offer(F, 5, Items.flint, 2, 2),
        new Offer(Item.getItemFromBlock(Blocks.sapling), 2, 4, GOLD, 4, 2), new Offer(Items.bone, 3, GOLD, 4, 1),
        new Offer(Items.bone, 2, GOLD, 2, 1) };

    static final class Offer {

        final ItemStack cost, reward;
        final int weight;

        Offer(Item a, int n, Item b, int m, int w) {
            this(a, n, 0, b, m, w);
        }

        Offer(Item a, int n, int meta, Item b, int m, int w) {
            cost = new ItemStack(a, n, meta);
            reward = new ItemStack(b, m);
            weight = a == null || b == null ? 0 : w;
        }
    }

    static void roll(Umvuthana u) {
        int sum = 0;
        for (Offer o : OFFERS) sum += o.weight;
        int k = u.getRNG()
            .nextInt(sum);
        for (int i = 0; i < OFFERS.length; i++) if ((k -= OFFERS[i].weight) < 0) {
            u.offer = i;
            break;
        }
        u.offerTime = 6000 + u.getRNG()
            .nextInt(18001);
    }

    static Offer get(int id) {
        return id >= 0 && id < OFFERS.length && OFFERS[id].weight > 0 ? OFFERS[id] : null;
    }

    private Trades() {}
}
