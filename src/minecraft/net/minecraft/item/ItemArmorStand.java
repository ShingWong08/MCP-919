package net.minecraft.item;

import java.util.List;
import java.util.Random;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Rotations;
import net.minecraft.world.World;

public class ItemArmorStand extends Item
{
    public ItemArmorStand()
    {
        this.setCreativeTab(CreativeTabs.tabDecorations);
    }

    @Override
    public boolean onItemUse(
        ItemStack stack,
        EntityPlayer playerIn,
        World worldIn,
        BlockPos pos,
        EnumFacing side,
        float hitX,
        float hitY,
        float hitZ
    )
    {
        if (side == EnumFacing.DOWN)
        {
            return false;
        }

        boolean isReplaceable = worldIn.getBlockState(pos).getBlock().isReplaceable(worldIn, pos);
        BlockPos blockPos = isReplaceable ? pos : pos.offset(side);

        if (!playerIn.canPlayerEdit(blockPos, side, stack))
        {
            return false;
        }

        BlockPos upperPos = blockPos.up();
        boolean isObstructed = !worldIn.isAirBlock(blockPos) && !worldIn.getBlockState(blockPos).getBlock().isReplaceable(worldIn, blockPos);
        isObstructed |= !worldIn.isAirBlock(upperPos) && !worldIn.getBlockState(upperPos).getBlock().isReplaceable(worldIn, upperPos);

        if (isObstructed)
        {
            return false;
        }

        double x = blockPos.getX();
        double y = blockPos.getY();
        double z = blockPos.getZ();
        List<Entity> entities = worldIn.getEntitiesWithinAABBExcludingEntity(null, AxisAlignedBB.fromBounds(x, y, z, x + 1.0, y + 2.0, z + 1.0));

        if (entities.size() > 0)
        {
            return false;
        }

        if (!worldIn.isRemote)
        {
            worldIn.setBlockToAir(blockPos);
            worldIn.setBlockToAir(upperPos);
            EntityArmorStand entityArmorStand = new EntityArmorStand(worldIn, x + 0.5, y, z + 0.5);
            float yaw = MathHelper.floor_float((MathHelper.wrapAngleTo180_float(playerIn.rotationYaw - 180.0F) + 22.5F) / 45.0F) * 45.0F;
            entityArmorStand.setLocationAndAngles(x + 0.5, y, z + 0.5, yaw, 0.0F);
            this.applyRandomRotations(entityArmorStand, worldIn.rand);
            NBTTagCompound tagCompound = stack.getTagCompound();

            if (tagCompound != null && tagCompound.hasKey("EntityTag", 10))
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                entityArmorStand.writeToNBTOptional(nbtTagCompound);
                nbtTagCompound.merge(tagCompound.getCompoundTag("EntityTag"));
                entityArmorStand.readFromNBT(nbtTagCompound);
            }

            worldIn.spawnEntityInWorld(entityArmorStand);
        }

        stack.stackSize--;
        return true;
    }

    private void applyRandomRotations(EntityArmorStand armorStand, Random rand)
    {
        Rotations headRotation = armorStand.getHeadRotation();
        float rotationOffset = rand.nextFloat() * 5.0F;
        float headYawOffset = rand.nextFloat() * 20.0F - 10.0F;
        Rotations newRotation = new Rotations(headRotation.getX() + rotationOffset, headRotation.getY() + headYawOffset, headRotation.getZ());
        armorStand.setHeadRotation(newRotation);
        headRotation = armorStand.getBodyRotation();
        rotationOffset = rand.nextFloat() * 10.0F - 5.0F;
        newRotation = new Rotations(headRotation.getX(), headRotation.getY() + rotationOffset, headRotation.getZ());
        armorStand.setBodyRotation(newRotation);
    }
}
