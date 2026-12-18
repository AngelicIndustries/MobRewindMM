package industries.angelic.mobrewindmm.common.wrought;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.WeightedRandom;

import com.bobmowzie.mowziesmobs.server.entity.wroughtnaut.EntityWroughtnaut;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.mobrewindmm.config.WroughtConfig;

public final class BackSword {

    public static final int SLOT = 26;

    private static final class Choice extends WeightedRandom.Item {

        final Item item;
        final int meta;

        Choice(Item item, int meta, int weight) {
            super(weight);
            this.item = item;
            this.meta = meta;
        }
    }

    public static ItemStack get(EntityWroughtnaut boss) {
        return boss.getDataWatcher()
            .getWatchableObjectItemStack(SLOT);
    }

    public static ItemStack roll(EntityWroughtnaut boss) {
        List<Choice> pool = choices(Integer.toString(boss.dimension));
        if (pool.isEmpty()) pool = choices("*");
        if (pool.isEmpty()) addSwords(pool, WroughtConfig.VANILLA_SWORDS);
        Random random = boss.getRNG();
        Choice choice = (Choice) WeightedRandom.getRandomItem(random, pool);
        ItemStack sword = new ItemStack(choice.item, 1, choice.meta);
        if (sword.isItemStackDamageable()) {
            int wear = 60 + random.nextInt(31);
            int damage = (int) Math.round(sword.getMaxDamage() * (wear / 100D));
            sword.setItemDamage(Math.max(1, damage));
        }
        return sword;
    }

    private static List<Choice> choices(String dimension) {
        List<Choice> pool = new ArrayList<>();
        for (String row : WroughtConfig.backSwords) {
            String[] parts = row.split("=", 2);
            if (parts.length != 2 || !dimension.equals(parts[0].trim())) continue;
            addSwords(pool, parts[1]);
        }
        return pool;
    }

    private static void addSwords(List<Choice> pool, String entries) {
        for (String entry : entries.split(",")) {
            Choice sword = resolve(entry.trim());
            if (sword != null) pool.add(sword);
        }
    }

    private static Choice resolve(String id) {
        int colon = id.indexOf(':');
        if (colon <= 0) return null;
        int weight = 1, meta = 0;
        try {
            int star = id.lastIndexOf('*');
            if (star > colon) {
                weight = Short.parseShort(id.substring(star + 1));
                if (weight <= 0) return null;
                id = id.substring(0, star);
            }
            int at = id.lastIndexOf('@');
            if (at > colon) {
                meta = Short.parseShort(id.substring(at + 1));
                if (meta < 0) return null;
                id = id.substring(0, at);
            }
        } catch (NumberFormatException invalid) {
            return null;
        }
        Item item = GameRegistry.findItem(id.substring(0, colon), id.substring(colon + 1));
        return item == null ? null : new Choice(item, meta, weight);
    }

    public static boolean take(EntityWroughtnaut boss, EntityPlayer player) {
        ItemStack sword = get(boss);
        if (sword == null || !boss.isEntityAlive()
            || !player.isEntityAlive()
            || player.worldObj != boss.worldObj
            || player.getDistanceSqToEntity(boss) > 36
            || player.inventory.getFirstEmptyStack() < 0) return false;
        double yaw = Math.toRadians(boss.renderYawOffset);
        double forward = (player.posZ - boss.posZ) * Math.cos(yaw) - (player.posX - boss.posX) * Math.sin(yaw);
        if (forward >= 0 || !player.canEntityBeSeen(boss)) return false;
        if (boss.worldObj.isRemote) return true;
        if (!player.inventory.addItemStackToInventory(sword.copy())) return false;
        boss.getDataWatcher()
            .updateObject(SLOT, null);
        Wrought.wake(boss);
        ((Wrought.State) boss).mm$spinDelay(boss.getAnimation() == EntityWroughtnaut.ACTIVATE_ANIMATION ? 5 : 1);
        return true;
    }
}
