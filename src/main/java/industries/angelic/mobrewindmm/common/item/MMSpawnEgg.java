package industries.angelic.mobrewindmm.common.item;

import java.util.List;
import java.util.function.Function;

import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.depensurer.api.DepEnsurerAPI;
import industries.angelic.mobrewindmm.MobRewindMM;
import industries.angelic.mobrewindmm.common.DisabledMobs;

/** Mod-local entity names keep eggs and spawners independent of global entity IDs. */
public final class MMSpawnEgg extends Item {

    private final String species, entityName;
    private final Function<World, ? extends EntityLiving> factory;
    private final int shell, spots;

    public MMSpawnEgg(String species, int shell, int spots, Function<World, ? extends EntityLiving> factory) {
        this.species = species;
        this.entityName = MobRewindMM.MODID + "." + species;
        this.shell = shell;
        this.spots = spots;
        this.factory = factory;
        setCreativeTab(CreativeTabs.tabMisc);
        setUnlocalizedName(MobRewindMM.MODID + ".spawn_egg_" + species);
    }

    public void register() {
        GameRegistry.registerItem(this, "spawn_egg_" + species);
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing face = BlockDispenser.func_149937_b(source.getBlockMetadata());
                if (spawn(
                    source.getWorld(),
                    stack,
                    source.getX() + 1.125 * face.getFrontOffsetX(),
                    source.getY() + 1.125 * face.getFrontOffsetY(),
                    source.getZ() + 1.125 * face.getFrontOffsetZ())) {
                    stack.stackSize--;
                }
                return stack;
            }
        });
    }

    private boolean available() {
        Class<?> type = (Class<?>) EntityList.stringToClassMapping.get(entityName);
        return type != null && !DisabledMobs.blocksModern(type) && DepEnsurerAPI.isPresent(MobRewindMM.MODID, "mm182");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!available() || !world.canMineBlock(player, x, y, z) || !player.canPlayerEdit(x, y, z, side, stack))
            return false;
        if (world.getBlock(x, y, z) == Blocks.mob_spawner) {
            if (world.isRemote) return true;
            if (!(world.getTileEntity(x, y, z) instanceof TileEntityMobSpawner spawner)) return false;
            spawner.func_145881_a()
                .setEntityName(entityName);
            spawner.markDirty();
            world.markBlockForUpdate(x, y, z);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return true;
        }
        EnumFacing face = EnumFacing.getFront(side);
        x += face.getFrontOffsetX();
        y += face.getFrontOffsetY();
        z += face.getFrontOffsetZ();
        if (!player.canPlayerEdit(x, y, z, side, stack)) return false;
        if (!world.isRemote && spawn(world, stack, x + .5, y, z + .5) && !player.capabilities.isCreativeMode)
            stack.stackSize--;
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        if (world.getBlock(x, y, z) instanceof BlockLiquid && world.canMineBlock(player, x, y, z)
            && player.canPlayerEdit(x, y, z, hit.sideHit, stack)
            && spawn(world, stack, x + .5, y, z + .5)
            && !player.capabilities.isCreativeMode) stack.stackSize--;
        return stack;
    }

    public boolean spawn(World world, ItemStack stack, double x, double y, double z) {
        if (world.isRemote || !available()) return false;
        EntityLiving mob = factory.apply(world);
        for (int lift = 0; lift <= 4; lift++) {
            mob.setLocationAndAngles(x, y + lift, z, world.rand.nextFloat() * 360, 0);
            if (!world.getCollidingBoundingBoxes(mob, mob.boundingBox)
                .isEmpty()) continue;
            mob.onSpawnWithEgg(null);
            mob.rotationYawHead = mob.renderYawOffset = mob.rotationYaw;
            if (stack.hasDisplayName()) mob.setCustomNameTag(stack.getDisplayName());
            return world.spawnEntityInWorld(mob);
        }
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List items) {
        if (available()) super.getSubItems(item, tab, items);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister icons) {}

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return Items.spawn_egg.getIconFromDamageForRenderPass(damage, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 0 ? shell : spots;
    }
}
