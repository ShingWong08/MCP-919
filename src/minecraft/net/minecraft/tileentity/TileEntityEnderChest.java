package net.minecraft.tileentity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.ITickable;

public class TileEntityEnderChest extends TileEntity implements ITickable
{
    public float lidAngle;
    public float prevLidAngle;
    public int numPlayersUsing;
    private int ticksSinceSync;

    @Override
    public void update()
    {
        if (++this.ticksSinceSync % 20 * 4 == 0)
        {
            this.worldObj.addBlockEvent(this.pos, Blocks.ender_chest, 1, this.numPlayersUsing);
        }

        this.prevLidAngle = this.lidAngle;
        int x = this.pos.getX();
        int y = this.pos.getY();
        int z = this.pos.getZ();
        float lidSpeed = 0.1F;

        if (this.numPlayersUsing > 0 && this.lidAngle == 0.0F)
        {
            double openSoundX = x + 0.5;
            double openSoundZ = z + 0.5;
            this.worldObj.playSoundEffect(openSoundX, y + 0.5, openSoundZ, "random.chestopen", 0.5F, this.worldObj.rand.nextFloat() * 0.1F + 0.9F);
        }

        if (this.numPlayersUsing == 0 && this.lidAngle > 0.0F || this.numPlayersUsing > 0 && this.lidAngle < 1.0F)
        {
            float lidAngle = this.lidAngle;

            if (this.numPlayersUsing > 0)
            {
                this.lidAngle += lidSpeed;
            }
            else
            {
                this.lidAngle -= lidSpeed;
            }

            if (this.lidAngle > 1.0F)
            {
                this.lidAngle = 1.0F;
            }

            float closeSoundThreshold = 0.5F;

            if (this.lidAngle < closeSoundThreshold && lidAngle >= closeSoundThreshold)
            {
                double closeSoundX = x + 0.5;
                double closeSoundZ = z + 0.5;
                this.worldObj.playSoundEffect(closeSoundX, y + 0.5, closeSoundZ, "random.chestclosed", 0.5F, this.worldObj.rand.nextFloat() * 0.1F + 0.9F);
            }

            if (this.lidAngle < 0.0F)
            {
                this.lidAngle = 0.0F;
            }
        }
    }

    @Override
    public boolean receiveClientEvent(int id, int type)
    {
        if (id == 1)
        {
            this.numPlayersUsing = type;
            return true;
        }
        else
        {
            return super.receiveClientEvent(id, type);
        }
    }

    @Override
    public void invalidate()
    {
        this.updateContainingBlockInfo();
        super.invalidate();
    }

    public void openChest()
    {
        this.numPlayersUsing++;
        this.worldObj.addBlockEvent(this.pos, Blocks.ender_chest, 1, this.numPlayersUsing);
    }

    public void closeChest()
    {
        this.numPlayersUsing--;
        this.worldObj.addBlockEvent(this.pos, Blocks.ender_chest, 1, this.numPlayersUsing);
    }

    public boolean canBeUsed(EntityPlayer player)
    {
        return this.worldObj.getTileEntity(this.pos) != this
               ? false
               : !(
                   player.getDistanceSq(
                       this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5
                   )
                   > 64.0
               );
    }
}
