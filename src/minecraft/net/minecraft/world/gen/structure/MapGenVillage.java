package net.minecraft.world.gen.structure;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

public class MapGenVillage extends MapGenStructure
{
    public static final List<BiomeGenBase> villageSpawnBiomes = Arrays.asList(BiomeGenBase.plains, BiomeGenBase.desert, BiomeGenBase.savanna);
    private int terrainType;
    private int distance = 32;
    private int minTownSeparation = 8;

    public MapGenVillage()
    {
    }

    public MapGenVillage(Map<String, String> map)
    {
        this();

        for (Entry<String, String> entry : map.entrySet())
        {
            if (entry.getKey().equals("size"))
            {
                this.terrainType = MathHelper.parseIntWithDefaultAndMax(entry.getValue(), this.terrainType, 0);
            }
            else if (entry.getKey().equals("distance"))
            {
                this.distance = MathHelper.parseIntWithDefaultAndMax(entry.getValue(), this.distance, this.minTownSeparation + 1);
            }
        }
    }

    @Override
    public String getStructureName()
    {
        return "Village";
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ)
    {
        int originalChunkX = chunkX;
        int originalChunkZ = chunkZ;

        if (chunkX < 0)
        {
            chunkX -= this.distance - 1;
        }

        if (chunkZ < 0)
        {
            chunkZ -= this.distance - 1;
        }

        int seedX = chunkX / this.distance;
        int seedY = chunkZ / this.distance;
        Random random = this.worldObj.setRandomSeed(seedX, seedY, 10387312);
        seedX *= this.distance;
        seedY *= this.distance;
        seedX += random.nextInt(this.distance - this.minTownSeparation);
        seedY += random.nextInt(this.distance - this.minTownSeparation);
        chunkX = originalChunkX;
        chunkZ = originalChunkZ;

        if (chunkX == seedX && chunkZ == seedY)
        {
            boolean isBiomeViable = this.worldObj.getWorldChunkManager().areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 0, villageSpawnBiomes);

            if (isBiomeViable)
            {
                return true;
            }
        }

        return false;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ)
    {
        return new MapGenVillage.Start(this.worldObj, this.rand, chunkX, chunkZ, this.terrainType);
    }

    public static class Start extends StructureStart
    {
        private boolean hasMoreThanTwoComponents;

        public Start()
        {
        }

        public Start(World worldIn, Random rand, int x, int z, int size)
        {
            super(x, z);
            List<StructureVillagePieces.PieceWeight> structureVillageWeightedPieceList = StructureVillagePieces.getStructureVillageWeightedPieceList(rand, size);
            StructureVillagePieces.Start structurevillagepieces$start = new StructureVillagePieces.Start(
                worldIn.getWorldChunkManager(), 0, rand, (x << 4) + 2, (z << 4) + 2, structureVillageWeightedPieceList, size
            );
            this.components.add(structurevillagepieces$start);
            structurevillagepieces$start.buildComponent(structurevillagepieces$start, this.components, rand);
            List<StructureComponent> pendingRoads = structurevillagepieces$start.pendingRoads;
            List<StructureComponent> pendingHouses = structurevillagepieces$start.pendingHouses;

            while (!pendingRoads.isEmpty() || !pendingHouses.isEmpty())
            {
                if (pendingRoads.isEmpty())
                {
                    int houseIndex = rand.nextInt(pendingHouses.size());
                    StructureComponent structureComponent = pendingHouses.remove(houseIndex);
                    structureComponent.buildComponent(structurevillagepieces$start, this.components, rand);
                }
                else
                {
                    int roadIndex = rand.nextInt(pendingRoads.size());
                    StructureComponent roadComponent = pendingRoads.remove(roadIndex);
                    roadComponent.buildComponent(structurevillagepieces$start, this.components, rand);
                }
            }

            this.updateBoundingBox();
            int nonRoadCount = 0;

            for (StructureComponent component : this.components)
            {
                if (!(component instanceof StructureVillagePieces.Road))
                {
                    nonRoadCount++;
                }
            }

            this.hasMoreThanTwoComponents = nonRoadCount > 2;
        }

        @Override
        public boolean isSizeableStructure()
        {
            return this.hasMoreThanTwoComponents;
        }

        @Override
        public void writeToNBT(NBTTagCompound tagCompound)
        {
            super.writeToNBT(tagCompound);
            tagCompound.setBoolean("Valid", this.hasMoreThanTwoComponents);
        }

        @Override
        public void readFromNBT(NBTTagCompound tagCompound)
        {
            super.readFromNBT(tagCompound);
            this.hasMoreThanTwoComponents = tagCompound.getBoolean("Valid");
        }
    }
}
