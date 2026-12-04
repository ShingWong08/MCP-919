package net.minecraft.village;

import com.google.common.collect.Lists;
import java.util.Iterator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSavedData;

public class VillageCollection extends WorldSavedData
{
    private World worldObj;
    private final List<BlockPos> villagerPositionsList = Lists.newArrayList();
    private final List<VillageDoorInfo> newDoors = Lists.newArrayList();
    private final List<Village> villageList = Lists.newArrayList();
    private int tickCounter;

    public VillageCollection(String name)
    {
        super(name);
    }

    public VillageCollection(World worldIn)
    {
        super(fileNameForProvider(worldIn.provider));
        this.worldObj = worldIn;
        this.markDirty();
    }

    public void setWorldsForAll(World worldIn)
    {
        this.worldObj = worldIn;

        for (Village village : this.villageList)
        {
            village.setWorld(worldIn);
        }
    }

    public void addToVillagerPositionList(BlockPos pos)
    {
        if (this.villagerPositionsList.size() <= 64)
        {
            if (!this.positionInList(pos))
            {
                this.villagerPositionsList.add(pos);
            }
        }
    }

    public void tick()
    {
        this.tickCounter++;

        for (Village village : this.villageList)
        {
            village.tick(this.tickCounter);
        }

        this.removeAnnihilatedVillages();
        this.dropOldestVillagerPosition();
        this.addNewDoorsToVillageOrCreateVillage();

        if (this.tickCounter % 400 == 0)
        {
            this.markDirty();
        }
    }

    private void removeAnnihilatedVillages()
    {
        Iterator<Village> iterator = this.villageList.iterator();

        while (iterator.hasNext())
        {
            Village village = iterator.next();

            if (village.isAnnihilated())
            {
                iterator.remove();
                this.markDirty();
            }
        }
    }

    public List<Village> getVillageList()
    {
        return this.villageList;
    }

    public Village getNearestVillage(BlockPos doorBlock, int radius)
    {
        Village village = null;
        double nearestDistanceSq = Float.MAX_VALUE;

        for (Village candidateVillage : this.villageList)
        {
            double distanceSq = candidateVillage.getCenter().distanceSq(doorBlock);

            if (!(distanceSq >= nearestDistanceSq))
            {
                float maxDistance = radius + candidateVillage.getVillageRadius();

                if (!(distanceSq > maxDistance * maxDistance))
                {
                    village = candidateVillage;
                    nearestDistanceSq = distanceSq;
                }
            }
        }

        return village;
    }

    private void dropOldestVillagerPosition()
    {
        if (!this.villagerPositionsList.isEmpty())
        {
            this.addDoorsAround(this.villagerPositionsList.remove(0));
        }
    }

    private void addNewDoorsToVillageOrCreateVillage()
    {
        for (int index = 0; index < this.newDoors.size(); index++)
        {
            VillageDoorInfo villageDoorInfo = this.newDoors.get(index);
            Village nearestVillage = this.getNearestVillage(villageDoorInfo.getDoorBlockPos(), 32);

            if (nearestVillage == null)
            {
                nearestVillage = new Village(this.worldObj);
                this.villageList.add(nearestVillage);
                this.markDirty();
            }

            nearestVillage.addVillageDoorInfo(villageDoorInfo);
        }

        this.newDoors.clear();
    }

    private void addDoorsAround(BlockPos central)
    {
        int rangeX = 16;
        int rangeY = 4;
        int rangeZ = 16;

        for (int index = -rangeX; index < rangeX; index++)
        {
            for (int offsetY = -rangeY; offsetY < rangeY; offsetY++)
            {
                for (int offsetZ = -rangeZ; offsetZ < rangeZ; offsetZ++)
                {
                    BlockPos blockPos = central.add(index, offsetY, offsetZ);

                    if (this.isWoodDoor(blockPos))
                    {
                        VillageDoorInfo villageDoorInfo = this.checkDoorExistence(blockPos);

                        if (villageDoorInfo == null)
                        {
                            this.addToNewDoorsList(blockPos);
                        }
                        else
                        {
                            villageDoorInfo.setLastActivityTimestamp(this.tickCounter);
                        }
                    }
                }
            }
        }
    }

    private VillageDoorInfo checkDoorExistence(BlockPos doorBlock)
    {
        for (VillageDoorInfo villageDoorInfo : this.newDoors)
        {
            if (villageDoorInfo.getDoorBlockPos().getX() == doorBlock.getX()
                    && villageDoorInfo.getDoorBlockPos().getZ() == doorBlock.getZ()
                    && Math.abs(villageDoorInfo.getDoorBlockPos().getY() - doorBlock.getY()) <= 1)
            {
                return villageDoorInfo;
            }
        }

        for (Village village : this.villageList)
        {
            VillageDoorInfo existedDoor = village.getExistedDoor(doorBlock);

            if (existedDoor != null)
            {
                return existedDoor;
            }
        }

        return null;
    }

    private void addToNewDoorsList(BlockPos doorBlock)
    {
        EnumFacing facing = BlockDoor.getFacing(this.worldObj, doorBlock);
        EnumFacing opposite = facing.getOpposite();
        int facingSkyCount = this.countBlocksCanSeeSky(doorBlock, facing, 5);
        int oppositeSkyCount = this.countBlocksCanSeeSky(doorBlock, opposite, facingSkyCount + 1);

        if (facingSkyCount != oppositeSkyCount)
        {
            this.newDoors.add(new VillageDoorInfo(doorBlock, facingSkyCount < oppositeSkyCount ? facing : opposite, this.tickCounter));
        }
    }

    private int countBlocksCanSeeSky(BlockPos centerPos, EnumFacing direction, int limitation)
    {
        int skyBlockCount = 0;

        for (int index = 1; index <= 5; index++)
        {
            if (this.worldObj.canSeeSky(centerPos.offset(direction, index)))
            {
                if (++skyBlockCount >= limitation)
                {
                    return skyBlockCount;
                }
            }
        }

        return skyBlockCount;
    }

    private boolean positionInList(BlockPos pos)
    {
        for (BlockPos blockPos : this.villagerPositionsList)
        {
            if (blockPos.equals(pos))
            {
                return true;
            }
        }

        return false;
    }

    private boolean isWoodDoor(BlockPos doorPos)
    {
        Block block = this.worldObj.getBlockState(doorPos).getBlock();
        return block instanceof BlockDoor ? block.getMaterial() == Material.wood : false;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        this.tickCounter = nbt.getInteger("Tick");
        NBTTagList tagList = nbt.getTagList("Villages", 10);

        for (int index = 0; index < tagList.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
            Village village = new Village();
            village.readVillageDataFromNBT(compoundTagAt);
            this.villageList.add(village);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt)
    {
        nbt.setInteger("Tick", this.tickCounter);
        NBTTagList nbtTagList = new NBTTagList();

        for (Village village : this.villageList)
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            village.writeVillageDataToNBT(nbtTagCompound);
            nbtTagList.appendTag(nbtTagCompound);
        }

        nbt.setTag("Villages", nbtTagList);
    }

    public static String fileNameForProvider(WorldProvider provider)
    {
        return "villages" + provider.getInternalNameSuffix();
    }
}
