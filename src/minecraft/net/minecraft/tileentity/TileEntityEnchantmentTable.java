package net.minecraft.tileentity;

import java.util.Random;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ITickable;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IInteractionObject;

public class TileEntityEnchantmentTable extends TileEntity implements ITickable, IInteractionObject
{
    public int tickCount;
    public float pageFlip;
    public float pageFlipPrev;
    public float flipT;
    public float flipA;
    public float bookSpread;
    public float bookSpreadPrev;
    public float bookRotation;
    public float bookRotationPrev;
    public float tRot;
    private static Random rand = new Random();
    private String customName;

    @Override
    public void writeToNBT(NBTTagCompound compound)
    {
        super.writeToNBT(compound);

        if (this.hasCustomName())
        {
            compound.setString("CustomName", this.customName);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound)
    {
        super.readFromNBT(compound);

        if (compound.hasKey("CustomName", 8))
        {
            this.customName = compound.getString("CustomName");
        }
    }

    @Override
    public void update()
    {
        this.bookSpreadPrev = this.bookSpread;
        this.bookRotationPrev = this.bookRotation;
        EntityPlayer closestPlayer = this.worldObj
                                    .getClosestPlayer(this.pos.getX() + 0.5F, this.pos.getY() + 0.5F, this.pos.getZ() + 0.5F, 3.0);

        if (closestPlayer != null)
        {
            double deltaX = closestPlayer.posX - (this.pos.getX() + 0.5F);
            double deltaZ = closestPlayer.posZ - (this.pos.getZ() + 0.5F);
            this.tRot = (float)MathHelper.atan2(deltaZ, deltaX);
            this.bookSpread += 0.1F;

            if (this.bookSpread < 0.5F || rand.nextInt(40) == 0)
            {
                float flipT = this.flipT;

                do
                {
                    this.flipT = this.flipT + (rand.nextInt(4) - rand.nextInt(4));
                }
                while (flipT == this.flipT);
            }
        }
        else
        {
            this.tRot += 0.02F;
            this.bookSpread -= 0.1F;
        }

        while (this.bookRotation >= (float) Math.PI)
        {
            this.bookRotation -= (float)(Math.PI * 2);
        }

        while (this.bookRotation < (float) - Math.PI)
        {
            this.bookRotation += (float)(Math.PI * 2);
        }

        while (this.tRot >= (float) Math.PI)
        {
            this.tRot -= (float)(Math.PI * 2);
        }

        while (this.tRot < (float) - Math.PI)
        {
            this.tRot += (float)(Math.PI * 2);
        }

        float rotationDifference = this.tRot - this.bookRotation;

        while (rotationDifference >= (float) Math.PI)
        {
            rotationDifference -= (float)(Math.PI * 2);
        }

        while (rotationDifference < (float) - Math.PI)
        {
            rotationDifference += (float)(Math.PI * 2);
        }

        this.bookRotation += rotationDifference * 0.4F;
        this.bookSpread = MathHelper.clamp_float(this.bookSpread, 0.0F, 1.0F);
        this.tickCount++;
        this.pageFlipPrev = this.pageFlip;
        float flipDelta = (this.flipT - this.pageFlip) * 0.4F;
        float maxFlipDelta = 0.2F;
        flipDelta = MathHelper.clamp_float(flipDelta, -maxFlipDelta, maxFlipDelta);
        this.flipA = this.flipA + (flipDelta - this.flipA) * 0.9F;
        this.pageFlip = this.pageFlip + this.flipA;
    }

    @Override
    public String getName()
    {
        return this.hasCustomName() ? this.customName : "container.enchant";
    }

    @Override
    public boolean hasCustomName()
    {
        return this.customName != null && this.customName.length() > 0;
    }

    public void setCustomName(String customNameIn)
    {
        this.customName = customNameIn;
    }

    @Override
    public IChatComponent getDisplayName()
    {
        return this.hasCustomName() ? new ChatComponentText(this.getName()) : new ChatComponentTranslation(this.getName());
    }

    @Override
    public Container createContainer(InventoryPlayer playerInventory, EntityPlayer playerIn)
    {
        return new ContainerEnchantment(playerInventory, this.worldObj, this.pos);
    }

    @Override
    public String getGuiID()
    {
        return "minecraft:enchanting_table";
    }
}
