package net.minecraft.world.gen.structure;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockSilverfish;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.BlockStoneSlab;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;

public class StructureStrongholdPieces
{
    private static final StructureStrongholdPieces.PieceWeight[] pieceWeightArray = new StructureStrongholdPieces.PieceWeight[]
    {
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.Straight.class, 40, 0),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.Prison.class, 5, 5),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.LeftTurn.class, 20, 0),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.RightTurn.class, 20, 0),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.RoomCrossing.class, 10, 6),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.StairsStraight.class, 5, 5),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.Stairs.class, 5, 5),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.Crossing.class, 5, 4),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.ChestCorridor.class, 5, 4),
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.Library.class, 10, 2)
        {
            @Override
            public boolean canSpawnMoreStructuresOfType(int componentType)
            {
                return super.canSpawnMoreStructuresOfType(componentType) && componentType > 4;
            }
        },
        new StructureStrongholdPieces.PieceWeight(StructureStrongholdPieces.PortalRoom.class, 20, 1)
        {
            @Override
            public boolean canSpawnMoreStructuresOfType(int componentType)
            {
                return super.canSpawnMoreStructuresOfType(componentType) && componentType > 5;
            }
        }
    };
    private static List<StructureStrongholdPieces.PieceWeight> structurePieceList;
    private static Class<? extends StructureStrongholdPieces.Stronghold> strongComponentType;
    static int totalWeight;
    private static final StructureStrongholdPieces.Stones strongholdStones = new StructureStrongholdPieces.Stones();

    public static void registerStrongholdPieces()
    {
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.ChestCorridor.class, "SHCC");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.Corridor.class, "SHFC");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.Crossing.class, "SH5C");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.LeftTurn.class, "SHLT");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.Library.class, "SHLi");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.PortalRoom.class, "SHPR");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.Prison.class, "SHPH");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.RightTurn.class, "SHRT");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.RoomCrossing.class, "SHRC");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.Stairs.class, "SHSD");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.Stairs2.class, "SHStart");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.Straight.class, "SHS");
        MapGenStructureIO.registerStructureComponent(StructureStrongholdPieces.StairsStraight.class, "SHSSD");
    }

    public static void prepareStructurePieces()
    {
        structurePieceList = Lists.newArrayList();

        for (StructureStrongholdPieces.PieceWeight structurestrongholdpieces$pieceweight : pieceWeightArray)
        {
            structurestrongholdpieces$pieceweight.instancesSpawned = 0;
            structurePieceList.add(structurestrongholdpieces$pieceweight);
        }

        strongComponentType = null;
    }

    private static boolean canAddStructurePieces()
    {
        boolean hasLimitedPiecesLeft = false;
        totalWeight = 0;

        for (StructureStrongholdPieces.PieceWeight structurestrongholdpieces$pieceweight : structurePieceList)
        {
            if (structurestrongholdpieces$pieceweight.instancesLimit > 0
                    && structurestrongholdpieces$pieceweight.instancesSpawned < structurestrongholdpieces$pieceweight.instancesLimit)
            {
                hasLimitedPiecesLeft = true;
            }

            totalWeight = totalWeight + structurestrongholdpieces$pieceweight.pieceWeight;
        }

        return hasLimitedPiecesLeft;
    }

    private static StructureStrongholdPieces.Stronghold findAndCreatePieceFactory(
        Class<? extends StructureStrongholdPieces.Stronghold> clazz,
        List<StructureComponent> list,
        Random random,
        int structureMinX,
        int structureMinY,
        int structureMinZ,
        EnumFacing facing,
        int componentType
    )
    {
        StructureStrongholdPieces.Stronghold structurestrongholdpieces$stronghold = null;

        if (clazz == StructureStrongholdPieces.Straight.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.Straight.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.Prison.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.Prison.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.LeftTurn.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.LeftTurn.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.RightTurn.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.RightTurn.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.RoomCrossing.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.RoomCrossing.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.StairsStraight.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.StairsStraight.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.Stairs.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.Stairs.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.Crossing.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.Crossing.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.ChestCorridor.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.ChestCorridor.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.Library.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.Library.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }
        else if (clazz == StructureStrongholdPieces.PortalRoom.class)
        {
            structurestrongholdpieces$stronghold = StructureStrongholdPieces.PortalRoom.createPiece(
                    list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                                                   );
        }

        return structurestrongholdpieces$stronghold;
    }

    private static StructureStrongholdPieces.Stronghold generatePieceFromSmallDoor(
        StructureStrongholdPieces.Stairs2 startPiece,
        List<StructureComponent> list,
        Random random,
        int structureMinX,
        int structureMinY,
        int structureMinZ,
        EnumFacing facing,
        int componentType
    )
    {
        if (!canAddStructurePieces())
        {
            return null;
        }

        if (strongComponentType != null)
        {
            StructureStrongholdPieces.Stronghold structurestrongholdpieces$stronghold = findAndCreatePieceFactory(
                    strongComponentType, list, random, structureMinX, structureMinY, structureMinZ, facing, componentType
                );
            strongComponentType = null;

            if (structurestrongholdpieces$stronghold != null)
            {
                return structurestrongholdpieces$stronghold;
            }
        }

        int attempt = 0;

        while (attempt < 5)
        {
            attempt++;
            int randomWeight = random.nextInt(totalWeight);

            for (StructureStrongholdPieces.PieceWeight structurestrongholdpieces$pieceweight : structurePieceList)
            {
                randomWeight -= structurestrongholdpieces$pieceweight.pieceWeight;

                if (randomWeight < 0)
                {
                    if (!structurestrongholdpieces$pieceweight.canSpawnMoreStructuresOfType(componentType) || structurestrongholdpieces$pieceweight == startPiece.strongholdPieceWeight)
                    {
                        break;
                    }

                    StructureStrongholdPieces.Stronghold structurestrongholdpieces$stronghold1 = findAndCreatePieceFactory(
                            structurestrongholdpieces$pieceweight.pieceClass,
                            list,
                            random,
                            structureMinX,
                            structureMinY,
                            structureMinZ,
                            facing,
                            componentType
                        );

                    if (structurestrongholdpieces$stronghold1 != null)
                    {
                        structurestrongholdpieces$pieceweight.instancesSpawned++;
                        startPiece.strongholdPieceWeight = structurestrongholdpieces$pieceweight;

                        if (!structurestrongholdpieces$pieceweight.canSpawnMoreStructures())
                        {
                            structurePieceList.remove(structurestrongholdpieces$pieceweight);
                        }

                        return structurestrongholdpieces$stronghold1;
                    }
                }
            }
        }

        StructureBoundingBox structureBoundingBox = StructureStrongholdPieces.Corridor.findPieceBox(
                list, random, structureMinX, structureMinY, structureMinZ, facing
            );
        return structureBoundingBox != null && structureBoundingBox.minY > 1
               ? new StructureStrongholdPieces.Corridor(componentType, random, structureBoundingBox, facing)
               : null;
    }

    private static StructureComponent generateAndAddPiece(
        StructureStrongholdPieces.Stairs2 startPiece,
        List<StructureComponent> list,
        Random random,
        int structureMinX,
        int structureMinY,
        int structureMinZ,
        EnumFacing facing,
        int componentType
    )
    {
        if (componentType > 50)
        {
            return null;
        }

        if (Math.abs(structureMinX - startPiece.getBoundingBox().minX) <= 112 && Math.abs(structureMinZ - startPiece.getBoundingBox().minZ) <= 112)
        {
            StructureComponent structureComponent = generatePieceFromSmallDoor(
                    startPiece, list, random, structureMinX, structureMinY, structureMinZ, facing, componentType + 1
                                                    );

            if (structureComponent != null)
            {
                list.add(structureComponent);
                startPiece.pendingChildren.add(structureComponent);
            }

            return structureComponent;
        }
        else
        {
            return null;
        }
    }

    public static class ChestCorridor extends StructureStrongholdPieces.Stronghold
    {
        private static final List<WeightedRandomChestContent> strongholdChestContents = Lists.newArrayList(
                new WeightedRandomChestContent(Items.ender_pearl, 0, 1, 1, 10),
                new WeightedRandomChestContent(Items.diamond, 0, 1, 3, 3),
                new WeightedRandomChestContent(Items.iron_ingot, 0, 1, 5, 10),
                new WeightedRandomChestContent(Items.gold_ingot, 0, 1, 3, 5),
                new WeightedRandomChestContent(Items.redstone, 0, 4, 9, 5),
                new WeightedRandomChestContent(Items.bread, 0, 1, 3, 15),
                new WeightedRandomChestContent(Items.apple, 0, 1, 3, 15),
                new WeightedRandomChestContent(Items.iron_pickaxe, 0, 1, 1, 5),
                new WeightedRandomChestContent(Items.iron_sword, 0, 1, 1, 5),
                new WeightedRandomChestContent(Items.iron_chestplate, 0, 1, 1, 5),
                new WeightedRandomChestContent(Items.iron_helmet, 0, 1, 1, 5),
                new WeightedRandomChestContent(Items.iron_leggings, 0, 1, 1, 5),
                new WeightedRandomChestContent(Items.iron_boots, 0, 1, 1, 5),
                new WeightedRandomChestContent(Items.golden_apple, 0, 1, 1, 1),
                new WeightedRandomChestContent(Items.saddle, 0, 1, 1, 1),
                new WeightedRandomChestContent(Items.iron_horse_armor, 0, 1, 1, 1),
                new WeightedRandomChestContent(Items.golden_horse_armor, 0, 1, 1, 1),
                new WeightedRandomChestContent(Items.diamond_horse_armor, 0, 1, 1, 1)
            );
        private boolean hasMadeChest;

        public ChestCorridor()
        {
        }

        public ChestCorridor(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            super.writeStructureToNBT(tagCompound);
            tagCompound.setBoolean("Chest", this.hasMadeChest);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            super.readStructureFromNBT(tagCompound);
            this.hasMadeChest = tagCompound.getBoolean("Chest");
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            this.getNextComponentNormal((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);
        }

        public static StructureStrongholdPieces.ChestCorridor createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -1, 0, 5, 5, 7, facing);
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.ChestCorridor(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 4, 4, 6, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 1, 1, 0);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, StructureStrongholdPieces.Stronghold.Door.OPENING, 1, 1, 6);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 2, 3, 1, 4, Blocks.stonebrick.getDefaultState(), Blocks.stonebrick.getDefaultState(), false);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.SMOOTHBRICK.getMetadata()), 3, 1, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.SMOOTHBRICK.getMetadata()), 3, 1, 5, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.SMOOTHBRICK.getMetadata()), 3, 2, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.SMOOTHBRICK.getMetadata()), 3, 2, 4, structureBoundingBoxIn);

            for (int index = 2; index <= 4; index++)
            {
                this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.SMOOTHBRICK.getMetadata()), 2, 1, index, structureBoundingBoxIn);
            }

            if (!this.hasMadeChest && structureBoundingBoxIn.isVecInside(new BlockPos(this.getXWithOffset(3, 3), this.getYWithOffset(2), this.getZWithOffset(3, 3))))
            {
                this.hasMadeChest = true;
                this.generateChestContents(
                    worldIn,
                    structureBoundingBoxIn,
                    randomIn,
                    3,
                    2,
                    3,
                    WeightedRandomChestContent.copyAndAppend(strongholdChestContents, Items.enchanted_book.getRandom(randomIn)),
                    2 + randomIn.nextInt(2)
                );
            }

            return true;
        }
    }

    public static class Corridor extends StructureStrongholdPieces.Stronghold
    {
        private int steps;

        public Corridor()
        {
        }

        public Corridor(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.boundingBox = structureBoundingBox;
            this.steps = facing != EnumFacing.NORTH && facing != EnumFacing.SOUTH ? structureBoundingBox.getXSize() : structureBoundingBox.getZSize();
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            super.writeStructureToNBT(tagCompound);
            tagCompound.setInteger("Steps", this.steps);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            super.readStructureFromNBT(tagCompound);
            this.steps = tagCompound.getInteger("Steps");
        }

        public static StructureBoundingBox findPieceBox(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing
        )
        {
            int maxCorridorLength = 3;
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -1, 0, 5, 5, 4, facing);
            StructureComponent structureComponent = StructureComponent.findIntersecting(list, componentToAddBoundingBox);

            if (structureComponent == null)
            {
                return null;
            }

            if (structureComponent.getBoundingBox().minY == componentToAddBoundingBox.minY)
            {
                for (int index = 3; index >= 1; index--)
                {
                    componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -1, 0, 5, 5, index - 1, facing);

                    if (!structureComponent.getBoundingBox().intersectsWith(componentToAddBoundingBox))
                    {
                        return StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -1, 0, 5, 5, index, facing);
                    }
                }
            }

            return null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            for (int index = 0; index < this.steps; index++)
            {
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 0, 0, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 1, 0, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 2, 0, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3, 0, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 4, 0, index, structureBoundingBoxIn);

                for (int wallY = 1; wallY <= 3; wallY++)
                {
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 0, wallY, index, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.air.getDefaultState(), 1, wallY, index, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.air.getDefaultState(), 2, wallY, index, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.air.getDefaultState(), 3, wallY, index, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 4, wallY, index, structureBoundingBoxIn);
                }

                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 0, 4, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 1, 4, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 2, 4, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3, 4, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 4, 4, index, structureBoundingBoxIn);
            }

            return true;
        }
    }

    public static class Crossing extends StructureStrongholdPieces.Stronghold
    {
        private boolean leftLow;
        private boolean leftHigh;
        private boolean rightLow;
        private boolean rightHigh;

        public Crossing()
        {
        }

        public Crossing(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
            this.leftLow = random.nextBoolean();
            this.leftHigh = random.nextBoolean();
            this.rightLow = random.nextBoolean();
            this.rightHigh = random.nextInt(3) > 0;
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            super.writeStructureToNBT(tagCompound);
            tagCompound.setBoolean("leftLow", this.leftLow);
            tagCompound.setBoolean("leftHigh", this.leftHigh);
            tagCompound.setBoolean("rightLow", this.rightLow);
            tagCompound.setBoolean("rightHigh", this.rightHigh);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            super.readStructureFromNBT(tagCompound);
            this.leftLow = tagCompound.getBoolean("leftLow");
            this.leftHigh = tagCompound.getBoolean("leftHigh");
            this.rightLow = tagCompound.getBoolean("rightLow");
            this.rightHigh = tagCompound.getBoolean("rightHigh");
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            int lowExitOffsetY = 3;
            int highExitOffsetY = 5;

            if (this.coordBaseMode == EnumFacing.WEST || this.coordBaseMode == EnumFacing.NORTH)
            {
                lowExitOffsetY = 8 - lowExitOffsetY;
                highExitOffsetY = 8 - highExitOffsetY;
            }

            this.getNextComponentNormal((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 5, 1);

            if (this.leftLow)
            {
                this.getNextComponentX((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, lowExitOffsetY, 1);
            }

            if (this.leftHigh)
            {
                this.getNextComponentX((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, highExitOffsetY, 7);
            }

            if (this.rightLow)
            {
                this.getNextComponentZ((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, lowExitOffsetY, 1);
            }

            if (this.rightHigh)
            {
                this.getNextComponentZ((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, highExitOffsetY, 7);
            }
        }

        public static StructureStrongholdPieces.Crossing createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(
                    structureMinX, structureMinY, structureMinZ, -4, -3, 0, 10, 9, 11, facing
                );
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.Crossing(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 9, 8, 10, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 4, 3, 0);

            if (this.leftLow)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 1, 0, 5, 3, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }

            if (this.rightLow)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 3, 1, 9, 5, 3, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }

            if (this.leftHigh)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 5, 7, 0, 7, 9, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }

            if (this.rightHigh)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 5, 7, 9, 7, 9, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 10, 7, 3, 10, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 1, 2, 1, 8, 2, 6, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 4, 1, 5, 4, 4, 9, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 8, 1, 5, 8, 4, 9, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 1, 4, 7, 3, 4, 9, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 1, 3, 5, 3, 3, 6, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 4, 3, 3, 4, Blocks.stone_slab.getDefaultState(), Blocks.stone_slab.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 4, 6, 3, 4, 6, Blocks.stone_slab.getDefaultState(), Blocks.stone_slab.getDefaultState(), false);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 5, 1, 7, 7, 1, 8, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 9, 7, 1, 9, Blocks.stone_slab.getDefaultState(), Blocks.stone_slab.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 2, 7, 7, 2, 7, Blocks.stone_slab.getDefaultState(), Blocks.stone_slab.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 5, 7, 4, 5, 9, Blocks.stone_slab.getDefaultState(), Blocks.stone_slab.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 8, 5, 7, 8, 5, 9, Blocks.stone_slab.getDefaultState(), Blocks.stone_slab.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 5, 7, 7, 5, 9, Blocks.double_stone_slab.getDefaultState(), Blocks.double_stone_slab.getDefaultState(), false);
            this.setBlockState(worldIn, Blocks.torch.getDefaultState(), 6, 5, 6, structureBoundingBoxIn);
            return true;
        }
    }

    public static class LeftTurn extends StructureStrongholdPieces.Stronghold
    {
        public LeftTurn()
        {
        }

        public LeftTurn(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            if (this.coordBaseMode != EnumFacing.NORTH && this.coordBaseMode != EnumFacing.EAST)
            {
                this.getNextComponentZ((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);
            }
            else
            {
                this.getNextComponentX((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);
            }
        }

        public static StructureStrongholdPieces.LeftTurn createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -1, 0, 5, 5, 5, facing);
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.LeftTurn(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 4, 4, 4, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 1, 1, 0);

            if (this.coordBaseMode != EnumFacing.NORTH && this.coordBaseMode != EnumFacing.EAST)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 1, 1, 4, 3, 3, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }
            else
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 1, 0, 3, 3, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }

            return true;
        }
    }

    public static class Library extends StructureStrongholdPieces.Stronghold
    {
        private static final List<WeightedRandomChestContent> strongholdLibraryChestContents = Lists.newArrayList(
                new WeightedRandomChestContent(Items.book, 0, 1, 3, 20),
                new WeightedRandomChestContent(Items.paper, 0, 2, 7, 20),
                new WeightedRandomChestContent(Items.map, 0, 1, 1, 1),
                new WeightedRandomChestContent(Items.compass, 0, 1, 1, 1)
            );
        private boolean isLargeRoom;

        public Library()
        {
        }

        public Library(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
            this.isLargeRoom = structureBoundingBox.getYSize() > 6;
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            super.writeStructureToNBT(tagCompound);
            tagCompound.setBoolean("Tall", this.isLargeRoom);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            super.readStructureFromNBT(tagCompound);
            this.isLargeRoom = tagCompound.getBoolean("Tall");
        }

        public static StructureStrongholdPieces.Library createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(
                    structureMinX, structureMinY, structureMinZ, -4, -1, 0, 14, 11, 15, facing
                );

            if (!canStrongholdGoDeeper(componentToAddBoundingBox) || StructureComponent.findIntersecting(list, componentToAddBoundingBox) != null)
            {
                componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -4, -1, 0, 14, 6, 15, facing);

                if (!canStrongholdGoDeeper(componentToAddBoundingBox) || StructureComponent.findIntersecting(list, componentToAddBoundingBox) != null)
                {
                    return null;
                }
            }

            return new StructureStrongholdPieces.Library(componentType, random, componentToAddBoundingBox, facing);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            int roomHeight = 11;

            if (!this.isLargeRoom)
            {
                roomHeight = 6;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 13, roomHeight - 1, 14, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 4, 1, 0);
            this.randomlyFillWithBlocks(
                worldIn, structureBoundingBoxIn, randomIn, 0.07F, 2, 1, 1, 11, 4, 13, Blocks.web.getDefaultState(), Blocks.web.getDefaultState(), false
            );
            int leftShelfX = 1;
            int rightShelfX = 12;

            for (int index = 1; index <= 13; index++)
            {
                if ((index - 1) % 4 == 0)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, index, 1, 4, index, Blocks.planks.getDefaultState(), Blocks.planks.getDefaultState(), false);
                    this.fillWithBlocks(
                        worldIn, structureBoundingBoxIn, 12, 1, index, 12, 4, index, Blocks.planks.getDefaultState(), Blocks.planks.getDefaultState(), false
                    );
                    this.setBlockState(worldIn, Blocks.torch.getDefaultState(), 2, 3, index, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.torch.getDefaultState(), 11, 3, index, structureBoundingBoxIn);

                    if (this.isLargeRoom)
                    {
                        this.fillWithBlocks(
                            worldIn, structureBoundingBoxIn, 1, 6, index, 1, 9, index, Blocks.planks.getDefaultState(), Blocks.planks.getDefaultState(), false
                        );
                        this.fillWithBlocks(
                            worldIn, structureBoundingBoxIn, 12, 6, index, 12, 9, index, Blocks.planks.getDefaultState(), Blocks.planks.getDefaultState(), false
                        );
                    }
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, index, 1, 4, index, Blocks.bookshelf.getDefaultState(), Blocks.bookshelf.getDefaultState(), false);
                    this.fillWithBlocks(
                        worldIn, structureBoundingBoxIn, 12, 1, index, 12, 4, index, Blocks.bookshelf.getDefaultState(), Blocks.bookshelf.getDefaultState(), false
                    );

                    if (this.isLargeRoom)
                    {
                        this.fillWithBlocks(
                            worldIn, structureBoundingBoxIn, 1, 6, index, 1, 9, index, Blocks.bookshelf.getDefaultState(), Blocks.bookshelf.getDefaultState(), false
                        );
                        this.fillWithBlocks(
                            worldIn, structureBoundingBoxIn, 12, 6, index, 12, 9, index, Blocks.bookshelf.getDefaultState(), Blocks.bookshelf.getDefaultState(), false
                        );
                    }
                }
            }

            for (int shelfRowZ = 3; shelfRowZ < 12; shelfRowZ += 2)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, shelfRowZ, 4, 3, shelfRowZ, Blocks.bookshelf.getDefaultState(), Blocks.bookshelf.getDefaultState(), false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, shelfRowZ, 7, 3, shelfRowZ, Blocks.bookshelf.getDefaultState(), Blocks.bookshelf.getDefaultState(), false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 1, shelfRowZ, 10, 3, shelfRowZ, Blocks.bookshelf.getDefaultState(), Blocks.bookshelf.getDefaultState(), false);
            }

            if (this.isLargeRoom)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 5, 1, 3, 5, 13, Blocks.planks.getDefaultState(), Blocks.planks.getDefaultState(), false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 5, 1, 12, 5, 13, Blocks.planks.getDefaultState(), Blocks.planks.getDefaultState(), false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 5, 1, 9, 5, 2, Blocks.planks.getDefaultState(), Blocks.planks.getDefaultState(), false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 5, 12, 9, 5, 13, Blocks.planks.getDefaultState(), Blocks.planks.getDefaultState(), false);
                this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 9, 5, 11, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 8, 5, 11, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 9, 5, 10, structureBoundingBoxIn);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 6, 2, 3, 6, 12, Blocks.oak_fence.getDefaultState(), Blocks.oak_fence.getDefaultState(), false);
                this.fillWithBlocks(
                    worldIn, structureBoundingBoxIn, 10, 6, 2, 10, 6, 10, Blocks.oak_fence.getDefaultState(), Blocks.oak_fence.getDefaultState(), false
                );
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 6, 2, 9, 6, 2, Blocks.oak_fence.getDefaultState(), Blocks.oak_fence.getDefaultState(), false);
                this.fillWithBlocks(
                    worldIn, structureBoundingBoxIn, 4, 6, 12, 8, 6, 12, Blocks.oak_fence.getDefaultState(), Blocks.oak_fence.getDefaultState(), false
                );
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), 9, 6, 11, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), 8, 6, 11, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), 9, 6, 10, structureBoundingBoxIn);
                int metadata = this.getMetadataWithOffset(Blocks.ladder, 3);
                this.setBlockState(worldIn, Blocks.ladder.getStateFromMeta(metadata), 10, 1, 13, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.ladder.getStateFromMeta(metadata), 10, 2, 13, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.ladder.getStateFromMeta(metadata), 10, 3, 13, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.ladder.getStateFromMeta(metadata), 10, 4, 13, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.ladder.getStateFromMeta(metadata), 10, 5, 13, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.ladder.getStateFromMeta(metadata), 10, 6, 13, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.ladder.getStateFromMeta(metadata), 10, 7, 13, structureBoundingBoxIn);
                int x = 7;
                int z = 7;
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x - 1, 9, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x, 9, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x - 1, 8, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x, 8, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x - 1, 7, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x, 7, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x - 2, 7, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x + 1, 7, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x - 1, 7, z - 1, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x - 1, 7, z + 1, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x, 7, z - 1, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.oak_fence.getDefaultState(), x, 7, z + 1, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.torch.getDefaultState(), x - 2, 8, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.torch.getDefaultState(), x + 1, 8, z, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.torch.getDefaultState(), x - 1, 8, z - 1, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.torch.getDefaultState(), x - 1, 8, z + 1, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.torch.getDefaultState(), x, 8, z - 1, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.torch.getDefaultState(), x, 8, z + 1, structureBoundingBoxIn);
            }

            this.generateChestContents(
                worldIn,
                structureBoundingBoxIn,
                randomIn,
                3,
                3,
                5,
                WeightedRandomChestContent.copyAndAppend(strongholdLibraryChestContents, Items.enchanted_book.getRandom(randomIn, 1, 5, 2)),
                1 + randomIn.nextInt(4)
            );

            if (this.isLargeRoom)
            {
                this.setBlockState(worldIn, Blocks.air.getDefaultState(), 12, 9, 1, structureBoundingBoxIn);
                this.generateChestContents(
                    worldIn,
                    structureBoundingBoxIn,
                    randomIn,
                    12,
                    8,
                    1,
                    WeightedRandomChestContent.copyAndAppend(strongholdLibraryChestContents, Items.enchanted_book.getRandom(randomIn, 1, 5, 2)),
                    1 + randomIn.nextInt(4)
                );
            }

            return true;
        }
    }

    static class PieceWeight
    {
        public Class<? extends StructureStrongholdPieces.Stronghold> pieceClass;
        public final int pieceWeight;
        public int instancesSpawned;
        public int instancesLimit;

        public PieceWeight(Class<? extends StructureStrongholdPieces.Stronghold> pieceClass, int pieceWeight, int instancesLimit)
        {
            this.pieceClass = pieceClass;
            this.pieceWeight = pieceWeight;
            this.instancesLimit = instancesLimit;
        }

        public boolean canSpawnMoreStructuresOfType(int componentType)
        {
            return this.instancesLimit == 0 || this.instancesSpawned < this.instancesLimit;
        }

        public boolean canSpawnMoreStructures()
        {
            return this.instancesLimit == 0 || this.instancesSpawned < this.instancesLimit;
        }
    }

    public static class PortalRoom extends StructureStrongholdPieces.Stronghold
    {
        private boolean hasSpawner;

        public PortalRoom()
        {
        }

        public PortalRoom(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.boundingBox = structureBoundingBox;
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            super.writeStructureToNBT(tagCompound);
            tagCompound.setBoolean("Mob", this.hasSpawner);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            super.readStructureFromNBT(tagCompound);
            this.hasSpawner = tagCompound.getBoolean("Mob");
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            if (componentIn != null)
            {
                ((StructureStrongholdPieces.Stairs2)componentIn).strongholdPortalRoom = this;
            }
        }

        public static StructureStrongholdPieces.PortalRoom createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(
                    structureMinX, structureMinY, structureMinZ, -4, -1, 0, 11, 8, 16, facing
                );
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.PortalRoom(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 10, 7, 15, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, StructureStrongholdPieces.Stronghold.Door.GRATES, 4, 1, 0);
            int minY = 6;
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 1, minY, 1, 1, minY, 14, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 9, minY, 1, 9, minY, 14, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 2, minY, 1, 8, minY, 2, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 2, minY, 14, 8, minY, 14, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 1, 1, 1, 2, 1, 4, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 8, 1, 1, 9, 1, 4, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 1, 1, 1, 3, Blocks.flowing_lava.getDefaultState(), Blocks.flowing_lava.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 1, 1, 9, 1, 3, Blocks.flowing_lava.getDefaultState(), Blocks.flowing_lava.getDefaultState(), false);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 3, 1, 8, 7, 1, 12, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 1, 9, 6, 1, 11, Blocks.flowing_lava.getDefaultState(), Blocks.flowing_lava.getDefaultState(), false);

            for (int index = 3; index < 14; index += 2)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, index, 0, 4, index, Blocks.iron_bars.getDefaultState(), Blocks.iron_bars.getDefaultState(), false);
                this.fillWithBlocks(
                    worldIn, structureBoundingBoxIn, 10, 3, index, 10, 4, index, Blocks.iron_bars.getDefaultState(), Blocks.iron_bars.getDefaultState(), false
                );
            }

            for (int backBarX = 2; backBarX < 9; backBarX += 2)
            {
                this.fillWithBlocks(
                    worldIn, structureBoundingBoxIn, backBarX, 3, 15, backBarX, 4, 15, Blocks.iron_bars.getDefaultState(), Blocks.iron_bars.getDefaultState(), false
                );
            }

            int metadata = this.getMetadataWithOffset(Blocks.stone_brick_stairs, 3);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 4, 1, 5, 6, 1, 7, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 4, 2, 6, 6, 2, 7, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 4, 3, 7, 6, 3, 7, false, randomIn, StructureStrongholdPieces.strongholdStones);

            for (int stairX = 4; stairX <= 6; stairX++)
            {
                this.setBlockState(worldIn, Blocks.stone_brick_stairs.getStateFromMeta(metadata), stairX, 1, 4, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stone_brick_stairs.getStateFromMeta(metadata), stairX, 2, 5, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stone_brick_stairs.getStateFromMeta(metadata), stairX, 3, 6, structureBoundingBoxIn);
            }

            int horizontalIndex = EnumFacing.NORTH.getHorizontalIndex();
            int southFacingIndex = EnumFacing.SOUTH.getHorizontalIndex();
            int eastFacingIndex = EnumFacing.EAST.getHorizontalIndex();
            int westFacingIndex = EnumFacing.WEST.getHorizontalIndex();

            if (this.coordBaseMode != null)
            {
                switch (this.coordBaseMode)
                {
                    case SOUTH:
                        horizontalIndex = EnumFacing.SOUTH.getHorizontalIndex();
                        southFacingIndex = EnumFacing.NORTH.getHorizontalIndex();
                        break;

                    case WEST:
                        horizontalIndex = EnumFacing.WEST.getHorizontalIndex();
                        southFacingIndex = EnumFacing.EAST.getHorizontalIndex();
                        eastFacingIndex = EnumFacing.SOUTH.getHorizontalIndex();
                        westFacingIndex = EnumFacing.NORTH.getHorizontalIndex();
                        break;

                    case EAST:
                        horizontalIndex = EnumFacing.EAST.getHorizontalIndex();
                        southFacingIndex = EnumFacing.WEST.getHorizontalIndex();
                        eastFacingIndex = EnumFacing.SOUTH.getHorizontalIndex();
                        westFacingIndex = EnumFacing.NORTH.getHorizontalIndex();
                }
            }

            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(horizontalIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                4,
                3,
                8,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(horizontalIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                5,
                3,
                8,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(horizontalIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                6,
                3,
                8,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(southFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                4,
                3,
                12,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(southFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                5,
                3,
                12,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(southFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                6,
                3,
                12,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(eastFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                3,
                3,
                9,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(eastFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                3,
                3,
                10,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(eastFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                3,
                3,
                11,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(westFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                7,
                3,
                9,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(westFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                7,
                3,
                10,
                structureBoundingBoxIn
            );
            this.setBlockState(
                worldIn,
                Blocks.end_portal_frame.getStateFromMeta(westFacingIndex).withProperty(BlockEndPortalFrame.EYE, randomIn.nextFloat() > 0.9F),
                7,
                3,
                11,
                structureBoundingBoxIn
            );

            if (!this.hasSpawner)
            {
                minY = this.getYWithOffset(3);
                BlockPos blockPos = new BlockPos(this.getXWithOffset(5, 6), minY, this.getZWithOffset(5, 6));

                if (structureBoundingBoxIn.isVecInside(blockPos))
                {
                    this.hasSpawner = true;
                    worldIn.setBlockState(blockPos, Blocks.mob_spawner.getDefaultState(), 2);
                    TileEntity tileEntity = worldIn.getTileEntity(blockPos);

                    if (tileEntity instanceof TileEntityMobSpawner)
                    {
                        ((TileEntityMobSpawner)tileEntity).getSpawnerBaseLogic().setEntityName("Silverfish");
                    }
                }
            }

            return true;
        }
    }

    public static class Prison extends StructureStrongholdPieces.Stronghold
    {
        public Prison()
        {
        }

        public Prison(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            this.getNextComponentNormal((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);
        }

        public static StructureStrongholdPieces.Prison createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -1, 0, 9, 5, 11, facing);
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.Prison(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 8, 4, 10, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 1, 1, 0);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 10, 3, 3, 10, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 4, 1, 1, 4, 3, 1, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 4, 1, 3, 4, 3, 3, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 4, 1, 7, 4, 3, 7, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 4, 1, 9, 4, 3, 9, false, randomIn, StructureStrongholdPieces.strongholdStones);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 1, 4, 4, 3, 6, Blocks.iron_bars.getDefaultState(), Blocks.iron_bars.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 5, 7, 3, 5, Blocks.iron_bars.getDefaultState(), Blocks.iron_bars.getDefaultState(), false);
            this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), 4, 3, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), 4, 3, 8, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.iron_door.getStateFromMeta(this.getMetadataWithOffset(Blocks.iron_door, 3)), 4, 1, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.iron_door.getStateFromMeta(this.getMetadataWithOffset(Blocks.iron_door, 3) + 8), 4, 2, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.iron_door.getStateFromMeta(this.getMetadataWithOffset(Blocks.iron_door, 3)), 4, 1, 8, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.iron_door.getStateFromMeta(this.getMetadataWithOffset(Blocks.iron_door, 3) + 8), 4, 2, 8, structureBoundingBoxIn);
            return true;
        }
    }

    public static class RightTurn extends StructureStrongholdPieces.LeftTurn
    {
        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            if (this.coordBaseMode != EnumFacing.NORTH && this.coordBaseMode != EnumFacing.EAST)
            {
                this.getNextComponentX((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);
            }
            else
            {
                this.getNextComponentZ((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);
            }
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 4, 4, 4, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 1, 1, 0);

            if (this.coordBaseMode != EnumFacing.NORTH && this.coordBaseMode != EnumFacing.EAST)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 1, 0, 3, 3, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }
            else
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 1, 1, 4, 3, 3, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }

            return true;
        }
    }

    public static class RoomCrossing extends StructureStrongholdPieces.Stronghold
    {
        private static final List<WeightedRandomChestContent> strongholdRoomCrossingChestContents = Lists.newArrayList(
                new WeightedRandomChestContent(Items.iron_ingot, 0, 1, 5, 10),
                new WeightedRandomChestContent(Items.gold_ingot, 0, 1, 3, 5),
                new WeightedRandomChestContent(Items.redstone, 0, 4, 9, 5),
                new WeightedRandomChestContent(Items.coal, 0, 3, 8, 10),
                new WeightedRandomChestContent(Items.bread, 0, 1, 3, 15),
                new WeightedRandomChestContent(Items.apple, 0, 1, 3, 15),
                new WeightedRandomChestContent(Items.iron_pickaxe, 0, 1, 1, 1)
            );
        protected int roomType;

        public RoomCrossing()
        {
        }

        public RoomCrossing(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
            this.roomType = random.nextInt(5);
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            super.writeStructureToNBT(tagCompound);
            tagCompound.setInteger("Type", this.roomType);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            super.readStructureFromNBT(tagCompound);
            this.roomType = tagCompound.getInteger("Type");
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            this.getNextComponentNormal((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 4, 1);
            this.getNextComponentX((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 4);
            this.getNextComponentZ((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 4);
        }

        public static StructureStrongholdPieces.RoomCrossing createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(
                    structureMinX, structureMinY, structureMinZ, -4, -1, 0, 11, 7, 11, facing
                );
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.RoomCrossing(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 10, 6, 10, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 4, 1, 0);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 1, 10, 6, 3, 10, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 4, 0, 3, 6, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 1, 4, 10, 3, 6, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);

            switch (this.roomType)
            {
                case 0:
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 5, 1, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 5, 2, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 5, 3, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.torch.getDefaultState(), 4, 3, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.torch.getDefaultState(), 6, 3, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.torch.getDefaultState(), 5, 3, 4, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.torch.getDefaultState(), 5, 3, 6, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stone_slab.getDefaultState(), 4, 1, 4, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stone_slab.getDefaultState(), 4, 1, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stone_slab.getDefaultState(), 4, 1, 6, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stone_slab.getDefaultState(), 6, 1, 4, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stone_slab.getDefaultState(), 6, 1, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stone_slab.getDefaultState(), 6, 1, 6, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stone_slab.getDefaultState(), 5, 1, 4, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stone_slab.getDefaultState(), 5, 1, 6, structureBoundingBoxIn);
                    break;

                case 1:
                    for (int index = 0; index < 5; index++)
                    {
                        this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3, 1, 3 + index, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 7, 1, 3 + index, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3 + index, 1, 3, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3 + index, 1, 7, structureBoundingBoxIn);
                    }

                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 5, 1, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 5, 2, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 5, 3, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.flowing_water.getDefaultState(), 5, 4, 5, structureBoundingBoxIn);
                    break;

                case 2:
                    for (int sideWallZ = 1; sideWallZ <= 9; sideWallZ++)
                    {
                        this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 1, 3, sideWallZ, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 9, 3, sideWallZ, structureBoundingBoxIn);
                    }

                    for (int sideWallX = 1; sideWallX <= 9; sideWallX++)
                    {
                        this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), sideWallX, 3, 1, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), sideWallX, 3, 9, structureBoundingBoxIn);
                    }

                    this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 5, 1, 4, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 5, 1, 6, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 5, 3, 4, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 5, 3, 6, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 4, 1, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 6, 1, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 4, 3, 5, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 6, 3, 5, structureBoundingBoxIn);

                    for (int pillarY = 1; pillarY <= 3; pillarY++)
                    {
                        this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 4, pillarY, 4, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 6, pillarY, 4, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 4, pillarY, 6, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.cobblestone.getDefaultState(), 6, pillarY, 6, structureBoundingBoxIn);
                    }

                    this.setBlockState(worldIn, Blocks.torch.getDefaultState(), 5, 3, 5, structureBoundingBoxIn);

                    for (int loftZ = 2; loftZ <= 8; loftZ++)
                    {
                        this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 2, 3, loftZ, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 3, 3, loftZ, structureBoundingBoxIn);

                        if (loftZ <= 3 || loftZ >= 7)
                        {
                            this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 4, 3, loftZ, structureBoundingBoxIn);
                            this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 5, 3, loftZ, structureBoundingBoxIn);
                            this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 6, 3, loftZ, structureBoundingBoxIn);
                        }

                        this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 7, 3, loftZ, structureBoundingBoxIn);
                        this.setBlockState(worldIn, Blocks.planks.getDefaultState(), 8, 3, loftZ, structureBoundingBoxIn);
                    }

                    this.setBlockState(
                        worldIn,
                        Blocks.ladder.getStateFromMeta(this.getMetadataWithOffset(Blocks.ladder, EnumFacing.WEST.getIndex())),
                        9,
                        1,
                        3,
                        structureBoundingBoxIn
                    );
                    this.setBlockState(
                        worldIn,
                        Blocks.ladder.getStateFromMeta(this.getMetadataWithOffset(Blocks.ladder, EnumFacing.WEST.getIndex())),
                        9,
                        2,
                        3,
                        structureBoundingBoxIn
                    );
                    this.setBlockState(
                        worldIn,
                        Blocks.ladder.getStateFromMeta(this.getMetadataWithOffset(Blocks.ladder, EnumFacing.WEST.getIndex())),
                        9,
                        3,
                        3,
                        structureBoundingBoxIn
                    );
                    this.generateChestContents(
                        worldIn,
                        structureBoundingBoxIn,
                        randomIn,
                        3,
                        4,
                        8,
                        WeightedRandomChestContent.copyAndAppend(strongholdRoomCrossingChestContents, Items.enchanted_book.getRandom(randomIn)),
                        1 + randomIn.nextInt(4)
                    );
            }

            return true;
        }
    }

    public static class Stairs extends StructureStrongholdPieces.Stronghold
    {
        private boolean source;

        public Stairs()
        {
        }

        public Stairs(int componentType, Random random, int xMin, int zMin)
        {
            super(componentType);
            this.source = true;
            this.coordBaseMode = EnumFacing.Plane.HORIZONTAL.random(random);
            this.entryDoor = StructureStrongholdPieces.Stronghold.Door.OPENING;

            switch (this.coordBaseMode)
            {
                case NORTH:
                case SOUTH:
                    this.boundingBox = new StructureBoundingBox(xMin, 64, zMin, xMin + 5 - 1, 74, zMin + 5 - 1);
                    break;

                default:
                    this.boundingBox = new StructureBoundingBox(xMin, 64, zMin, xMin + 5 - 1, 74, zMin + 5 - 1);
            }
        }

        public Stairs(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.source = false;
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            super.writeStructureToNBT(tagCompound);
            tagCompound.setBoolean("Source", this.source);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            super.readStructureFromNBT(tagCompound);
            this.source = tagCompound.getBoolean("Source");
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            if (this.source)
            {
                StructureStrongholdPieces.strongComponentType = StructureStrongholdPieces.Crossing.class;
            }

            this.getNextComponentNormal((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);
        }

        public static StructureStrongholdPieces.Stairs createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -7, 0, 5, 11, 5, facing);
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.Stairs(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 4, 10, 4, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 1, 7, 0);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, StructureStrongholdPieces.Stronghold.Door.OPENING, 1, 1, 4);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 2, 6, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 1, 5, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.STONE.getMetadata()), 1, 6, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 1, 5, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 1, 4, 3, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.STONE.getMetadata()), 1, 5, 3, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 2, 4, 3, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3, 3, 3, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.STONE.getMetadata()), 3, 4, 3, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3, 3, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3, 2, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.STONE.getMetadata()), 3, 3, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 2, 2, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 1, 1, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.STONE.getMetadata()), 1, 2, 1, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 1, 1, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, Blocks.stone_slab.getStateFromMeta(BlockStoneSlab.EnumType.STONE.getMetadata()), 1, 1, 3, structureBoundingBoxIn);
            return true;
        }
    }

    public static class Stairs2 extends StructureStrongholdPieces.Stairs
    {
        public StructureStrongholdPieces.PieceWeight strongholdPieceWeight;
        public StructureStrongholdPieces.PortalRoom strongholdPortalRoom;
        public List<StructureComponent> pendingChildren = Lists.newArrayList();

        public Stairs2()
        {
        }

        public Stairs2(int componentType, Random random, int xMin, int zMin)
        {
            super(0, random, xMin, zMin);
        }

        @Override
        public BlockPos getBoundingBoxCenter()
        {
            return this.strongholdPortalRoom != null ? this.strongholdPortalRoom.getBoundingBoxCenter() : super.getBoundingBoxCenter();
        }
    }

    public static class StairsStraight extends StructureStrongholdPieces.Stronghold
    {
        public StairsStraight()
        {
        }

        public StairsStraight(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            this.getNextComponentNormal((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);
        }

        public static StructureStrongholdPieces.StairsStraight createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -7, 0, 5, 11, 8, facing);
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.StairsStraight(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 4, 10, 7, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 1, 7, 0);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, StructureStrongholdPieces.Stronghold.Door.OPENING, 1, 1, 7);
            int metadata = this.getMetadataWithOffset(Blocks.stone_stairs, 2);

            for (int index = 0; index < 6; index++)
            {
                this.setBlockState(worldIn, Blocks.stone_stairs.getStateFromMeta(metadata), 1, 6 - index, 1 + index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stone_stairs.getStateFromMeta(metadata), 2, 6 - index, 1 + index, structureBoundingBoxIn);
                this.setBlockState(worldIn, Blocks.stone_stairs.getStateFromMeta(metadata), 3, 6 - index, 1 + index, structureBoundingBoxIn);

                if (index < 5)
                {
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 1, 5 - index, 1 + index, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 2, 5 - index, 1 + index, structureBoundingBoxIn);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), 3, 5 - index, 1 + index, structureBoundingBoxIn);
                }
            }

            return true;
        }
    }

    static class Stones extends StructureComponent.BlockSelector
    {
        private Stones()
        {
        }

        @Override
        public void selectBlocks(Random rand, int x, int y, int z, boolean wall)
        {
            if (wall)
            {
                float stoneRoll = rand.nextFloat();

                if (stoneRoll < 0.2F)
                {
                    this.blockstate = Blocks.stonebrick.getStateFromMeta(BlockStoneBrick.CRACKED_META);
                }
                else if (stoneRoll < 0.5F)
                {
                    this.blockstate = Blocks.stonebrick.getStateFromMeta(BlockStoneBrick.MOSSY_META);
                }
                else if (stoneRoll < 0.55F)
                {
                    this.blockstate = Blocks.monster_egg.getStateFromMeta(BlockSilverfish.EnumType.STONEBRICK.getMetadata());
                }
                else
                {
                    this.blockstate = Blocks.stonebrick.getDefaultState();
                }
            }
            else
            {
                this.blockstate = Blocks.air.getDefaultState();
            }
        }
    }

    public static class Straight extends StructureStrongholdPieces.Stronghold
    {
        private boolean expandsX;
        private boolean expandsZ;

        public Straight()
        {
        }

        public Straight(int componentType, Random random, StructureBoundingBox structureBoundingBox, EnumFacing facing)
        {
            super(componentType);
            this.coordBaseMode = facing;
            this.entryDoor = this.getRandomDoor(random);
            this.boundingBox = structureBoundingBox;
            this.expandsX = random.nextInt(2) == 0;
            this.expandsZ = random.nextInt(2) == 0;
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            super.writeStructureToNBT(tagCompound);
            tagCompound.setBoolean("Left", this.expandsX);
            tagCompound.setBoolean("Right", this.expandsZ);
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            super.readStructureFromNBT(tagCompound);
            this.expandsX = tagCompound.getBoolean("Left");
            this.expandsZ = tagCompound.getBoolean("Right");
        }

        @Override
        public void buildComponent(StructureComponent componentIn, List<StructureComponent> listIn, Random rand)
        {
            this.getNextComponentNormal((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 1);

            if (this.expandsX)
            {
                this.getNextComponentX((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 2);
            }

            if (this.expandsZ)
            {
                this.getNextComponentZ((StructureStrongholdPieces.Stairs2)componentIn, listIn, rand, 1, 2);
            }
        }

        public static StructureStrongholdPieces.Straight createPiece(
            List<StructureComponent> list, Random random, int structureMinX, int structureMinY, int structureMinZ, EnumFacing facing, int componentType
        )
        {
            StructureBoundingBox componentToAddBoundingBox = StructureBoundingBox.getComponentToAddBoundingBox(structureMinX, structureMinY, structureMinZ, -1, -1, 0, 5, 5, 7, facing);
            return canStrongholdGoDeeper(componentToAddBoundingBox) && StructureComponent.findIntersecting(list, componentToAddBoundingBox) == null
                   ? new StructureStrongholdPieces.Straight(componentType, random, componentToAddBoundingBox, facing)
                   : null;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.isLiquidInStructureBoundingBox(worldIn, structureBoundingBoxIn))
            {
                return false;
            }

            this.fillWithRandomizedBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 4, 4, 6, true, randomIn, StructureStrongholdPieces.strongholdStones);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, this.entryDoor, 1, 1, 0);
            this.placeDoor(worldIn, randomIn, structureBoundingBoxIn, StructureStrongholdPieces.Stronghold.Door.OPENING, 1, 1, 6);
            this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.1F, 1, 2, 1, Blocks.torch.getDefaultState());
            this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.1F, 3, 2, 1, Blocks.torch.getDefaultState());
            this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.1F, 1, 2, 5, Blocks.torch.getDefaultState());
            this.randomlyPlaceBlock(worldIn, structureBoundingBoxIn, randomIn, 0.1F, 3, 2, 5, Blocks.torch.getDefaultState());

            if (this.expandsX)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 2, 0, 3, 4, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }

            if (this.expandsZ)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 1, 2, 4, 3, 4, Blocks.air.getDefaultState(), Blocks.air.getDefaultState(), false);
            }

            return true;
        }
    }

    abstract static class Stronghold extends StructureComponent
    {
        protected StructureStrongholdPieces.Stronghold.Door entryDoor = StructureStrongholdPieces.Stronghold.Door.OPENING;

        public Stronghold()
        {
        }

        protected Stronghold(int type)
        {
            super(type);
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
            tagCompound.setString("EntryDoor", this.entryDoor.name());
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
            this.entryDoor = StructureStrongholdPieces.Stronghold.Door.valueOf(tagCompound.getString("EntryDoor"));
        }

        protected void placeDoor(
            World worldIn,
            Random random,
            StructureBoundingBox structureBoundingBox,
            StructureStrongholdPieces.Stronghold.Door door,
            int xMin,
            int yMin,
            int zMin
        )
        {
            switch (door)
            {
                case OPENING:
                default:
                    this.fillWithBlocks(
                        worldIn,
                        structureBoundingBox,
                        xMin,
                        yMin,
                        zMin,
                        xMin + 3 - 1,
                        yMin + 3 - 1,
                        zMin,
                        Blocks.air.getDefaultState(),
                        Blocks.air.getDefaultState(),
                        false
                    );
                    break;

                case WOOD_DOOR:
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin, yMin, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin, yMin + 1, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin + 1, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin + 2, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin + 2, yMin + 1, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin + 2, yMin, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.oak_door.getDefaultState(), xMin + 1, yMin, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.oak_door.getStateFromMeta(8), xMin + 1, yMin + 1, zMin, structureBoundingBox);
                    break;

                case GRATES:
                    this.setBlockState(worldIn, Blocks.air.getDefaultState(), xMin + 1, yMin, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.air.getDefaultState(), xMin + 1, yMin + 1, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), xMin, yMin, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), xMin, yMin + 1, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), xMin, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), xMin + 1, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), xMin + 2, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), xMin + 2, yMin + 1, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_bars.getDefaultState(), xMin + 2, yMin, zMin, structureBoundingBox);
                    break;

                case IRON_DOOR:
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin, yMin, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin, yMin + 1, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin + 1, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin + 2, yMin + 2, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin + 2, yMin + 1, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.stonebrick.getDefaultState(), xMin + 2, yMin, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_door.getDefaultState(), xMin + 1, yMin, zMin, structureBoundingBox);
                    this.setBlockState(worldIn, Blocks.iron_door.getStateFromMeta(8), xMin + 1, yMin + 1, zMin, structureBoundingBox);
                    this.setBlockState(
                        worldIn,
                        Blocks.stone_button.getStateFromMeta(this.getMetadataWithOffset(Blocks.stone_button, 4)),
                        xMin + 2,
                        yMin + 1,
                        zMin + 1,
                        structureBoundingBox
                    );
                    this.setBlockState(
                        worldIn,
                        Blocks.stone_button.getStateFromMeta(this.getMetadataWithOffset(Blocks.stone_button, 3)),
                        xMin + 2,
                        yMin + 1,
                        zMin - 1,
                        structureBoundingBox
                    );
            }
        }

        protected StructureStrongholdPieces.Stronghold.Door getRandomDoor(Random random)
        {
            int doorChoice = random.nextInt(5);

            switch (doorChoice)
            {
                case 0:
                case 1:
                default:
                    return StructureStrongholdPieces.Stronghold.Door.OPENING;

                case 2:
                    return StructureStrongholdPieces.Stronghold.Door.WOOD_DOOR;

                case 3:
                    return StructureStrongholdPieces.Stronghold.Door.GRATES;

                case 4:
                    return StructureStrongholdPieces.Stronghold.Door.IRON_DOOR;
            }
        }

        protected StructureComponent getNextComponentNormal(
            StructureStrongholdPieces.Stairs2 startPiece, List<StructureComponent> list, Random random, int horizontalOffset, int verticalOffset
        )
        {
            if (this.coordBaseMode != null)
            {
                switch (this.coordBaseMode)
                {
                    case NORTH:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX + horizontalOffset,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ - 1,
                                   this.coordBaseMode,
                                   this.getComponentType()
                               );

                    case SOUTH:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX + horizontalOffset,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.maxZ + 1,
                                   this.coordBaseMode,
                                   this.getComponentType()
                               );

                    case WEST:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX - 1,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ + horizontalOffset,
                                   this.coordBaseMode,
                                   this.getComponentType()
                               );

                    case EAST:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.maxX + 1,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ + horizontalOffset,
                                   this.coordBaseMode,
                                   this.getComponentType()
                               );
                }
            }

            return null;
        }

        protected StructureComponent getNextComponentX(
            StructureStrongholdPieces.Stairs2 startPiece, List<StructureComponent> list, Random random, int verticalOffset, int horizontalOffset
        )
        {
            if (this.coordBaseMode != null)
            {
                switch (this.coordBaseMode)
                {
                    case NORTH:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX - 1,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ + horizontalOffset,
                                   EnumFacing.WEST,
                                   this.getComponentType()
                               );

                    case SOUTH:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX - 1,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ + horizontalOffset,
                                   EnumFacing.WEST,
                                   this.getComponentType()
                               );

                    case WEST:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX + horizontalOffset,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ - 1,
                                   EnumFacing.NORTH,
                                   this.getComponentType()
                               );

                    case EAST:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX + horizontalOffset,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ - 1,
                                   EnumFacing.NORTH,
                                   this.getComponentType()
                               );
                }
            }

            return null;
        }

        protected StructureComponent getNextComponentZ(
            StructureStrongholdPieces.Stairs2 startPiece, List<StructureComponent> list, Random random, int verticalOffset, int horizontalOffset
        )
        {
            if (this.coordBaseMode != null)
            {
                switch (this.coordBaseMode)
                {
                    case NORTH:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.maxX + 1,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ + horizontalOffset,
                                   EnumFacing.EAST,
                                   this.getComponentType()
                               );

                    case SOUTH:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.maxX + 1,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.minZ + horizontalOffset,
                                   EnumFacing.EAST,
                                   this.getComponentType()
                               );

                    case WEST:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX + horizontalOffset,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.maxZ + 1,
                                   EnumFacing.SOUTH,
                                   this.getComponentType()
                               );

                    case EAST:
                        return StructureStrongholdPieces.generateAndAddPiece(
                                   startPiece,
                                   list,
                                   random,
                                   this.boundingBox.minX + horizontalOffset,
                                   this.boundingBox.minY + verticalOffset,
                                   this.boundingBox.maxZ + 1,
                                   EnumFacing.SOUTH,
                                   this.getComponentType()
                               );
                }
            }

            return null;
        }

        protected static boolean canStrongholdGoDeeper(StructureBoundingBox structureBoundingBox)
        {
            return structureBoundingBox != null && structureBoundingBox.minY > 10;
        }

        public enum Door
        {
            OPENING,
            WOOD_DOOR,
            GRATES,
            IRON_DOOR;
        }
    }
}
