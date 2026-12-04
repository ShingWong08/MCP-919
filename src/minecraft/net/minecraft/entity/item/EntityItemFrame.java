package net.minecraft.entity.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;

public class EntityItemFrame extends EntityHanging
{
    private float itemDropChance = 1.0F;

    public EntityItemFrame(World worldIn)
    {
        super(worldIn);
    }

    public EntityItemFrame(World worldIn, BlockPos pos, EnumFacing facing)
    {
        super(worldIn, pos);
        this.updateFacingWithBoundingBox(facing);
    }

    @Override
    protected void entityInit()
    {
        this.getDataWatcher().addObjectByDataType(8, 5);
        this.getDataWatcher().addObject(9, (byte)0);
    }

    @Override
    public float getCollisionBorderSize()
    {
        return 0.0F;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount)
    {
        if (this.isEntityInvulnerable(source))
        {
            return false;
        }

        if (!source.isExplosion() && this.getDisplayedItem() != null)
        {
            if (!this.worldObj.isRemote)
            {
                this.dropItemOrSelf(source.getEntity(), false);
                this.setDisplayedItem(null);
            }

            return true;
        }
        else
        {
            return super.attackEntityFrom(source, amount);
        }
    }

    @Override
    public int getWidthPixels()
    {
        return 12;
    }

    @Override
    public int getHeightPixels()
    {
        return 12;
    }

    @Override
    public boolean isInRangeToRenderDist(double distance)
    {
        double maxDistance = 16.0;
        maxDistance *= 64.0 * this.renderDistanceWeight;
        return distance < maxDistance * maxDistance;
    }

    @Override
    public void onBroken(Entity brokenEntity)
    {
        this.dropItemOrSelf(brokenEntity, true);
    }

    public void dropItemOrSelf(Entity entityIn, boolean shouldDropFrame)
    {
        if (this.worldObj.getGameRules().getBoolean("doEntityDrops"))
        {
            ItemStack displayedItem = this.getDisplayedItem();

            if (entityIn instanceof EntityPlayer)
            {
                EntityPlayer entityPlayer = (EntityPlayer)entityIn;

                if (entityPlayer.capabilities.isCreativeMode)
                {
                    this.removeFrameFromMap(displayedItem);
                    return;
                }
            }

            if (shouldDropFrame)
            {
                this.entityDropItem(new ItemStack(Items.item_frame), 0.0F);
            }

            if (displayedItem != null && this.rand.nextFloat() < this.itemDropChance)
            {
                displayedItem = displayedItem.copy();
                this.removeFrameFromMap(displayedItem);
                this.entityDropItem(displayedItem, 0.0F);
            }
        }
    }

    private void removeFrameFromMap(ItemStack stack)
    {
        if (stack != null)
        {
            if (stack.getItem() == Items.filled_map)
            {
                MapData mapData = ((ItemMap)stack.getItem()).getMapData(stack, this.worldObj);
                mapData.mapDecorations.remove("frame-" + this.getEntityId());
            }

            stack.setItemFrame(null);
        }
    }

    public ItemStack getDisplayedItem()
    {
        return this.getDataWatcher().getWatchableObjectItemStack(8);
    }

    public void setDisplayedItem(ItemStack stack)
    {
        this.setDisplayedItemWithUpdate(stack, true);
    }

    private void setDisplayedItemWithUpdate(ItemStack stack, boolean notifyComparators)
    {
        if (stack != null)
        {
            stack = stack.copy();
            stack.stackSize = 1;
            stack.setItemFrame(this);
        }

        this.getDataWatcher().updateObject(8, stack);
        this.getDataWatcher().setObjectWatched(8);

        if (notifyComparators && this.hangingPosition != null)
        {
            this.worldObj.updateComparatorOutputLevel(this.hangingPosition, Blocks.air);
        }
    }

    public int getRotation()
    {
        return this.getDataWatcher().getWatchableObjectByte(9);
    }

    public void setItemRotation(int rotationIn)
    {
        this.setItemRotationWithUpdate(rotationIn, true);
    }

    /**
     * Stores the displayed item's rotation (modulo 8) and optionally notifies nearby comparators of the change.
     */
    private void setItemRotationWithUpdate(int rotationIn, boolean notifyComparators)
    {
        this.getDataWatcher().updateObject(9, (byte)(rotationIn % 8));

        if (notifyComparators && this.hangingPosition != null)
        {
            this.worldObj.updateComparatorOutputLevel(this.hangingPosition, Blocks.air);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tagCompound)
    {
        if (this.getDisplayedItem() != null)
        {
            tagCompound.setTag("Item", this.getDisplayedItem().writeToNBT(new NBTTagCompound()));
            tagCompound.setByte("ItemRotation", (byte)this.getRotation());
            tagCompound.setFloat("ItemDropChance", this.itemDropChance);
        }

        super.writeEntityToNBT(tagCompound);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tagCompund)
    {
        NBTTagCompound compoundTag = tagCompund.getCompoundTag("Item");

        if (compoundTag != null && !compoundTag.hasNoTags())
        {
            this.setDisplayedItemWithUpdate(ItemStack.loadItemStackFromNBT(compoundTag), false);
            this.setItemRotationWithUpdate(tagCompund.getByte("ItemRotation"), false);

            if (tagCompund.hasKey("ItemDropChance", 99))
            {
                this.itemDropChance = tagCompund.getFloat("ItemDropChance");
            }

            if (tagCompund.hasKey("Direction"))
            {
                this.setItemRotationWithUpdate(this.getRotation() * 2, false);
            }
        }

        super.readEntityFromNBT(tagCompund);
    }

    @Override
    public boolean interactFirst(EntityPlayer playerIn)
    {
        if (this.getDisplayedItem() == null)
        {
            ItemStack heldItem = playerIn.getHeldItem();

            if (heldItem != null && !this.worldObj.isRemote)
            {
                this.setDisplayedItem(heldItem);

                if (!playerIn.capabilities.isCreativeMode && --heldItem.stackSize <= 0)
                {
                    playerIn.inventory.setInventorySlotContents(playerIn.inventory.currentItem, null);
                }
            }
        }
        else if (!this.worldObj.isRemote)
        {
            this.setItemRotation(this.getRotation() + 1);
        }

        return true;
    }

    public int getAnalogOutput()
    {
        return this.getDisplayedItem() == null ? 0 : this.getRotation() % 8 + 1;
    }
}
