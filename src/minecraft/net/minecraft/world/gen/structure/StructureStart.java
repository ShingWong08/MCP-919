package net.minecraft.world.gen.structure;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.Random;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;

public abstract class StructureStart
{
    protected LinkedList<StructureComponent> components = new LinkedList<>();
    protected StructureBoundingBox boundingBox;
    private int chunkPosX;
    private int chunkPosZ;

    public StructureStart()
    {
    }

    public StructureStart(int chunkX, int chunkZ)
    {
        this.chunkPosX = chunkX;
        this.chunkPosZ = chunkZ;
    }

    public StructureBoundingBox getBoundingBox()
    {
        return this.boundingBox;
    }

    public LinkedList<StructureComponent> getComponents()
    {
        return this.components;
    }

    public void generateStructure(World worldIn, Random rand, StructureBoundingBox structurebb)
    {
        Iterator<StructureComponent> iterator = this.components.iterator();

        while (iterator.hasNext())
        {
            StructureComponent structureComponent = iterator.next();

            if (structureComponent.getBoundingBox().intersectsWith(structurebb) && !structureComponent.addComponentParts(worldIn, rand, structurebb))
            {
                iterator.remove();
            }
        }
    }

    protected void updateBoundingBox()
    {
        this.boundingBox = StructureBoundingBox.getNewBoundingBox();

        for (StructureComponent structureComponent : this.components)
        {
            this.boundingBox.expandTo(structureComponent.getBoundingBox());
        }
    }

    public NBTTagCompound writeStructureComponentsToNBT(int chunkX, int chunkZ)
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        nbtTagCompound.setString("id", MapGenStructureIO.getStructureStartName(this));
        nbtTagCompound.setInteger("ChunkX", chunkX);
        nbtTagCompound.setInteger("ChunkZ", chunkZ);
        nbtTagCompound.setTag("BB", this.boundingBox.toNBTTagIntArray());
        NBTTagList nbtTagList = new NBTTagList();

        for (StructureComponent structureComponent : this.components)
        {
            nbtTagList.appendTag(structureComponent.createStructureBaseNBT());
        }

        nbtTagCompound.setTag("Children", nbtTagList);
        this.writeToNBT(nbtTagCompound);
        return nbtTagCompound;
    }

    public void writeToNBT(NBTTagCompound tagCompound)
    {
    }

    public void readStructureComponentsFromNBT(World worldIn, NBTTagCompound tagCompound)
    {
        this.chunkPosX = tagCompound.getInteger("ChunkX");
        this.chunkPosZ = tagCompound.getInteger("ChunkZ");

        if (tagCompound.hasKey("BB"))
        {
            this.boundingBox = new StructureBoundingBox(tagCompound.getIntArray("BB"));
        }

        NBTTagList tagList = tagCompound.getTagList("Children", 10);

        for (int index = 0; index < tagList.tagCount(); index++)
        {
            this.components.add(MapGenStructureIO.getStructureComponent(tagList.getCompoundTagAt(index), worldIn));
        }

        this.readFromNBT(tagCompound);
    }

    public void readFromNBT(NBTTagCompound tagCompound)
    {
    }

    protected void markAvailableHeight(World worldIn, Random rand, int depthBelowSeaLevel)
    {
        int maxTopY = worldIn.getSeaLevel() - depthBelowSeaLevel;
        int topY = this.boundingBox.getYSize() + 1;

        if (topY < maxTopY)
        {
            topY += rand.nextInt(maxTopY - topY);
        }

        int y = topY - this.boundingBox.maxY;
        this.boundingBox.offset(0, y, 0);

        for (StructureComponent structureComponent : this.components)
        {
            structureComponent.offset(0, y, 0);
        }
    }

    protected void setRandomHeight(World worldIn, Random rand, int minHeight, int maxHeight)
    {
        int heightRange = maxHeight - minHeight + 1 - this.boundingBox.getYSize();
        int bottomY = 1;

        if (heightRange > 1)
        {
            bottomY = minHeight + rand.nextInt(heightRange);
        }
        else
        {
            bottomY = minHeight;
        }

        int y = bottomY - this.boundingBox.minY;
        this.boundingBox.offset(0, y, 0);

        for (StructureComponent structureComponent : this.components)
        {
            structureComponent.offset(0, y, 0);
        }
    }

    public boolean isSizeableStructure()
    {
        return true;
    }

    public boolean isValidForPostProcess(ChunkCoordIntPair pair)
    {
        return true;
    }

    public void notifyPostProcessAt(ChunkCoordIntPair pair)
    {
    }

    public int getChunkPosX()
    {
        return this.chunkPosX;
    }

    public int getChunkPosZ()
    {
        return this.chunkPosZ;
    }
}
