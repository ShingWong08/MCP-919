package net.minecraft.world.gen.structure;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;

public class StructureMineshaftPieces
{
    private static final List<WeightedRandomChestContent> CHEST_CONTENT_WEIGHT_LIST = Lists.newArrayList(
            new WeightedRandomChestContent(Items.iron_ingot, 0, 1, 5, 10),
            new WeightedRandomChestContent(Items.gold_ingot, 0, 1, 3, 5),
            new WeightedRandomChestContent(Items.redstone, 0, 4, 9, 5),
            new WeightedRandomChestContent(Items.dye, EnumDyeColor.BLUE.getDyeDamage(), 4, 9, 5),
            new WeightedRandomChestContent(Items.diamond, 0, 1, 2, 3),
            new WeightedRandomChestContent(Items.coal, 0, 3, 8, 10),
            new WeightedRandomChestContent(Items.bread, 0, 1, 3, 15),
            new WeightedRandomChestContent(Items.iron_pickaxe, 0, 1, 1, 1),
            new WeightedRandomChestContent(Item.getItemFromBlock(Blocks.rail), 0, 4, 8, 1),
            new WeightedRandomChestContent(Items.melon_seeds, 0, 2, 4, 10),
            new WeightedRandomChestContent(Items.pumpkin_seeds, 0, 2, 4, 10),
            new WeightedRandomChestContent(Items.saddle, 0, 1, 1, 3),
            new WeightedRandomChestContent(Items.iron_horse_armor, 0, 1, 1, 1)
        );

    public static void registerStructurePieces()
    {
        MapGenStructureIO.registerStructureComponent(StructureMineshaftPieces.Corridor.class, "MSCorridor");
        MapGenStructureIO.registerStructureComponent(StructureMineshaftPieces.Cross.class, "MSCrossing");
        MapGenStructureIO.registerStructureComponent(StructureMineshaftPieces.Room.class, "MSRoom");
        MapGenStructureIO.registerStructureComponent(StructureMineshaftPieces.Stairs.class, "MSStairs");
    }

    /**
     * Picks a crossing, stairs or corridor piece at random (20, 10 and 70 percent) and returns it if it fits without
     * overlapping existing pieces, otherwise null.
     */
    private static StructureComponent createRandomShaftPiece(
        List<StructureComponent> listIn, Random rand, int x, int y, int z, EnumFacing facing, int type
    )
    {
        int pieceRoll = rand.nextInt(100);

        if (pieceRoll >= 80)
        {
            StructureBoundingBox structureBoundingBox = StructureMineshaftPieces.Cross.findCrossing(
                    listIn, rand, x, y, z, facing
                );

            if (structureBoundingBox != null)
            {
                return new StructureMineshaftPieces.Cross(type, rand, structureBoundingBox, facing);
            }
        }
        else if (pieceRoll >= 70)
        {
            StructureBoundingBox stairsBox = StructureMineshaftPieces.Stairs.findStairs(
                    listIn, rand, x, y, z, facing
                );

            if (stairsBox != null)
            {
                return new StructureMineshaftPieces.Stairs(type, rand, stairsBox, facing);
            }
        }
        else
        {
            StructureBoundingBox corridorBox = StructureMineshaftPieces.Corridor.findCorridorSize(
                    listIn, rand, x, y, z, facing
                );

            if (corridorBox != null)
            {
                return new StructureMineshaftPieces.Corridor(type, rand, corridorBox, facing);
            }
        }

        return null;
    }

    /**
     * Creates a random mineshaft piece at the given position when it is within 80 blocks of the starting piece and the
     * depth is at most 8, adds it to the piece list and builds its children.
     */
    private static StructureComponent generateAndAddPiece(
        StructureComponent componentIn,
        List<StructureComponent> listIn,
        Random rand,
        int x,
        int y,
        int z,
        EnumFacing facing,
        int type
    )
    {
        if (type > 8)
        {
            return null;
        }

        if (Math.abs(x - componentIn.getBoundingBox().minX) <= 80 && Math.abs(z - componentIn.getBoundingBox().minZ) <= 80)
        {
            StructureComponent structureComponent = createRandomShaftPiece(listIn, rand, x, y, z, facing, type + 1);

            if (structureComponent != null)
            {
                listIn.add(structureComponent);
                structureComponent.buildComponent(componentIn, listIn, rand);
            }

            return structureComponent;
        }
        else
        {
            return null;
        }
    }

    public static class Corridor extends StructureComponent
    {
        private boolean hasRails;
        private boolean hasSpiders;
        private boolean spawnerPlaced;
        private int sectionCount;

        public Corridor()
        {
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            tagCompound.setBoolean("hr", this.hasRails);
            tagCompound.setBoolean("sc", this.hasSpiders);
            tagCompound.setBoolean("hps", this.spawnerPlaced);
            tagCompound.setInteger("Num", this.sectionCount);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            this.hasRails = tagCompound.getBoolean("hr");
            this.hasSpiders = tagCompound.getBoolean("sc");
            this.spawnerPlaced = tagCompound.getBoolean("hps");
            this.sectionCount = tagCompound.getInteger("Num");
        }

        public Corridor(int type, Random rand, StructureBoundingBox structurebb, EnumFacing facing)
        {
            super(type);
            this.coordBaseMode = facing;
            this.boundingBox = structurebb;
            this.hasRails = rand.nextInt(3) == 0;
            this.hasSpiders = !this.hasRails && rand.nextInt(23) == 0;

            if (this.coordBaseMode != EnumFacing.NORTH && this.coordBaseMode != EnumFacing.SOUTH)
            {
                this.sectionCount = structurebb.getXSize() / 5;
            }
            else
            {
                this.sectionCount = structurebb.getZSize() / 5;
            }
        }

        public static StructureBoundingBox findCorridorSize(
            List<StructureComponent> list, Random rand, int x, int y, int z, EnumFacing facing
        )
        {
            StructureBoundingBox structureBoundingBox = new StructureBoundingBox(x, y, z, x, y + 2, z);
            int sections;

            for (sections = rand.nextInt(3) + 2; sections > 0; sections--)
            {
                int corridorLength = sections * 5;

                switch (facing)
                {
                    case NORTH:
                        structureBoundingBox.maxX = x + 2;
                        structureBoundingBox.minZ = z - (corridorLength - 1);
                        break;

                    case SOUTH:
                        structureBoundingBox.maxX = x + 2;
                        structureBoundingBox.maxZ = z + (corridorLength - 1);
                        break;

                    case WEST:
                        structureBoundingBox.minX = x - (corridorLength - 1);
                        structureBoundingBox.maxZ = z + 2;
                        break;

                    case EAST:
                        structureBoundingBox.maxX = x + (corridorLength - 1);
                        structureBoundingBox.maxZ = z + 2;
                }

                if (StructureComponent.findIntersecting(list, structureBoundingBox) == null)
                {
                    break;
                }
            }

            return sections > 0 ? structureBoundingBox : null;
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            int componentType = this.getComponentType();
            int directionRoll = rand.nextInt(4);

            if (this.coordBaseMode != null)
            {
                switch (this.coordBaseMode)
                {
                    case NORTH:
                        if (directionRoll <= 1)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.minX,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.minZ - 1,
                                this.coordBaseMode,
                                componentType
                            );
                        }
                        else if (directionRoll == 2)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.minX - 1,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.minZ,
                                EnumFacing.WEST,
                                componentType
                            );
                        }
                        else
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.maxX + 1,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.minZ,
                                EnumFacing.EAST,
                                componentType
                            );
                        }

                        break;

                    case SOUTH:
                        if (directionRoll <= 1)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.minX,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.maxZ + 1,
                                this.coordBaseMode,
                                componentType
                            );
                        }
                        else if (directionRoll == 2)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.minX - 1,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.maxZ - 3,
                                EnumFacing.WEST,
                                componentType
                            );
                        }
                        else
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.maxX + 1,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.maxZ - 3,
                                EnumFacing.EAST,
                                componentType
                            );
                        }

                        break;

                    case WEST:
                        if (directionRoll <= 1)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.minX - 1,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.minZ,
                                this.coordBaseMode,
                                componentType
                            );
                        }
                        else if (directionRoll == 2)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.minX,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.minZ - 1,
                                EnumFacing.NORTH,
                                componentType
                            );
                        }
                        else
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.minX,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.maxZ + 1,
                                EnumFacing.SOUTH,
                                componentType
                            );
                        }

                        break;

                    case EAST:
                        if (directionRoll <= 1)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.maxX + 1,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.minZ,
                                this.coordBaseMode,
                                componentType
                            );
                        }
                        else if (directionRoll == 2)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.maxX - 3,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.minZ - 1,
                                EnumFacing.NORTH,
                                componentType
                            );
                        }
                        else
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn,
                                listIn,
                                rand,
                                this.boundingBox.maxX - 3,
                                this.boundingBox.minY - 1 + rand.nextInt(3),
                                this.boundingBox.maxZ + 1,
                                EnumFacing.SOUTH,
                                componentType
                            );
                        }
                }
            }

            if (componentType < 8)
            {
                if (this.coordBaseMode != EnumFacing.NORTH && this.coordBaseMode != EnumFacing.SOUTH)
                {
                    for (int index = this.boundingBox.minX + 3; index + 3 <= this.boundingBox.maxX; index += 5)
                    {
                        int northSouthBranchRoll = rand.nextInt(5);

                        if (northSouthBranchRoll == 0)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn, listIn, rand, index, this.boundingBox.minY, this.boundingBox.minZ - 1, EnumFacing.NORTH, componentType + 1
                            );
                        }
                        else if (northSouthBranchRoll == 1)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn, listIn, rand, index, this.boundingBox.minY, this.boundingBox.maxZ + 1, EnumFacing.SOUTH, componentType + 1
                            );
                        }
                    }
                }
                else
                {
                    for (int branchZ = this.boundingBox.minZ + 3; branchZ + 3 <= this.boundingBox.maxZ; branchZ += 5)
                    {
                        int eastWestBranchRoll = rand.nextInt(5);

                        if (eastWestBranchRoll == 0)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn, listIn, rand, this.boundingBox.minX - 1, this.boundingBox.minY, branchZ, EnumFacing.WEST, componentType + 1
                            );
                        }
                        else if (eastWestBranchRoll == 1)
                        {
                            StructureMineshaftPieces.generateAndAddPiece(
                                componentIn, listIn, rand, this.boundingBox.maxX + 1, this.boundingBox.minY, branchZ, EnumFacing.EAST, componentType + 1
                            );
                        }
                    }
                }
            }
        }

        @Override
        protected boolean generateChestContents(
            World worldIn,
            StructureBoundingBox boundingBoxIn,
            Random rand,
            int x,
            int y,
            int z,
            List<WeightedRandomChestContent> listIn,
            int max
        )
        {
            BlockPos blockPos = new BlockPos(
                this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z)
            );

            if (boundingBoxIn.isVecInside(blockPos) && worldIn.getBlockState(blockPos).getBlock().getMaterial() == Material.air)
            {
                int meta = rand.nextBoolean() ? 1 : 0;
                worldIn.setBlockState(blockPos, Blocks.rail.getStateFromMeta(this.getMetadataWithOffset(Blocks.rail, meta)), 2);
                EntityMinecartChest entityMinecartChest = new EntityMinecartChest(
                    worldIn, blockPos.getX() + 0.5F, blockPos.getY() + 0.5F, blockPos.getZ() + 0.5F
                );
                WeightedRandomChestContent.generateChestContents(rand, listIn, entityMinecartChest, max);
                worldIn.spawnEntityInWorld(entityMinecartChest);
                return true;
            }
            else
            {
                return false;
            }
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            int xMin = 0;
            int xMax = 2;
            int yMin = 0;
            int yMax = 2;
            int zMax = this.sectionCount * 5 - 1;
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 2, 1, zMax, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            this.randomlyFillWithBlocks(
                worldIn, structureBoundingBoxIn, randomIn, 0.8F, 0, 2, 0, 2, 2, zMax, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false
            );

            if (this.hasSpiders)
            {
                this.randomlyFillWithBlocks(
                    worldIn, structureBoundingBoxIn, randomIn, 0.6F, 0, 0, 0, 2, 1, zMax, Blocks.web.getDefaultState(), Blocks.air.getDefaultState(), false
                );
            }

            for (int index = 0; index < this.sectionCount; index++)
            {
                int zMin = 2 + index * 5;
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 0, zMin, 0, 1, zMin, Blocks.oak_fence.getDefaultState(), Blocks.air.getDefaultState(), false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 0, zMin, 2, 1, zMin, Blocks.oak_fence.getDefaultState(), Blocks.air.getDefaultState(), false);

                if (randomIn.nextInt(4) == 0)
                {
                    this.fillWithBlocks(
                        worldIn, structureBoundingBoxIn, 0, 2, zMin, 0, 2, zMin, Blocks.planks.getDefaultState(), Blocks.air.getDefaultState(), false
                    );
                    this.fillWithBlocks(
                        worldIn, structureBoundingBoxIn, 2, 2, zMin, 2, 2, zMin, Blocks.planks.getDefaultState(), Blocks.air.getDefaultState(), false
                    );
                }
                else
                {
                    this.fillWithBlocks(
                        worldIn, structureBoundingBoxIn, 0, 2, zMin, 2, 2, zMin, Blocks.planks.getDefaultState(), Blocks.air.getDefaultState(), false
                    );
                }

                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.1F, 0, 2, zMin - 1, Blocks.web.getDefaultState());
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.1F, 2, 2, zMin - 1, Blocks.web.getDefaultState());
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.1F, 0, 2, zMin + 1, Blocks.web.getDefaultState());
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.1F, 2, 2, zMin + 1, Blocks.web.getDefaultState());
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.05F, 0, 2, zMin - 2, Blocks.web.getDefaultState());
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.05F, 2, 2, zMin - 2, Blocks.web.getDefaultState());
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.05F, 0, 2, zMin + 2, Blocks.web.getDefaultState());
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.05F, 2, 2, zMin + 2, Blocks.web.getDefaultState());
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.05F, 1, 2, zMin - 1, Blocks.torch.getStateFromMeta(EnumFacing.UP.getIndex()));
                this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.05F, 1, 2, zMin + 1, Blocks.torch.getStateFromMeta(EnumFacing.UP.getIndex()));

                if (randomIn.nextInt(100) == 0)
                {
                    this.generateChestContents(
                        worldIn,
                        structureBoundingBoxIn,
                        randomIn,
                        2,
                        0,
                        zMin - 1,
                        WeightedRandomChestContent.copyAndAppend(StructureMineshaftPieces.CHEST_CONTENT_WEIGHT_LIST, Items.enchanted_book.getRandom(randomIn)),
                        3 + randomIn.nextInt(4)
                    );
                }

                if (randomIn.nextInt(100) == 0)
                {
                    this.generateChestContents(
                        worldIn,
                        structureBoundingBoxIn,
                        randomIn,
                        0,
                        0,
                        zMin + 1,
                        WeightedRandomChestContent.copyAndAppend(StructureMineshaftPieces.CHEST_CONTENT_WEIGHT_LIST, Items.enchanted_book.getRandom(randomIn)),
                        3 + randomIn.nextInt(4)
                    );
                }

                if (this.hasSpiders && !this.spawnerPlaced)
                {
                    int y = this.getYWithOffset(0);
                    int z = zMin - 1 + randomIn.nextInt(3);
                    int x = this.getXWithOffset(1, z);
                    z = this.getZWithOffset(1, z);
                    BlockPos blockPos = new BlockPos(x, y, z);

                    if (structureBoundingBoxIn.isVecInside(blockPos))
                    {
                        this.spawnerPlaced = true;
                        worldIn.setBlockState(blockPos, Blocks.mob_spawner.getDefaultState(), 2);
                        TileEntity tileEntity = worldIn.getTileEntity(blockPos);

                        if (tileEntity instanceof TileEntityMobSpawner)
                        {
                            ((TileEntityMobSpawner)tileEntity).getSpawnerBaseLogic().setEntityName("CaveSpider");
                        }
                    }
                }
            }

            for (int floorX = 0; floorX <= 2; floorX++)
            {
                for (int floorZ = 0; floorZ <= zMax; floorZ++)
                {
                    int belowFloorY = -1;
                    IBlockState blockState = this.getBlockStateFromPos(worldIn, floorX, belowFloorY, floorZ, structureBoundingBoxIn);

                    if (blockState.getBlock().getMaterial() == Material.air)
                    {
                        int plankY = -1;
                        this.setBlockState(worldIn, Blocks.planks.getDefaultState(), floorX, plankY, floorZ, structureBoundingBoxIn);
                    }
                }
            }

            if (this.hasRails)
            {
                for (int railZ = 0; railZ <= zMax; railZ++)
                {
                    IBlockState railBaseState = this.getBlockStateFromPos(worldIn, 1, -1, railZ, structureBoundingBoxIn);

                    if (railBaseState.getBlock().getMaterial() != Material.air && railBaseState.getBlock().isFullBlock())
                    {
                        this.randomlyPlaceBlock(
                            worldIn, structureBoundingBoxIn, randomIn, 0.7F, 1, 0, railZ, Blocks.rail.getStateFromMeta(this.getMetadataWithOffset(Blocks.rail, 0))
                        );
                    }
                }
            }

            return true;
        }
    }

    public static class Cross extends StructureComponent
    {
        private EnumFacing corridorDirection;
        private boolean isMultipleFloors;

        public Cross()
        {
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            tagCompound.setBoolean("tf", this.isMultipleFloors);
            tagCompound.setInteger("D", this.corridorDirection.getHorizontalIndex());
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            this.isMultipleFloors = tagCompound.getBoolean("tf");
            this.corridorDirection = EnumFacing.getHorizontal(tagCompound.getInteger("D"));
        }

        public Cross(int type, Random rand, StructureBoundingBox structurebb, EnumFacing facing)
        {
            super(type);
            this.corridorDirection = facing;
            this.boundingBox = structurebb;
            this.isMultipleFloors = structurebb.getYSize() > 3;
        }

        public static StructureBoundingBox findCrossing(
            List<StructureComponent> listIn, Random rand, int x, int y, int z, EnumFacing facing
        )
        {
            StructureBoundingBox structureBoundingBox = new StructureBoundingBox(x, y, z, x, y + 2, z);

            if (rand.nextInt(4) == 0)
            {
                structureBoundingBox.maxY += 4;
            }

            switch (facing)
            {
                case NORTH:
                    structureBoundingBox.minX = x - 1;
                    structureBoundingBox.maxX = x + 3;
                    structureBoundingBox.minZ = z - 4;
                    break;

                case SOUTH:
                    structureBoundingBox.minX = x - 1;
                    structureBoundingBox.maxX = x + 3;
                    structureBoundingBox.maxZ = z + 4;
                    break;

                case WEST:
                    structureBoundingBox.minX = x - 4;
                    structureBoundingBox.minZ = z - 1;
                    structureBoundingBox.maxZ = z + 3;
                    break;

                case EAST:
                    structureBoundingBox.maxX = x + 4;
                    structureBoundingBox.minZ = z - 1;
                    structureBoundingBox.maxZ = z + 3;
            }

            return StructureComponent.findIntersecting(listIn, structureBoundingBox) != null ? null : structureBoundingBox;
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            int componentType = this.getComponentType();

            switch (this.corridorDirection)
            {
                case NORTH:
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ - 1,
                        EnumFacing.NORTH,
                        componentType
                    );
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX - 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ + 1,
                        EnumFacing.WEST,
                        componentType
                    );
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.maxX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ + 1,
                        EnumFacing.EAST,
                        componentType
                    );
                    break;

                case SOUTH:
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.maxZ + 1,
                        EnumFacing.SOUTH,
                        componentType
                    );
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX - 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ + 1,
                        EnumFacing.WEST,
                        componentType
                    );
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.maxX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ + 1,
                        EnumFacing.EAST,
                        componentType
                    );
                    break;

                case WEST:
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ - 1,
                        EnumFacing.NORTH,
                        componentType
                    );
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.maxZ + 1,
                        EnumFacing.SOUTH,
                        componentType
                    );
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX - 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ + 1,
                        EnumFacing.WEST,
                        componentType
                    );
                    break;

                case EAST:
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ - 1,
                        EnumFacing.NORTH,
                        componentType
                    );
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.maxZ + 1,
                        EnumFacing.SOUTH,
                        componentType
                    );
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.maxX + 1,
                        this.boundingBox.minY,
                        this.boundingBox.minZ + 1,
                        EnumFacing.EAST,
                        componentType
                    );
            }

            if (this.isMultipleFloors)
            {
                if (rand.nextBoolean())
                {
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + 1,
                        this.boundingBox.minY + 3 + 1,
                        this.boundingBox.minZ - 1,
                        EnumFacing.NORTH,
                        componentType
                    );
                }

                if (rand.nextBoolean())
                {
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX - 1,
                        this.boundingBox.minY + 3 + 1,
                        this.boundingBox.minZ + 1,
                        EnumFacing.WEST,
                        componentType
                    );
                }

                if (rand.nextBoolean())
                {
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.maxX + 1,
                        this.boundingBox.minY + 3 + 1,
                        this.boundingBox.minZ + 1,
                        EnumFacing.EAST,
                        componentType
                    );
                }

                if (rand.nextBoolean())
                {
                    StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + 1,
                        this.boundingBox.minY + 3 + 1,
                        this.boundingBox.maxZ + 1,
                        EnumFacing.SOUTH,
                        componentType
                    );
                }
            }
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            if (this.isMultipleFloors)
            {
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    this.boundingBox.minX + 1,
                    this.boundingBox.minY,
                    this.boundingBox.minZ,
                    this.boundingBox.maxX - 1,
                    this.boundingBox.minY + 3 - 1,
                    this.boundingBox.maxZ,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    this.boundingBox.minX,
                    this.boundingBox.minY,
                    this.boundingBox.minZ + 1,
                    this.boundingBox.maxX,
                    this.boundingBox.minY + 3 - 1,
                    this.boundingBox.maxZ - 1,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    this.boundingBox.minX + 1,
                    this.boundingBox.maxY - 2,
                    this.boundingBox.minZ,
                    this.boundingBox.maxX - 1,
                    this.boundingBox.maxY,
                    this.boundingBox.maxZ,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    this.boundingBox.minX,
                    this.boundingBox.maxY - 2,
                    this.boundingBox.minZ + 1,
                    this.boundingBox.maxX,
                    this.boundingBox.maxY,
                    this.boundingBox.maxZ - 1,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    this.boundingBox.minX + 1,
                    this.boundingBox.minY + 3,
                    this.boundingBox.minZ + 1,
                    this.boundingBox.maxX - 1,
                    this.boundingBox.minY + 3,
                    this.boundingBox.maxZ - 1,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
            }
            else
            {
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    this.boundingBox.minX + 1,
                    this.boundingBox.minY,
                    this.boundingBox.minZ,
                    this.boundingBox.maxX - 1,
                    this.boundingBox.maxY,
                    this.boundingBox.maxZ,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    this.boundingBox.minX,
                    this.boundingBox.minY,
                    this.boundingBox.minZ + 1,
                    this.boundingBox.maxX,
                    this.boundingBox.maxY,
                    this.boundingBox.maxZ - 1,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
            }

            this.fillWithBlocks(
                worldIn,
                structureBoundingBoxIn,
                this.boundingBox.minX + 1,
                this.boundingBox.minY,
                this.boundingBox.minZ + 1,
                this.boundingBox.minX + 1,
                this.boundingBox.maxY,
                this.boundingBox.minZ + 1,
                Blocks.planks.getDefaultState(),
                Blocks.air.getDefaultState(),
                false
            );
            this.fillWithBlocks(
                worldIn,
                structureBoundingBoxIn,
                this.boundingBox.minX + 1,
                this.boundingBox.minY,
                this.boundingBox.maxZ - 1,
                this.boundingBox.minX + 1,
                this.boundingBox.maxY,
                this.boundingBox.maxZ - 1,
                Blocks.planks.getDefaultState(),
                Blocks.air.getDefaultState(),
                false
            );
            this.fillWithBlocks(
                worldIn,
                structureBoundingBoxIn,
                this.boundingBox.maxX - 1,
                this.boundingBox.minY,
                this.boundingBox.minZ + 1,
                this.boundingBox.maxX - 1,
                this.boundingBox.maxY,
                this.boundingBox.minZ + 1,
                Blocks.planks.getDefaultState(),
                Blocks.air.getDefaultState(),
                false
            );
            this.fillWithBlocks(
                worldIn,
                structureBoundingBoxIn,
                this.boundingBox.maxX - 1,
                this.boundingBox.minY,
                this.boundingBox.maxZ - 1,
                this.boundingBox.maxX - 1,
                this.boundingBox.maxY,
                this.boundingBox.maxZ - 1,
                Blocks.planks.getDefaultState(),
                Blocks.air.getDefaultState(),
                false
            );

            for (int index = this.boundingBox.minX; index <= this.boundingBox.maxX; index++)
            {
                for (int floorZ = this.boundingBox.minZ; floorZ <= this.boundingBox.maxZ; floorZ++)
                {
                    if (this.getBlockStateFromPos(worldIn, index, this.boundingBox.minY - 1, floorZ, structureBoundingBoxIn).getBlock().getMaterial()
                            == Material.air)
                    {
                        this.setBlockState(worldIn, Blocks.planks.getDefaultState(), index, this.boundingBox.minY - 1, floorZ, structureBoundingBoxIn);
                    }
                }
            }

            return true;
        }
    }

    public static class Room extends StructureComponent
    {
        private List<StructureBoundingBox> roomsLinkedToTheRoom = Lists.newLinkedList();

        public Room()
        {
        }

        public Room(int type, Random rand, int x, int z)
        {
            super(type);
            this.boundingBox = new StructureBoundingBox(
                x, 50, z, x + 7 + rand.nextInt(6), 54 + rand.nextInt(6), z + 7 + rand.nextInt(6)
            );
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            int componentType = this.getComponentType();
            int exitHeightRange = this.boundingBox.getYSize() - 3 - 1;

            if (exitHeightRange <= 0)
            {
                exitHeightRange = 1;
            }

            int wallOffset = 0;

            while (wallOffset < this.boundingBox.getXSize())
            {
                wallOffset += rand.nextInt(this.boundingBox.getXSize());

                if (wallOffset + 3 > this.boundingBox.getXSize())
                {
                    break;
                }

                StructureComponent structureComponent = StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + wallOffset,
                        this.boundingBox.minY + rand.nextInt(exitHeightRange) + 1,
                        this.boundingBox.minZ - 1,
                        EnumFacing.NORTH,
                        componentType
                                                        );

                if (structureComponent != null)
                {
                    StructureBoundingBox boundingBox = structureComponent.getBoundingBox();
                    this.roomsLinkedToTheRoom
                    .add(
                        new StructureBoundingBox(
                            boundingBox.minX,
                            boundingBox.minY,
                            this.boundingBox.minZ,
                            boundingBox.maxX,
                            boundingBox.maxY,
                            this.boundingBox.minZ + 1
                        )
                    );
                }

                wallOffset += 4;
            }

            wallOffset = 0;

            while (wallOffset < this.boundingBox.getXSize())
            {
                wallOffset += rand.nextInt(this.boundingBox.getXSize());

                if (wallOffset + 3 > this.boundingBox.getXSize())
                {
                    break;
                }

                StructureComponent southExitPiece = StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX + wallOffset,
                        this.boundingBox.minY + rand.nextInt(exitHeightRange) + 1,
                        this.boundingBox.maxZ + 1,
                        EnumFacing.SOUTH,
                        componentType
                    );

                if (southExitPiece != null)
                {
                    StructureBoundingBox southExitBox = southExitPiece.getBoundingBox();
                    this.roomsLinkedToTheRoom
                    .add(
                        new StructureBoundingBox(
                            southExitBox.minX,
                            southExitBox.minY,
                            this.boundingBox.maxZ - 1,
                            southExitBox.maxX,
                            southExitBox.maxY,
                            this.boundingBox.maxZ
                        )
                    );
                }

                wallOffset += 4;
            }

            wallOffset = 0;

            while (wallOffset < this.boundingBox.getZSize())
            {
                wallOffset += rand.nextInt(this.boundingBox.getZSize());

                if (wallOffset + 3 > this.boundingBox.getZSize())
                {
                    break;
                }

                StructureComponent westExitPiece = StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.minX - 1,
                        this.boundingBox.minY + rand.nextInt(exitHeightRange) + 1,
                        this.boundingBox.minZ + wallOffset,
                        EnumFacing.WEST,
                        componentType
                    );

                if (westExitPiece != null)
                {
                    StructureBoundingBox westExitBox = westExitPiece.getBoundingBox();
                    this.roomsLinkedToTheRoom
                    .add(
                        new StructureBoundingBox(
                            this.boundingBox.minX,
                            westExitBox.minY,
                            westExitBox.minZ,
                            this.boundingBox.minX + 1,
                            westExitBox.maxY,
                            westExitBox.maxZ
                        )
                    );
                }

                wallOffset += 4;
            }

            wallOffset = 0;

            while (wallOffset < this.boundingBox.getZSize())
            {
                wallOffset += rand.nextInt(this.boundingBox.getZSize());

                if (wallOffset + 3 > this.boundingBox.getZSize())
                {
                    break;
                }

                StructureComponent eastExitPiece = StructureMineshaftPieces.generateAndAddPiece(
                        componentIn,
                        listIn,
                        rand,
                        this.boundingBox.maxX + 1,
                        this.boundingBox.minY + rand.nextInt(exitHeightRange) + 1,
                        this.boundingBox.minZ + wallOffset,
                        EnumFacing.EAST,
                        componentType
                    );

                if (eastExitPiece != null)
                {
                    StructureBoundingBox eastExitBox = eastExitPiece.getBoundingBox();
                    this.roomsLinkedToTheRoom
                    .add(
                        new StructureBoundingBox(
                            this.boundingBox.maxX - 1,
                            eastExitBox.minY,
                            eastExitBox.minZ,
                            this.boundingBox.maxX,
                            eastExitBox.maxY,
                            eastExitBox.maxZ
                        )
                    );
                }

                wallOffset += 4;
            }
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithBlocks(
                worldIn,
                structureBoundingBoxIn,
                this.boundingBox.minX,
                this.boundingBox.minY,
                this.boundingBox.minZ,
                this.boundingBox.maxX,
                this.boundingBox.minY,
                this.boundingBox.maxZ,
                Blocks.dirt.getDefaultState(),
                Blocks.air.getDefaultState(),
                true
            );
            this.fillWithBlocks(
                worldIn,
                structureBoundingBoxIn,
                this.boundingBox.minX,
                this.boundingBox.minY + 1,
                this.boundingBox.minZ,
                this.boundingBox.maxX,
                Math.min(this.boundingBox.minY + 3, this.boundingBox.maxY),
                this.boundingBox.maxZ,
                Blocks.air.getDefaultState(),
                Blocks.air.getDefaultState(),
                false
            );

            for (StructureBoundingBox structureBoundingBox : this.roomsLinkedToTheRoom)
            {
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    structureBoundingBox.minX,
                    structureBoundingBox.maxY - 2,
                    structureBoundingBox.minZ,
                    structureBoundingBox.maxX,
                    structureBoundingBox.maxY,
                    structureBoundingBox.maxZ,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
            }

            this.randomlyRareFillWithBlocks(
                worldIn,
                structureBoundingBoxIn,
                this.boundingBox.minX,
                this.boundingBox.minY + 4,
                this.boundingBox.minZ,
                this.boundingBox.maxX,
                this.boundingBox.maxY,
                this.boundingBox.maxZ,
                Blocks.air.getDefaultState(),
                false
            );
            return true;
        }

        @Override
        public void offset(int x, int y, int z)
        {
            super.offset(x, y, z);

            for (StructureBoundingBox structureBoundingBox : this.roomsLinkedToTheRoom)
            {
                structureBoundingBox.offset(x, y, z);
            }
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            NBTTagList nbtTagList = new NBTTagList();

            for (StructureBoundingBox structureBoundingBox : this.roomsLinkedToTheRoom)
            {
                nbtTagList.appendTag(structureBoundingBox.toNBTTagIntArray());
            }

            tagCompound.setTag("Entrances", nbtTagList);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            NBTTagList tagList = tagCompound.getTagList("Entrances", 11);

            for (int index = 0; index < tagList.tagCount(); index++)
            {
                this.roomsLinkedToTheRoom.add(new StructureBoundingBox(tagList.getIntArrayAt(index)));
            }
        }
    }

    public static class Stairs extends StructureComponent
    {
        public Stairs()
        {
        }

        public Stairs(int type, Random rand, StructureBoundingBox structurebb, EnumFacing facing)
        {
            super(type);
            this.coordBaseMode = facing;
            this.boundingBox = structurebb;
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
        }

        public static StructureBoundingBox findStairs(
            List<StructureComponent> listIn, Random rand, int x, int y, int z, EnumFacing facing
        )
        {
            StructureBoundingBox structureBoundingBox = new StructureBoundingBox(
                x, y - 5, z, x, y + 2, z
            );

            switch (facing)
            {
                case NORTH:
                    structureBoundingBox.maxX = x + 2;
                    structureBoundingBox.minZ = z - 8;
                    break;

                case SOUTH:
                    structureBoundingBox.maxX = x + 2;
                    structureBoundingBox.maxZ = z + 8;
                    break;

                case WEST:
                    structureBoundingBox.minX = x - 8;
                    structureBoundingBox.maxZ = z + 2;
                    break;

                case EAST:
                    structureBoundingBox.maxX = x + 8;
                    structureBoundingBox.maxZ = z + 2;
            }

            return StructureComponent.findIntersecting(listIn, structureBoundingBox) != null ? null : structureBoundingBox;
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            int componentType = this.getComponentType();

            if (this.coordBaseMode != null)
            {
                switch (this.coordBaseMode)
                {
                    case NORTH:
                        StructureMineshaftPieces.generateAndAddPiece(
                            componentIn,
                            listIn,
                            rand,
                            this.boundingBox.minX,
                            this.boundingBox.minY,
                            this.boundingBox.minZ - 1,
                            EnumFacing.NORTH,
                            componentType
                        );
                        break;

                    case SOUTH:
                        StructureMineshaftPieces.generateAndAddPiece(
                            componentIn,
                            listIn,
                            rand,
                            this.boundingBox.minX,
                            this.boundingBox.minY,
                            this.boundingBox.maxZ + 1,
                            EnumFacing.SOUTH,
                            componentType
                        );
                        break;

                    case WEST:
                        StructureMineshaftPieces.generateAndAddPiece(
                            componentIn,
                            listIn,
                            rand,
                            this.boundingBox.minX - 1,
                            this.boundingBox.minY,
                            this.boundingBox.minZ,
                            EnumFacing.WEST,
                            componentType
                        );
                        break;

                    case EAST:
                        StructureMineshaftPieces.generateAndAddPiece(
                            componentIn,
                            listIn,
                            rand,
                            this.boundingBox.maxX + 1,
                            this.boundingBox.minY,
                            this.boundingBox.minZ,
                            EnumFacing.EAST,
                            componentType
                        );
                }
            }
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 5, 0, 2, 7, 1, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 0, 7, 2, 2, 8, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);

            for (int index = 0; index < 5; index++)
            {
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBoxIn,
                    0,
                    5 - index - (index < 4 ? 1 : 0),
                    2 + index,
                    2,
                    7 - index,
                    2 + index,
                    Blocks.air.getDefaultState(),
                    Blocks.air.getDefaultState(),
                    false
                );
            }

            return true;
        }
    }
}
