package net.minecraft.tileentity;

import com.google.common.collect.Lists;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerBeacon;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.stats.AchievementList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ITickable;

public class TileEntityBeacon extends TileEntityLockable implements ITickable, IInventory
{
    public static final Potion[][] effectsList = new Potion[][]
    {
        {Potion.moveSpeed, Potion.digSpeed}, {Potion.resistance, Potion.jump}, {Potion.damageBoost}, {Potion.regeneration}
    };
    private final List<TileEntityBeacon.BeamSegment> beamSegments = Lists.newArrayList();
    private long beamRenderCounter;

    /**
     * The beacon beam's fade-in scale from 0 to 1, rising each render call and dropping when rendering was paused.
     */
    private float beamRenderScale;
    private boolean isComplete;
    private int levels = -1;
    private int primaryEffect;
    private int secondaryEffect;
    private ItemStack payment;
    private String customName;

    @Override
    public void update()
    {
        if (this.worldObj.getTotalWorldTime() % 80L == 0L)
        {
            this.updateBeacon();
        }
    }

    public void updateBeacon()
    {
        this.updateSegmentColors();
        this.addEffectsToPlayers();
    }

    private void addEffectsToPlayers()
    {
        if (this.isComplete && this.levels > 0 && !this.worldObj.isRemote && this.primaryEffect > 0)
        {
            double x = this.levels * 10 + 10;
            int effectAmplifier = 0;

            if (this.levels >= 4 && this.primaryEffect == this.secondaryEffect)
            {
                effectAmplifier = 1;
            }

            int beaconX = this.pos.getX();
            int y = this.pos.getY();
            int z = this.pos.getZ();
            AxisAlignedBB axisAlignedBB = new AxisAlignedBB(beaconX, y, z, beaconX + 1, y + 1, z + 1)
            .expand(x, x, x)
            .addCoord(0.0, this.worldObj.getHeight(), 0.0);
            List<EntityPlayer> entities = this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, axisAlignedBB);

            for (EntityPlayer entityPlayer : entities)
            {
                entityPlayer.addPotionEffect(new PotionEffect(this.primaryEffect, 180, effectAmplifier, true, true));
            }

            if (this.levels >= 4 && this.primaryEffect != this.secondaryEffect && this.secondaryEffect > 0)
            {
                for (EntityPlayer nearbyPlayer : entities)
                {
                    nearbyPlayer.addPotionEffect(new PotionEffect(this.secondaryEffect, 180, 0, true, true));
                }
            }
        }
    }

    private void updateSegmentColors()
    {
        int levels = this.levels;
        int x = this.pos.getX();
        int y = this.pos.getY();
        int z = this.pos.getZ();
        this.levels = 0;
        this.beamSegments.clear();
        this.isComplete = true;
        TileEntityBeacon.BeamSegment tileentitybeacon$beamsegment = new TileEntityBeacon.BeamSegment(EntitySheep.getDyeRgb(EnumDyeColor.WHITE));
        this.beamSegments.add(tileentitybeacon$beamsegment);
        boolean isFirstGlass = true;
        BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

        for (int index = y + 1; index < 256; index++)
        {
            IBlockState blockState = this.worldObj.getBlockState(blockpos$mutableblockpos.set(x, index, z));
            float[] floats;

            if (blockState.getBlock() == Blocks.stained_glass)
            {
                floats = EntitySheep.getDyeRgb(blockState.getValue(BlockStainedGlass.COLOR));
            }
            else
            {
                if (blockState.getBlock() != Blocks.stained_glass_pane)
                {
                    if (blockState.getBlock().getLightOpacity() >= 15 && blockState.getBlock() != Blocks.bedrock)
                    {
                        this.isComplete = false;
                        this.beamSegments.clear();
                        break;
                    }

                    tileentitybeacon$beamsegment.incrementHeight();
                    continue;
                }

                floats = EntitySheep.getDyeRgb(blockState.getValue(BlockStainedGlassPane.COLOR));
            }

            if (!isFirstGlass)
            {
                floats = new float[]
                {
                    (tileentitybeacon$beamsegment.getColors()[0] + floats[0]) / 2.0F,
                    (tileentitybeacon$beamsegment.getColors()[1] + floats[1]) / 2.0F,
                    (tileentitybeacon$beamsegment.getColors()[2] + floats[2]) / 2.0F
                };
            }

            if (Arrays.equals(floats, tileentitybeacon$beamsegment.getColors()))
            {
                tileentitybeacon$beamsegment.incrementHeight();
            }
            else
            {
                tileentitybeacon$beamsegment = new TileEntityBeacon.BeamSegment(floats);
                this.beamSegments.add(tileentitybeacon$beamsegment);
            }

            isFirstGlass = false;
        }

        if (this.isComplete)
        {
            for (int pyramidLayer = 1; pyramidLayer <= 4; this.levels = pyramidLayer++)
            {
                int layerY = y - pyramidLayer;

                if (layerY < 0)
                {
                    break;
                }

                boolean isLayerComplete = true;

                for (int blockX = x - pyramidLayer; blockX <= x + pyramidLayer && isLayerComplete; blockX++)
                {
                    for (int blockZ = z - pyramidLayer; blockZ <= z + pyramidLayer; blockZ++)
                    {
                        Block block = this.worldObj.getBlockState(new BlockPos(blockX, layerY, blockZ)).getBlock();

                        if (block != Blocks.emerald_block && block != Blocks.gold_block && block != Blocks.diamond_block && block != Blocks.iron_block)
                        {
                            isLayerComplete = false;
                            break;
                        }
                    }
                }

                if (!isLayerComplete)
                {
                    break;
                }
            }

            if (this.levels == 0)
            {
                this.isComplete = false;
            }
        }

        if (!this.worldObj.isRemote && this.levels == 4 && levels < this.levels)
        {
            for (EntityPlayer entityPlayer : this.worldObj
                    .getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(x, y, z, x, y - 4, z).expand(10.0, 5.0, 10.0)))
            {
                entityPlayer.triggerAchievement(AchievementList.fullBeacon);
            }
        }
    }

    public List<TileEntityBeacon.BeamSegment> getBeamSegments()
    {
        return this.beamSegments;
    }

    public float shouldBeamRender()
    {
        if (!this.isComplete)
        {
            return 0.0F;
        }

        int elapsedTicks = (int)(this.worldObj.getTotalWorldTime() - this.beamRenderCounter);
        this.beamRenderCounter = this.worldObj.getTotalWorldTime();

        if (elapsedTicks > 1)
        {
            this.beamRenderScale -= elapsedTicks / 40.0F;

            if (this.beamRenderScale < 0.0F)
            {
                this.beamRenderScale = 0.0F;
            }
        }

        this.beamRenderScale += 0.025F;

        if (this.beamRenderScale > 1.0F)
        {
            this.beamRenderScale = 1.0F;
        }

        return this.beamRenderScale;
    }

    @Override
    public Packet getDescriptionPacket()
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        this.writeToNBT(nbtTagCompound);
        return new S35PacketUpdateTileEntity(this.pos, 3, nbtTagCompound);
    }

    @Override
    public double getMaxRenderDistanceSquared()
    {
        return 65536.0;
    }

    /**
     * Returns the given potion id if it is one of the effects a beacon can give, otherwise 0.
     */
    private int getValidEffectId(int effectId)
    {
        if (effectId >= 0 && effectId < Potion.potionTypes.length && Potion.potionTypes[effectId] != null)
        {
            Potion potion = Potion.potionTypes[effectId];
            return potion != Potion.moveSpeed
                   && potion != Potion.digSpeed
                   && potion != Potion.resistance
                   && potion != Potion.jump
                   && potion != Potion.damageBoost
                   && potion != Potion.regeneration
                   ? 0
                   : effectId;
        }
        else
        {
            return 0;
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound)
    {
        super.readFromNBT(compound);
        this.primaryEffect = this.getValidEffectId(compound.getInteger("Primary"));
        this.secondaryEffect = this.getValidEffectId(compound.getInteger("Secondary"));
        this.levels = compound.getInteger("Levels");
    }

    @Override
    public void writeToNBT(NBTTagCompound compound)
    {
        super.writeToNBT(compound);
        compound.setInteger("Primary", this.primaryEffect);
        compound.setInteger("Secondary", this.secondaryEffect);
        compound.setInteger("Levels", this.levels);
    }

    @Override
    public int getSizeInventory()
    {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int index)
    {
        return index == 0 ? this.payment : null;
    }

    @Override
    public ItemStack decrStackSize(int index, int count)
    {
        if (index != 0 || this.payment == null)
        {
            return null;
        }
        else if (count >= this.payment.stackSize)
        {
            ItemStack payment = this.payment;
            this.payment = null;
            return payment;
        }
        else
        {
            this.payment.stackSize -= count;
            return new ItemStack(this.payment.getItem(), count, this.payment.getMetadata());
        }
    }

    @Override
    public ItemStack removeStackFromSlot(int index)
    {
        if (index == 0 && this.payment != null)
        {
            ItemStack payment = this.payment;
            this.payment = null;
            return payment;
        }
        else
        {
            return null;
        }
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack)
    {
        if (index == 0)
        {
            this.payment = stack;
        }
    }

    @Override
    public String getName()
    {
        return this.hasCustomName() ? this.customName : "container.beacon";
    }

    @Override
    public boolean hasCustomName()
    {
        return this.customName != null && this.customName.length() > 0;
    }

    public void setName(String name)
    {
        this.customName = name;
    }

    @Override
    public int getInventoryStackLimit()
    {
        return 1;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player)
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

    @Override
    public void openInventory(EntityPlayer player)
    {
    }

    @Override
    public void closeInventory(EntityPlayer player)
    {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack)
    {
        return stack.getItem() == Items.emerald
               || stack.getItem() == Items.diamond
               || stack.getItem() == Items.gold_ingot
               || stack.getItem() == Items.iron_ingot;
    }

    @Override
    public String getGuiID()
    {
        return "minecraft:beacon";
    }

    @Override
    public Container createContainer(InventoryPlayer playerInventory, EntityPlayer playerIn)
    {
        return new ContainerBeacon(playerInventory, this);
    }

    @Override
    public int getField(int id)
    {
        switch (id)
        {
            case 0:
                return this.levels;

            case 1:
                return this.primaryEffect;

            case 2:
                return this.secondaryEffect;

            default:
                return 0;
        }
    }

    @Override
    public void setField(int id, int value)
    {
        switch (id)
        {
            case 0:
                this.levels = value;
                break;

            case 1:
                this.primaryEffect = this.getValidEffectId(value);
                break;

            case 2:
                this.secondaryEffect = this.getValidEffectId(value);
        }
    }

    @Override
    public int getFieldCount()
    {
        return 3;
    }

    @Override
    public void clear()
    {
        this.payment = null;
    }

    @Override
    public boolean receiveClientEvent(int id, int type)
    {
        if (id == 1)
        {
            this.updateBeacon();
            return true;
        }
        else
        {
            return super.receiveClientEvent(id, type);
        }
    }

    public static class BeamSegment
    {
        private final float[] colors;
        private int height;

        public BeamSegment(float[] colorsIn)
        {
            this.colors = colorsIn;
            this.height = 1;
        }

        protected void incrementHeight()
        {
            this.height++;
        }

        public float[] getColors()
        {
            return this.colors;
        }

        public int getHeight()
        {
            return this.height;
        }
    }
}
