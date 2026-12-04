package net.minecraft.entity.ai;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

public class EntityAIVillagerInteract extends EntityAIWatchClosest2
{
    private int interactionDelay;
    private EntityVillager villager;

    public EntityAIVillagerInteract(EntityVillager villagerIn)
    {
        super(villagerIn, EntityVillager.class, 3.0F, 0.02F);
        this.villager = villagerIn;
    }

    @Override
    public void startExecuting()
    {
        super.startExecuting();

        if (this.villager.canAbondonItems() && this.closestEntity instanceof EntityVillager && ((EntityVillager)this.closestEntity).wantsMoreFood())
        {
            this.interactionDelay = 10;
        }
        else
        {
            this.interactionDelay = 0;
        }
    }

    @Override
    public void updateTask()
    {
        super.updateTask();

        if (this.interactionDelay > 0)
        {
            this.interactionDelay--;

            if (this.interactionDelay == 0)
            {
                InventoryBasic villagerInventory = this.villager.getVillagerInventory();

                for (int index = 0; index < villagerInventory.getSizeInventory(); index++)
                {
                    ItemStack stackInSlot = villagerInventory.getStackInSlot(index);
                    ItemStack itemStack = null;

                    if (stackInSlot != null)
                    {
                        Item item = stackInSlot.getItem();

                        if ((item == Items.bread || item == Items.potato || item == Items.carrot) && stackInSlot.stackSize > 3)
                        {
                            int amount = stackInSlot.stackSize / 2;
                            stackInSlot.stackSize -= amount;
                            itemStack = new ItemStack(item, amount, stackInSlot.getMetadata());
                        }
                        else if (item == Items.wheat && stackInSlot.stackSize > 5)
                        {
                            int wheatUsed = stackInSlot.stackSize / 2 / 3 * 3;
                            int breadCount = wheatUsed / 3;
                            stackInSlot.stackSize -= wheatUsed;
                            itemStack = new ItemStack(Items.bread, breadCount, 0);
                        }

                        if (stackInSlot.stackSize <= 0)
                        {
                            villagerInventory.setInventorySlotContents(index, null);
                        }
                    }

                    if (itemStack != null)
                    {
                        double y = this.villager.posY - 0.3F + this.villager.getEyeHeight();
                        EntityItem entityItem = new EntityItem(
                            this.villager.worldObj, this.villager.posX, y, this.villager.posZ, itemStack
                        );
                        float throwSpeed = 0.3F;
                        float rotationYawHead = this.villager.rotationYawHead;
                        float rotationPitch = this.villager.rotationPitch;
                        entityItem.motionX = -MathHelper.sin(rotationYawHead / 180.0F * (float) Math.PI)
                                                   * MathHelper.cos(rotationPitch / 180.0F * (float) Math.PI)
                                                   * throwSpeed;
                        entityItem.motionZ = MathHelper.cos(rotationYawHead / 180.0F * (float) Math.PI)
                                                   * MathHelper.cos(rotationPitch / 180.0F * (float) Math.PI)
                                                   * throwSpeed;
                        entityItem.motionY = -MathHelper.sin(rotationPitch / 180.0F * (float) Math.PI) * throwSpeed + 0.1F;
                        entityItem.setDefaultPickupDelay();
                        this.villager.worldObj.spawnEntityInWorld(entityItem);
                        break;
                    }
                }
            }
        }
    }
}
