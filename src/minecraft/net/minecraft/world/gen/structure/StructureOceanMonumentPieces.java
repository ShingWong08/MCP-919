package net.minecraft.world.gen.structure;

import com.google.common.collect.Lists;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockPrismarine;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

public class StructureOceanMonumentPieces
{
    public static void registerOceanMonumentPieces()
    {
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.MonumentBuilding.class, "OMB");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.MonumentCoreRoom.class, "OMCR");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.DoubleXRoom.class, "OMDXR");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.DoubleXYRoom.class, "OMDXYR");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.DoubleYRoom.class, "OMDYR");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.DoubleYZRoom.class, "OMDYZR");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.DoubleZRoom.class, "OMDZR");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.EntryRoom.class, "OMEntry");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.Penthouse.class, "OMPenthouse");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.SimpleRoom.class, "OMSimple");
        MapGenStructureIO.registerStructureComponent(StructureOceanMonumentPieces.SimpleTopRoom.class, "OMSimpleT");
    }

    public static class DoubleXRoom extends StructureOceanMonumentPieces.Piece
    {
        public DoubleXRoom()
        {
        }

        public DoubleXRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random)
        {
            super(1, facing, roomDefinition, 2, 1, 1);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = this.roomDefinition.connections[EnumFacing.EAST
                .getIndex()];
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition1 = this.roomDefinition;

            if (this.roomDefinition.index / 25 > 0)
            {
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 8, 0, structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.DOWN.getIndex()]);
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 0, structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.DOWN.getIndex()]);
            }

            if (structureoceanmonumentpieces$roomdefinition1.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 4, 1, 7, 4, 6, ROUGH_PRISMARINE);
            }

            if (structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 8, 4, 1, 14, 4, 6, ROUGH_PRISMARINE);
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 0, 0, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 15, 3, 0, 15, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 0, 15, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 7, 14, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 0, 0, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 15, 2, 0, 15, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 0, 15, 2, 0, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 7, 14, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 0, 0, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 15, 1, 0, 15, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 0, 15, 1, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 7, 14, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 0, 10, 1, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 2, 0, 9, 2, 3, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 3, 0, 10, 3, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.setBlockState(worldIn, SEA_LANTERN, 6, 2, 3, structureBoundingBoxIn);
            this.setBlockState(worldIn, SEA_LANTERN, 9, 2, 3, structureBoundingBoxIn);

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 2, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 7, 4, 2, 7, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 1, 3, 0, 2, 4, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 11, 1, 0, 12, 2, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 11, 1, 7, 12, 2, 7, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 15, 1, 3, 15, 2, 4, false);
            }

            return true;
        }
    }

    public static class DoubleXYRoom extends StructureOceanMonumentPieces.Piece
    {
        public DoubleXYRoom()
        {
        }

        public DoubleXYRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random)
        {
            super(1, facing, roomDefinition, 2, 2, 1);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = this.roomDefinition.connections[EnumFacing.EAST
                .getIndex()];
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition1 = this.roomDefinition;
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition2 = structureoceanmonumentpieces$roomdefinition1.connections[EnumFacing.UP
                .getIndex()];
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition3 = structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.UP
                .getIndex()];

            if (this.roomDefinition.index / 25 > 0)
            {
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 8, 0, structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.DOWN.getIndex()]);
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 0, structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.DOWN.getIndex()]);
            }

            if (structureoceanmonumentpieces$roomdefinition2.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 8, 1, 7, 8, 6, ROUGH_PRISMARINE);
            }

            if (structureoceanmonumentpieces$roomdefinition3.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 8, 8, 1, 14, 8, 6, ROUGH_PRISMARINE);
            }

            for (int index = 1; index <= 7; index++)
            {
                IBlockState blockState = BRICKS_PRISMARINE;

                if (index == 2 || index == 6)
                {
                    blockState = ROUGH_PRISMARINE;
                }

                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, index, 0, 0, index, 7, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 15, index, 0, 15, index, 7, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, index, 0, 15, index, 0, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, index, 7, 14, index, 7, blockState, blockState, false);
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 1, 3, 2, 7, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 2, 4, 7, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 5, 4, 7, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 13, 1, 3, 13, 7, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 11, 1, 2, 12, 7, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 11, 1, 5, 12, 7, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 3, 5, 3, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 1, 3, 10, 3, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 7, 2, 10, 7, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 5, 2, 5, 7, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 5, 2, 10, 7, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 5, 5, 5, 7, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 5, 5, 10, 7, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 6, 6, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 9, 6, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 6, 6, 5, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 9, 6, 5, structureBoundingBoxIn);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 4, 3, 6, 4, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 4, 3, 10, 4, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.setBlockState(worldIn, SEA_LANTERN, 5, 4, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, SEA_LANTERN, 5, 4, 5, structureBoundingBoxIn);
            this.setBlockState(worldIn, SEA_LANTERN, 10, 4, 2, structureBoundingBoxIn);
            this.setBlockState(worldIn, SEA_LANTERN, 10, 4, 5, structureBoundingBoxIn);

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 2, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 7, 4, 2, 7, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 1, 3, 0, 2, 4, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 11, 1, 0, 12, 2, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 11, 1, 7, 12, 2, 7, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 15, 1, 3, 15, 2, 4, false);
            }

            if (structureoceanmonumentpieces$roomdefinition2.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 5, 0, 4, 6, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition2.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 5, 7, 4, 6, 7, false);
            }

            if (structureoceanmonumentpieces$roomdefinition2.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 5, 3, 0, 6, 4, false);
            }

            if (structureoceanmonumentpieces$roomdefinition3.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 11, 5, 0, 12, 6, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition3.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 11, 5, 7, 12, 6, 7, false);
            }

            if (structureoceanmonumentpieces$roomdefinition3.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 15, 5, 3, 15, 6, 4, false);
            }

            return true;
        }
    }

    public static class DoubleYRoom extends StructureOceanMonumentPieces.Piece
    {
        public DoubleYRoom()
        {
        }

        public DoubleYRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random)
        {
            super(1, facing, roomDefinition, 1, 2, 1);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.roomDefinition.index / 25 > 0)
            {
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 0, this.roomDefinition.hasOpening[EnumFacing.DOWN.getIndex()]);
            }

            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = this.roomDefinition.connections[EnumFacing.UP
                .getIndex()];

            if (structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 8, 1, 6, 8, 6, ROUGH_PRISMARINE);
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 4, 0, 0, 4, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 4, 0, 7, 4, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 4, 0, 6, 4, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 4, 7, 6, 4, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 4, 1, 2, 4, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 4, 2, 1, 4, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 4, 1, 5, 4, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 4, 2, 6, 4, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 4, 5, 2, 4, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 4, 5, 1, 4, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 4, 5, 5, 4, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 4, 5, 6, 4, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition1 = this.roomDefinition;

            for (int index = 1; index <= 5; index += 4)
            {
                int zMin = 0;

                if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.SOUTH.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, index, zMin, 2, index + 2, zMin, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, index, zMin, 5, index + 2, zMin, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, index + 2, zMin, 4, index + 2, zMin, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, index, zMin, 7, index + 2, zMin, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, index + 1, zMin, 7, index + 1, zMin, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                }

                int northWallZ = 7;

                if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.NORTH.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, index, northWallZ, 2, index + 2, northWallZ, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, index, northWallZ, 5, index + 2, northWallZ, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, index + 2, northWallZ, 4, index + 2, northWallZ, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, index, northWallZ, 7, index + 2, northWallZ, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, index + 1, northWallZ, 7, index + 1, northWallZ, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                }

                int xMin = 0;

                if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.WEST.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, index, 2, xMin, index + 2, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, index, 5, xMin, index + 2, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, index + 2, 3, xMin, index + 2, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, index, 0, xMin, index + 2, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, index + 1, 0, xMin, index + 1, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                }

                int eastWallX = 7;

                if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.EAST.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, eastWallX, index, 2, eastWallX, index + 2, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, eastWallX, index, 5, eastWallX, index + 2, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, eastWallX, index + 2, 3, eastWallX, index + 2, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, eastWallX, index, 0, eastWallX, index + 2, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, eastWallX, index + 1, 0, eastWallX, index + 1, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                }

                structureoceanmonumentpieces$roomdefinition1 = structureoceanmonumentpieces$roomdefinition;
            }

            return true;
        }
    }

    public static class DoubleYZRoom extends StructureOceanMonumentPieces.Piece
    {
        public DoubleYZRoom()
        {
        }

        public DoubleYZRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random)
        {
            super(1, facing, roomDefinition, 1, 2, 2);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = this.roomDefinition.connections[EnumFacing.NORTH
                .getIndex()];
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition1 = this.roomDefinition;
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition2 = structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.UP
                .getIndex()];
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition3 = structureoceanmonumentpieces$roomdefinition1.connections[EnumFacing.UP
                .getIndex()];

            if (this.roomDefinition.index / 25 > 0)
            {
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 8, structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.DOWN.getIndex()]);
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 0, structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.DOWN.getIndex()]);
            }

            if (structureoceanmonumentpieces$roomdefinition3.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 8, 1, 6, 8, 7, ROUGH_PRISMARINE);
            }

            if (structureoceanmonumentpieces$roomdefinition2.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 8, 8, 6, 8, 14, ROUGH_PRISMARINE);
            }

            for (int index = 1; index <= 7; index++)
            {
                IBlockState blockState = BRICKS_PRISMARINE;

                if (index == 2 || index == 6)
                {
                    blockState = ROUGH_PRISMARINE;
                }

                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, index, 0, 0, index, 15, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, index, 0, 7, index, 15, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, index, 0, 6, index, 0, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, index, 15, 6, index, 15, blockState, blockState, false);
            }

            for (int pillarY = 1; pillarY <= 7; pillarY++)
            {
                IBlockState pillarBlock = DARK_PRISMARINE;

                if (pillarY == 2 || pillarY == 6)
                {
                    pillarBlock = SEA_LANTERN;
                }

                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, pillarY, 7, 4, pillarY, 8, pillarBlock, pillarBlock, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 2, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 7, 1, 3, 7, 2, 4, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 1, 3, 0, 2, 4, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 15, 4, 2, 15, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 1, 11, 0, 2, 12, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 7, 1, 11, 7, 2, 12, false);
            }

            if (structureoceanmonumentpieces$roomdefinition3.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 5, 0, 4, 6, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition3.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 7, 5, 3, 7, 6, 4, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 4, 2, 6, 4, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 2, 6, 3, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 5, 6, 3, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            }

            if (structureoceanmonumentpieces$roomdefinition3.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 5, 3, 0, 6, 4, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 4, 2, 2, 4, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 2, 1, 3, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 5, 1, 3, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            }

            if (structureoceanmonumentpieces$roomdefinition2.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 5, 15, 4, 6, 15, false);
            }

            if (structureoceanmonumentpieces$roomdefinition2.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 5, 11, 0, 6, 12, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 4, 10, 2, 4, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 10, 1, 3, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 13, 1, 3, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            }

            if (structureoceanmonumentpieces$roomdefinition2.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 7, 5, 11, 7, 6, 12, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 4, 10, 6, 4, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 10, 6, 3, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 13, 6, 3, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            }

            return true;
        }
    }

    public static class DoubleZRoom extends StructureOceanMonumentPieces.Piece
    {
        public DoubleZRoom()
        {
        }

        public DoubleZRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random)
        {
            super(1, facing, roomDefinition, 1, 1, 2);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = this.roomDefinition.connections[EnumFacing.NORTH
                .getIndex()];
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition1 = this.roomDefinition;

            if (this.roomDefinition.index / 25 > 0)
            {
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 8, structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.DOWN.getIndex()]);
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 0, structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.DOWN.getIndex()]);
            }

            if (structureoceanmonumentpieces$roomdefinition1.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 4, 1, 6, 4, 7, ROUGH_PRISMARINE);
            }

            if (structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 4, 8, 6, 4, 14, ROUGH_PRISMARINE);
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 0, 0, 3, 15, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 3, 0, 7, 3, 15, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 0, 7, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 15, 6, 3, 15, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 0, 0, 2, 15, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 2, 0, 7, 2, 15, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 0, 7, 2, 0, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 15, 6, 2, 15, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 0, 0, 1, 15, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 0, 7, 1, 15, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 0, 7, 1, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 15, 6, 1, 15, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 1, 1, 1, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 1, 6, 1, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 1, 1, 3, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 3, 1, 6, 3, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 13, 1, 1, 14, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 13, 6, 1, 14, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 13, 1, 3, 14, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 3, 13, 6, 3, 14, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 1, 6, 2, 3, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 6, 5, 3, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 1, 9, 2, 3, 9, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 9, 5, 3, 9, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 2, 6, 4, 2, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 2, 9, 4, 2, 9, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 2, 7, 2, 2, 8, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 2, 7, 5, 2, 8, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.setBlockState(worldIn, SEA_LANTERN, 2, 2, 5, structureBoundingBoxIn);
            this.setBlockState(worldIn, SEA_LANTERN, 5, 2, 5, structureBoundingBoxIn);
            this.setBlockState(worldIn, SEA_LANTERN, 2, 2, 10, structureBoundingBoxIn);
            this.setBlockState(worldIn, SEA_LANTERN, 5, 2, 10, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 2, 3, 5, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 5, 3, 5, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 2, 3, 10, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 5, 3, 10, structureBoundingBoxIn);

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 2, 0, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 7, 1, 3, 7, 2, 4, false);
            }

            if (structureoceanmonumentpieces$roomdefinition1.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 1, 3, 0, 2, 4, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 15, 4, 2, 15, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 1, 11, 0, 2, 12, false);
            }

            if (structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 7, 1, 11, 7, 2, 12, false);
            }

            return true;
        }
    }

    public static class EntryRoom extends StructureOceanMonumentPieces.Piece
    {
        public EntryRoom()
        {
        }

        public EntryRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition)
        {
            super(1, facing, roomDefinition, 1, 1, 1);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 0, 2, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 3, 0, 7, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 0, 1, 2, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 2, 0, 7, 2, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 0, 0, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 0, 7, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 7, 7, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 0, 2, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 0, 6, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);

            if (this.roomDefinition.hasOpening[EnumFacing.NORTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 7, 4, 2, 7, false);
            }

            if (this.roomDefinition.hasOpening[EnumFacing.WEST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 1, 3, 1, 2, 4, false);
            }

            if (this.roomDefinition.hasOpening[EnumFacing.EAST.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 6, 1, 3, 7, 2, 4, false);
            }

            return true;
        }
    }

    static class FitSimpleRoomHelper implements StructureOceanMonumentPieces.MonumentRoomFitHelper
    {
        private FitSimpleRoomHelper()
        {
        }

        @Override
        public boolean fits(StructureOceanMonumentPieces.RoomDefinition definition)
        {
            return true;
        }

        @Override
        public StructureOceanMonumentPieces.Piece create(
            EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random
        )
        {
            roomDefinition.claimed = true;
            return new StructureOceanMonumentPieces.SimpleRoom(facing, roomDefinition, random);
        }
    }

    static class FitSimpleRoomTopHelper implements StructureOceanMonumentPieces.MonumentRoomFitHelper
    {
        private FitSimpleRoomTopHelper()
        {
        }

        @Override
        public boolean fits(StructureOceanMonumentPieces.RoomDefinition definition)
        {
            return !definition.hasOpening[EnumFacing.WEST.getIndex()]
                   && !definition.hasOpening[EnumFacing.EAST.getIndex()]
                   && !definition.hasOpening[EnumFacing.NORTH.getIndex()]
                   && !definition.hasOpening[EnumFacing.SOUTH.getIndex()]
                   && !definition.hasOpening[EnumFacing.UP.getIndex()];
        }

        @Override
        public StructureOceanMonumentPieces.Piece create(
            EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random
        )
        {
            roomDefinition.claimed = true;
            return new StructureOceanMonumentPieces.SimpleTopRoom(facing, roomDefinition, random);
        }
    }

    public static class MonumentBuilding extends StructureOceanMonumentPieces.Piece
    {
        private StructureOceanMonumentPieces.RoomDefinition sourceRoom;
        private StructureOceanMonumentPieces.RoomDefinition coreRoom;
        private List<StructureOceanMonumentPieces.Piece> childPieces = Lists.newArrayList();

        public MonumentBuilding()
        {
        }

        public MonumentBuilding(Random random, int xMin, int zMin, EnumFacing facing)
        {
            super(0);
            this.coordBaseMode = facing;

            switch (this.coordBaseMode)
            {
                case NORTH:
                case SOUTH:
                    this.boundingBox = new StructureBoundingBox(xMin, 39, zMin, xMin + 58 - 1, 61, zMin + 58 - 1);
                    break;

                default:
                    this.boundingBox = new StructureBoundingBox(xMin, 39, zMin, xMin + 58 - 1, 61, zMin + 58 - 1);
            }

            List<StructureOceanMonumentPieces.RoomDefinition> list = this.generateRoomGraph(random);
            this.sourceRoom.claimed = true;
            this.childPieces.add(new StructureOceanMonumentPieces.EntryRoom(this.coordBaseMode, this.sourceRoom));
            this.childPieces.add(new StructureOceanMonumentPieces.MonumentCoreRoom(this.coordBaseMode, this.coreRoom, random));
            List<StructureOceanMonumentPieces.MonumentRoomFitHelper> roomFitHelpers = Lists.newArrayList();
            roomFitHelpers.add(new StructureOceanMonumentPieces.XYDoubleRoomFitHelper());
            roomFitHelpers.add(new StructureOceanMonumentPieces.YZDoubleRoomFitHelper());
            roomFitHelpers.add(new StructureOceanMonumentPieces.ZDoubleRoomFitHelper());
            roomFitHelpers.add(new StructureOceanMonumentPieces.XDoubleRoomFitHelper());
            roomFitHelpers.add(new StructureOceanMonumentPieces.YDoubleRoomFitHelper());
            roomFitHelpers.add(new StructureOceanMonumentPieces.FitSimpleRoomTopHelper());
            roomFitHelpers.add(new StructureOceanMonumentPieces.FitSimpleRoomHelper());

            for (StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition : list)
            {
                if (!structureoceanmonumentpieces$roomdefinition.claimed && !structureoceanmonumentpieces$roomdefinition.isSpecial())
                {
                    for (StructureOceanMonumentPieces.MonumentRoomFitHelper structureoceanmonumentpieces$monumentroomfithelper : roomFitHelpers)
                    {
                        if (structureoceanmonumentpieces$monumentroomfithelper.fits(structureoceanmonumentpieces$roomdefinition))
                        {
                            this.childPieces
                            .add(
                                structureoceanmonumentpieces$monumentroomfithelper.create(
                                    this.coordBaseMode, structureoceanmonumentpieces$roomdefinition, random
                                )
                            );
                            break;
                        }
                    }
                }
            }

            int minY = this.boundingBox.minY;
            int x = this.getXWithOffset(9, 22);
            int z = this.getZWithOffset(9, 22);

            for (StructureOceanMonumentPieces.Piece structureoceanmonumentpieces$piece : this.childPieces)
            {
                structureoceanmonumentpieces$piece.getBoundingBox().offset(x, minY, z);
            }

            StructureBoundingBox structureBoundingBox = StructureBoundingBox.createProper(
                    this.getXWithOffset(1, 1), this.getYWithOffset(1), this.getZWithOffset(1, 1), this.getXWithOffset(23, 21), this.getYWithOffset(8), this.getZWithOffset(23, 21)
                );
            StructureBoundingBox rightWingBox = StructureBoundingBox.createProper(
                    this.getXWithOffset(34, 1),
                    this.getYWithOffset(1),
                    this.getZWithOffset(34, 1),
                    this.getXWithOffset(56, 21),
                    this.getYWithOffset(8),
                    this.getZWithOffset(56, 21)
                );
            StructureBoundingBox penthouseBox = StructureBoundingBox.createProper(
                    this.getXWithOffset(22, 22),
                    this.getYWithOffset(13),
                    this.getZWithOffset(22, 22),
                    this.getXWithOffset(35, 35),
                    this.getYWithOffset(17),
                    this.getZWithOffset(35, 35)
                );
            int wingDesignSeed = random.nextInt();
            this.childPieces.add(new StructureOceanMonumentPieces.WingRoom(this.coordBaseMode, structureBoundingBox, wingDesignSeed++));
            this.childPieces.add(new StructureOceanMonumentPieces.WingRoom(this.coordBaseMode, rightWingBox, wingDesignSeed++));
            this.childPieces.add(new StructureOceanMonumentPieces.Penthouse(this.coordBaseMode, penthouseBox));
        }

        private List<StructureOceanMonumentPieces.RoomDefinition> generateRoomGraph(Random random)
        {
            StructureOceanMonumentPieces.RoomDefinition[] astructureoceanmonumentpieces$roomdefinition = new StructureOceanMonumentPieces.RoomDefinition[75];

            for (int index = 0; index < 5; index++)
            {
                for (int bottomGridZ = 0; bottomGridZ < 4; bottomGridZ++)
                {
                    int bottomGridY = 0;
                    int roomIndex = getRoomIndex(index, bottomGridY, bottomGridZ);
                    astructureoceanmonumentpieces$roomdefinition[roomIndex] = new StructureOceanMonumentPieces.RoomDefinition(roomIndex);
                }
            }

            for (int middleGridX = 0; middleGridX < 5; middleGridX++)
            {
                for (int middleGridZ = 0; middleGridZ < 4; middleGridZ++)
                {
                    int middleGridY = 1;
                    int middleRoomIndex = getRoomIndex(middleGridX, middleGridY, middleGridZ);
                    astructureoceanmonumentpieces$roomdefinition[middleRoomIndex] = new StructureOceanMonumentPieces.RoomDefinition(middleRoomIndex);
                }
            }

            for (int topGridX = 1; topGridX < 4; topGridX++)
            {
                for (int topGridZ = 0; topGridZ < 2; topGridZ++)
                {
                    int topGridY = 2;
                    int topRoomIndex = getRoomIndex(topGridX, topGridY, topGridZ);
                    astructureoceanmonumentpieces$roomdefinition[topRoomIndex] = new StructureOceanMonumentPieces.RoomDefinition(topRoomIndex);
                }
            }

            this.sourceRoom = astructureoceanmonumentpieces$roomdefinition[GRIDROOM_SOURCE_INDEX];

            for (int gridX = 0; gridX < 5; gridX++)
            {
                for (int gridZ = 0; gridZ < 5; gridZ++)
                {
                    for (int gridY = 0; gridY < 3; gridY++)
                    {
                        int currentRoomIndex = getRoomIndex(gridX, gridY, gridZ);

                        if (astructureoceanmonumentpieces$roomdefinition[currentRoomIndex] != null)
                        {
                            for (EnumFacing facing : EnumFacing.values())
                            {
                                int neighborX = gridX + facing.getFrontOffsetX();
                                int neighborY = gridY + facing.getFrontOffsetY();
                                int neighborZ = gridZ + facing.getFrontOffsetZ();

                                if (neighborX >= 0 && neighborX < 5 && neighborZ >= 0 && neighborZ < 5 && neighborY >= 0 && neighborY < 3)
                                {
                                    int neighborRoomIndex = getRoomIndex(neighborX, neighborY, neighborZ);

                                    if (astructureoceanmonumentpieces$roomdefinition[neighborRoomIndex] != null)
                                    {
                                        if (neighborZ != gridZ)
                                        {
                                            astructureoceanmonumentpieces$roomdefinition[currentRoomIndex]
                                            .setConnection(facing.getOpposite(), astructureoceanmonumentpieces$roomdefinition[neighborRoomIndex]);
                                        }
                                        else
                                        {
                                            astructureoceanmonumentpieces$roomdefinition[currentRoomIndex].setConnection(facing, astructureoceanmonumentpieces$roomdefinition[neighborRoomIndex]);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition;
            astructureoceanmonumentpieces$roomdefinition[GRIDROOM_TOP_CONNECT_INDEX]
            .setConnection(EnumFacing.UP, structureoceanmonumentpieces$roomdefinition = new StructureOceanMonumentPieces.RoomDefinition(1003));
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition1;
            astructureoceanmonumentpieces$roomdefinition[GRIDROOM_LEFTWING_CONNECT_INDEX]
            .setConnection(EnumFacing.SOUTH, structureoceanmonumentpieces$roomdefinition1 = new StructureOceanMonumentPieces.RoomDefinition(1001));
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition2;
            astructureoceanmonumentpieces$roomdefinition[GRIDROOM_RIGHTWING_CONNECT_INDEX]
            .setConnection(EnumFacing.SOUTH, structureoceanmonumentpieces$roomdefinition2 = new StructureOceanMonumentPieces.RoomDefinition(1002));
            structureoceanmonumentpieces$roomdefinition.claimed = true;
            structureoceanmonumentpieces$roomdefinition1.claimed = true;
            structureoceanmonumentpieces$roomdefinition2.claimed = true;
            this.sourceRoom.isSource = true;
            this.coreRoom = astructureoceanmonumentpieces$roomdefinition[getRoomIndex(random.nextInt(4), 0, 2)];
            this.coreRoom.claimed = true;
            this.coreRoom.connections[EnumFacing.EAST.getIndex()].claimed = true;
            this.coreRoom.connections[EnumFacing.NORTH.getIndex()].claimed = true;
            this.coreRoom.connections[EnumFacing.EAST.getIndex()].connections[EnumFacing.NORTH.getIndex()].claimed = true;
            this.coreRoom.connections[EnumFacing.UP.getIndex()].claimed = true;
            this.coreRoom.connections[EnumFacing.EAST.getIndex()].connections[EnumFacing.UP.getIndex()].claimed = true;
            this.coreRoom.connections[EnumFacing.NORTH.getIndex()].connections[EnumFacing.UP.getIndex()].claimed = true;
            this.coreRoom.connections[EnumFacing.EAST.getIndex()].connections[EnumFacing.NORTH.getIndex()].connections[EnumFacing.UP
                    .getIndex()]
            .claimed = true;
            List<StructureOceanMonumentPieces.RoomDefinition> list = Lists.newArrayList();

            for (StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition4 : astructureoceanmonumentpieces$roomdefinition)
            {
                if (structureoceanmonumentpieces$roomdefinition4 != null)
                {
                    structureoceanmonumentpieces$roomdefinition4.updateOpenings();
                    list.add(structureoceanmonumentpieces$roomdefinition4);
                }
            }

            structureoceanmonumentpieces$roomdefinition.updateOpenings();
            Collections.shuffle(list, random);
            int nextScanIndex = 1;

            for (StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition3 : list)
            {
                int closedOpenings = 0;
                int attempts = 0;

                while (closedOpenings < 2 && attempts < 5)
                {
                    attempts++;
                    int facingIndex = random.nextInt(6);

                    if (structureoceanmonumentpieces$roomdefinition3.hasOpening[facingIndex])
                    {
                        int oppositeFacingIndex = EnumFacing.getFront(facingIndex).getOpposite().getIndex();
                        structureoceanmonumentpieces$roomdefinition3.hasOpening[facingIndex] = false;
                        structureoceanmonumentpieces$roomdefinition3.connections[facingIndex].hasOpening[oppositeFacingIndex] = false;

                        if (structureoceanmonumentpieces$roomdefinition3.findSource(nextScanIndex++)
                                && structureoceanmonumentpieces$roomdefinition3.connections[facingIndex].findSource(nextScanIndex++))
                        {
                            closedOpenings++;
                        }
                        else
                        {
                            structureoceanmonumentpieces$roomdefinition3.hasOpening[facingIndex] = true;
                            structureoceanmonumentpieces$roomdefinition3.connections[facingIndex].hasOpening[oppositeFacingIndex] = true;
                        }
                    }
                }
            }

            list.add(structureoceanmonumentpieces$roomdefinition);
            list.add(structureoceanmonumentpieces$roomdefinition1);
            list.add(structureoceanmonumentpieces$roomdefinition2);
            return list;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            int waterTopY = Math.max(worldIn.getSeaLevel(), 64) - this.boundingBox.minY;
            this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 0, 0, 58, waterTopY, 58, false);
            this.generateWing(false, 0, worldIn, randomIn, structureBoundingBoxIn);
            this.generateWing(true, 33, worldIn, randomIn, structureBoundingBoxIn);
            this.generateEntranceArchs(worldIn, randomIn, structureBoundingBoxIn);
            this.generateEntranceWall(worldIn, randomIn, structureBoundingBoxIn);
            this.generateRoofPiece(worldIn, randomIn, structureBoundingBoxIn);
            this.generateLowerWall(worldIn, randomIn, structureBoundingBoxIn);
            this.generateMiddleWall(worldIn, randomIn, structureBoundingBoxIn);
            this.generateUpperWall(worldIn, randomIn, structureBoundingBoxIn);

            for (int index = 0; index < 7; index++)
            {
                int pillarGridZ = 0;

                while (pillarGridZ < 7)
                {
                    if (pillarGridZ == 0 && index == 3)
                    {
                        pillarGridZ = 6;
                    }

                    int pillarX = index * 9;
                    int pillarZ = pillarGridZ * 9;

                    for (int pillarOffsetX = 0; pillarOffsetX < 4; pillarOffsetX++)
                    {
                        for (int pillarOffsetZ = 0; pillarOffsetZ < 4; pillarOffsetZ++)
                        {
                            this.setBlockState(worldIn, BRICKS_PRISMARINE, pillarX + pillarOffsetX, 0, pillarZ + pillarOffsetZ, structureBoundingBoxIn);
                            this.replaceAirAndLiquidDownwards(worldIn, BRICKS_PRISMARINE, pillarX + pillarOffsetX, -1, pillarZ + pillarOffsetZ, structureBoundingBoxIn);
                        }
                    }

                    if (index != 0 && index != 6)
                    {
                        pillarGridZ += 6;
                    }
                    else
                    {
                        pillarGridZ++;
                    }
                }
            }

            for (int outwardStep = 0; outwardStep < 5; outwardStep++)
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, -1 - outwardStep, 0 + outwardStep * 2, -1 - outwardStep, -1 - outwardStep, 23, 58 + outwardStep, false);
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 58 + outwardStep, 0 + outwardStep * 2, -1 - outwardStep, 58 + outwardStep, 23, 58 + outwardStep, false);
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0 - outwardStep, 0 + outwardStep * 2, -1 - outwardStep, 57 + outwardStep, 23, -1 - outwardStep, false);
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 0 - outwardStep, 0 + outwardStep * 2, 58 + outwardStep, 57 + outwardStep, 23, 58 + outwardStep, false);
            }

            for (StructureOceanMonumentPieces.Piece structureoceanmonumentpieces$piece : this.childPieces)
            {
                if (structureoceanmonumentpieces$piece.getBoundingBox().intersectsWith(structureBoundingBoxIn))
                {
                    structureoceanmonumentpieces$piece.addComponentParts(worldIn, randomIn, structureBoundingBoxIn);
                }
            }

            return true;
        }

        private void generateWing(boolean isRightWing, int wingOffsetX, World worldIn, Random random, StructureBoundingBox structureBoundingBox)
        {
            int wingWidth = 24;

            if (this.doesChunkIntersect(structureBoundingBox, wingOffsetX, 0, wingOffsetX + 23, 20))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, wingOffsetX + 0, 0, 0, wingOffsetX + 24, 0, 20, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, wingOffsetX + 0, 1, 0, wingOffsetX + 24, 10, 20, false);

                for (int index = 0; index < 4; index++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, wingOffsetX + index, index + 1, index, wingOffsetX + index, index + 1, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(
                        worldIn, structureBoundingBox, wingOffsetX + index + 7, index + 5, index + 7, wingOffsetX + index + 7, index + 5, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                    );
                    this.fillWithBlocks(
                        worldIn, structureBoundingBox, wingOffsetX + 17 - index, index + 5, index + 7, wingOffsetX + 17 - index, index + 5, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                    );
                    this.fillWithBlocks(
                        worldIn, structureBoundingBox, wingOffsetX + 24 - index, index + 1, index, wingOffsetX + 24 - index, index + 1, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                    );
                    this.fillWithBlocks(
                        worldIn, structureBoundingBox, wingOffsetX + index + 1, index + 1, index, wingOffsetX + 23 - index, index + 1, index, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                    );
                    this.fillWithBlocks(
                        worldIn, structureBoundingBox, wingOffsetX + index + 8, index + 5, index + 7, wingOffsetX + 16 - index, index + 5, index + 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                    );
                }

                this.fillWithBlocks(worldIn, structureBoundingBox, wingOffsetX + 4, 4, 4, wingOffsetX + 6, 4, 20, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, wingOffsetX + 7, 4, 4, wingOffsetX + 17, 4, 6, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, wingOffsetX + 18, 4, 4, wingOffsetX + 20, 4, 20, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, wingOffsetX + 11, 8, 11, wingOffsetX + 13, 8, 20, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.setBlockState(worldIn, DOT_DECO_DATA, wingOffsetX + 12, 9, 12, structureBoundingBox);
                this.setBlockState(worldIn, DOT_DECO_DATA, wingOffsetX + 12, 9, 15, structureBoundingBox);
                this.setBlockState(worldIn, DOT_DECO_DATA, wingOffsetX + 12, 9, 18, structureBoundingBox);
                int x = isRightWing ? wingOffsetX + 19 : wingOffsetX + 5;
                int innerDotX = isRightWing ? wingOffsetX + 5 : wingOffsetX + 19;

                for (int outerDotZ = 20; outerDotZ >= 5; outerDotZ -= 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, x, 5, outerDotZ, structureBoundingBox);
                }

                for (int innerDotZ = 19; innerDotZ >= 7; innerDotZ -= 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, innerDotX, 5, innerDotZ, structureBoundingBox);
                }

                for (int frontDotIndex = 0; frontDotIndex < 4; frontDotIndex++)
                {
                    int frontDotX = isRightWing ? wingOffsetX + (24 - (17 - frontDotIndex * 3)) : wingOffsetX + 17 - frontDotIndex * 3;
                    this.setBlockState(worldIn, DOT_DECO_DATA, frontDotX, 5, 5, structureBoundingBox);
                }

                this.setBlockState(worldIn, DOT_DECO_DATA, innerDotX, 5, 5, structureBoundingBox);
                this.fillWithBlocks(worldIn, structureBoundingBox, wingOffsetX + 11, 1, 12, wingOffsetX + 13, 7, 12, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, wingOffsetX + 12, 1, 11, wingOffsetX + 12, 7, 13, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            }
        }

        private void generateEntranceArchs(World worldIn, Random random, StructureBoundingBox structureBoundingBox)
        {
            if (this.doesChunkIntersect(structureBoundingBox, 22, 5, 35, 17))
            {
                this.generateWaterBox(worldIn, structureBoundingBox, 25, 0, 0, 32, 8, 20, false);

                for (int index = 0; index < 4; index++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, 24, 2, 5 + index * 4, 24, 4, 5 + index * 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBox, 22, 4, 5 + index * 4, 23, 4, 5 + index * 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.setBlockState(worldIn, BRICKS_PRISMARINE, 25, 5, 5 + index * 4, structureBoundingBox);
                    this.setBlockState(worldIn, BRICKS_PRISMARINE, 26, 6, 5 + index * 4, structureBoundingBox);
                    this.setBlockState(worldIn, SEA_LANTERN, 26, 5, 5 + index * 4, structureBoundingBox);
                    this.fillWithBlocks(worldIn, structureBoundingBox, 33, 2, 5 + index * 4, 33, 4, 5 + index * 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBox, 34, 4, 5 + index * 4, 35, 4, 5 + index * 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.setBlockState(worldIn, BRICKS_PRISMARINE, 32, 5, 5 + index * 4, structureBoundingBox);
                    this.setBlockState(worldIn, BRICKS_PRISMARINE, 31, 6, 5 + index * 4, structureBoundingBox);
                    this.setBlockState(worldIn, SEA_LANTERN, 31, 5, 5 + index * 4, structureBoundingBox);
                    this.fillWithBlocks(worldIn, structureBoundingBox, 27, 6, 5 + index * 4, 30, 6, 5 + index * 4, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                }
            }
        }

        private void generateEntranceWall(World worldIn, Random random, StructureBoundingBox structureBoundingBox)
        {
            if (this.doesChunkIntersect(structureBoundingBox, 15, 20, 42, 21))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 15, 0, 21, 42, 0, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 26, 1, 21, 31, 3, 21, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 21, 12, 21, 36, 12, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 17, 11, 21, 40, 11, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 16, 10, 21, 41, 10, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 15, 7, 21, 42, 9, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 16, 6, 21, 41, 6, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 17, 5, 21, 40, 5, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 21, 4, 21, 36, 4, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 22, 3, 21, 26, 3, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 31, 3, 21, 35, 3, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 23, 2, 21, 25, 2, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 32, 2, 21, 34, 2, 21, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 28, 4, 20, 29, 4, 21, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 27, 3, 21, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 30, 3, 21, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 26, 2, 21, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 31, 2, 21, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 25, 1, 21, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 32, 1, 21, structureBoundingBox);

                for (int index = 0; index < 7; index++)
                {
                    this.setBlockState(worldIn, DARK_PRISMARINE, 28 - index, 6 + index, 21, structureBoundingBox);
                    this.setBlockState(worldIn, DARK_PRISMARINE, 29 + index, 6 + index, 21, structureBoundingBox);
                }

                for (int innerDiagonalStep = 0; innerDiagonalStep < 4; innerDiagonalStep++)
                {
                    this.setBlockState(worldIn, DARK_PRISMARINE, 28 - innerDiagonalStep, 9 + innerDiagonalStep, 21, structureBoundingBox);
                    this.setBlockState(worldIn, DARK_PRISMARINE, 29 + innerDiagonalStep, 9 + innerDiagonalStep, 21, structureBoundingBox);
                }

                this.setBlockState(worldIn, DARK_PRISMARINE, 28, 12, 21, structureBoundingBox);
                this.setBlockState(worldIn, DARK_PRISMARINE, 29, 12, 21, structureBoundingBox);

                for (int sideDecorationIndex = 0; sideDecorationIndex < 3; sideDecorationIndex++)
                {
                    this.setBlockState(worldIn, DARK_PRISMARINE, 22 - sideDecorationIndex * 2, 8, 21, structureBoundingBox);
                    this.setBlockState(worldIn, DARK_PRISMARINE, 22 - sideDecorationIndex * 2, 9, 21, structureBoundingBox);
                    this.setBlockState(worldIn, DARK_PRISMARINE, 35 + sideDecorationIndex * 2, 8, 21, structureBoundingBox);
                    this.setBlockState(worldIn, DARK_PRISMARINE, 35 + sideDecorationIndex * 2, 9, 21, structureBoundingBox);
                }

                this.generateWaterBox(worldIn, structureBoundingBox, 15, 13, 21, 42, 15, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 15, 1, 21, 15, 6, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 16, 1, 21, 16, 5, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 17, 1, 21, 20, 4, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 21, 1, 21, 21, 3, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 22, 1, 21, 22, 2, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 23, 1, 21, 24, 1, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 42, 1, 21, 42, 6, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 41, 1, 21, 41, 5, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 37, 1, 21, 40, 4, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 36, 1, 21, 36, 3, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 33, 1, 21, 34, 1, 21, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 35, 1, 21, 35, 2, 21, false);
            }
        }

        private void generateRoofPiece(World worldIn, Random random, StructureBoundingBox structureBoundingBox)
        {
            if (this.doesChunkIntersect(structureBoundingBox, 21, 21, 36, 36))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 21, 0, 22, 36, 0, 36, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 21, 1, 22, 36, 23, 36, false);

                for (int index = 0; index < 4; index++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, 21 + index, 13 + index, 21 + index, 36 - index, 13 + index, 21 + index, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBox, 21 + index, 13 + index, 36 - index, 36 - index, 13 + index, 36 - index, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBox, 21 + index, 13 + index, 22 + index, 21 + index, 13 + index, 35 - index, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBox, 36 - index, 13 + index, 22 + index, 36 - index, 13 + index, 35 - index, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                this.fillWithBlocks(worldIn, structureBoundingBox, 25, 16, 25, 32, 16, 32, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 25, 17, 25, 25, 19, 25, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 32, 17, 25, 32, 19, 25, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 25, 17, 32, 25, 19, 32, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 32, 17, 32, 32, 19, 32, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 26, 20, 26, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 27, 21, 27, structureBoundingBox);
                this.setBlockState(worldIn, SEA_LANTERN, 27, 20, 27, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 26, 20, 31, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 27, 21, 30, structureBoundingBox);
                this.setBlockState(worldIn, SEA_LANTERN, 27, 20, 30, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 31, 20, 31, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 30, 21, 30, structureBoundingBox);
                this.setBlockState(worldIn, SEA_LANTERN, 30, 20, 30, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 31, 20, 26, structureBoundingBox);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 30, 21, 27, structureBoundingBox);
                this.setBlockState(worldIn, SEA_LANTERN, 30, 20, 27, structureBoundingBox);
                this.fillWithBlocks(worldIn, structureBoundingBox, 28, 21, 27, 29, 21, 27, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 27, 21, 28, 27, 21, 29, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 28, 21, 30, 29, 21, 30, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 30, 21, 28, 30, 21, 29, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            }
        }

        private void generateLowerWall(World worldIn, Random random, StructureBoundingBox structureBoundingBox)
        {
            if (this.doesChunkIntersect(structureBoundingBox, 0, 21, 6, 58))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 0, 0, 21, 6, 0, 57, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 0, 1, 21, 6, 7, 57, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 4, 4, 21, 6, 4, 53, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);

                for (int index = 0; index < 4; index++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, index, index + 1, 21, index, index + 1, 57 - index, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                for (int leftDotZ = 23; leftDotZ < 53; leftDotZ += 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, 5, 5, leftDotZ, structureBoundingBox);
                }

                this.setBlockState(worldIn, DOT_DECO_DATA, 5, 5, 52, structureBoundingBox);

                for (int leftStairLayer = 0; leftStairLayer < 4; leftStairLayer++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, leftStairLayer, leftStairLayer + 1, 21, leftStairLayer, leftStairLayer + 1, 57 - leftStairLayer, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                this.fillWithBlocks(worldIn, structureBoundingBox, 4, 1, 52, 6, 3, 52, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 5, 1, 51, 5, 3, 53, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            }

            if (this.doesChunkIntersect(structureBoundingBox, 51, 21, 58, 58))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 51, 0, 21, 57, 0, 57, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 51, 1, 21, 57, 7, 57, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 51, 4, 21, 53, 4, 53, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);

                for (int rightStairLayer = 0; rightStairLayer < 4; rightStairLayer++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, 57 - rightStairLayer, rightStairLayer + 1, 21, 57 - rightStairLayer, rightStairLayer + 1, 57 - rightStairLayer, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                for (int rightDotZ = 23; rightDotZ < 53; rightDotZ += 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, 52, 5, rightDotZ, structureBoundingBox);
                }

                this.setBlockState(worldIn, DOT_DECO_DATA, 52, 5, 52, structureBoundingBox);
                this.fillWithBlocks(worldIn, structureBoundingBox, 51, 1, 52, 53, 3, 52, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 52, 1, 51, 52, 3, 53, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            }

            if (this.doesChunkIntersect(structureBoundingBox, 0, 51, 57, 57))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 7, 0, 51, 50, 0, 57, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 7, 1, 51, 50, 10, 57, false);

                for (int backStairLayer = 0; backStairLayer < 4; backStairLayer++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, backStairLayer + 1, backStairLayer + 1, 57 - backStairLayer, 56 - backStairLayer, backStairLayer + 1, 57 - backStairLayer, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
            }
        }

        private void generateMiddleWall(World worldIn, Random random, StructureBoundingBox structureBoundingBox)
        {
            if (this.doesChunkIntersect(structureBoundingBox, 7, 21, 13, 50))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 7, 0, 21, 13, 0, 50, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 7, 1, 21, 13, 10, 50, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 11, 8, 21, 13, 8, 53, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);

                for (int index = 0; index < 4; index++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, index + 7, index + 5, 21, index + 7, index + 5, 54, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                for (int leftDotZ = 21; leftDotZ <= 45; leftDotZ += 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, 12, 9, leftDotZ, structureBoundingBox);
                }
            }

            if (this.doesChunkIntersect(structureBoundingBox, 44, 21, 50, 54))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 44, 0, 21, 50, 0, 50, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 44, 1, 21, 50, 10, 50, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 44, 8, 21, 46, 8, 53, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);

                for (int rightStairLayer = 0; rightStairLayer < 4; rightStairLayer++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, 50 - rightStairLayer, rightStairLayer + 5, 21, 50 - rightStairLayer, rightStairLayer + 5, 54, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                for (int rightDotZ = 21; rightDotZ <= 45; rightDotZ += 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, 45, 9, rightDotZ, structureBoundingBox);
                }
            }

            if (this.doesChunkIntersect(structureBoundingBox, 8, 44, 49, 54))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 14, 0, 44, 43, 0, 50, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 14, 1, 44, 43, 10, 50, false);

                for (int backDotX = 12; backDotX <= 45; backDotX += 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 9, 45, structureBoundingBox);
                    this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 9, 52, structureBoundingBox);

                    if (backDotX == 12 || backDotX == 18 || backDotX == 24 || backDotX == 33 || backDotX == 39 || backDotX == 45)
                    {
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 9, 47, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 9, 50, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 10, 45, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 10, 46, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 10, 51, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 10, 52, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 11, 47, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 11, 50, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 12, 48, structureBoundingBox);
                        this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 12, 49, structureBoundingBox);
                    }
                }

                for (int backStairLayer = 0; backStairLayer < 3; backStairLayer++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, 8 + backStairLayer, 5 + backStairLayer, 54, 49 - backStairLayer, 5 + backStairLayer, 54, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                }

                this.fillWithBlocks(worldIn, structureBoundingBox, 11, 8, 54, 46, 8, 54, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 14, 8, 44, 43, 8, 53, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            }
        }

        private void generateUpperWall(World worldIn, Random random, StructureBoundingBox structureBoundingBox)
        {
            if (this.doesChunkIntersect(structureBoundingBox, 14, 21, 20, 43))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 14, 0, 21, 20, 0, 43, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 14, 1, 22, 20, 14, 43, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 18, 12, 22, 20, 12, 39, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 18, 12, 21, 20, 12, 21, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);

                for (int index = 0; index < 4; index++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, index + 14, index + 9, 21, index + 14, index + 9, 43 - index, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                for (int leftDotZ = 23; leftDotZ <= 39; leftDotZ += 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, 19, 13, leftDotZ, structureBoundingBox);
                }
            }

            if (this.doesChunkIntersect(structureBoundingBox, 37, 21, 43, 43))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 37, 0, 21, 43, 0, 43, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 37, 1, 22, 43, 14, 43, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 37, 12, 22, 39, 12, 39, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 37, 12, 21, 39, 12, 21, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);

                for (int rightStairLayer = 0; rightStairLayer < 4; rightStairLayer++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, 43 - rightStairLayer, rightStairLayer + 9, 21, 43 - rightStairLayer, rightStairLayer + 9, 43 - rightStairLayer, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                for (int rightDotZ = 23; rightDotZ <= 39; rightDotZ += 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, 38, 13, rightDotZ, structureBoundingBox);
                }
            }

            if (this.doesChunkIntersect(structureBoundingBox, 15, 37, 42, 43))
            {
                this.fillWithBlocks(worldIn, structureBoundingBox, 21, 0, 37, 36, 0, 43, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.generateWaterBox(worldIn, structureBoundingBox, 21, 1, 37, 36, 14, 43, false);
                this.fillWithBlocks(worldIn, structureBoundingBox, 21, 12, 37, 36, 12, 39, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);

                for (int backStairLayer = 0; backStairLayer < 4; backStairLayer++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBox, 15 + backStairLayer, backStairLayer + 9, 43 - backStairLayer, 42 - backStairLayer, backStairLayer + 9, 43 - backStairLayer, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                for (int backDotX = 21; backDotX <= 36; backDotX += 3)
                {
                    this.setBlockState(worldIn, DOT_DECO_DATA, backDotX, 13, 38, structureBoundingBox);
                }
            }
        }
    }

    public static class MonumentCoreRoom extends StructureOceanMonumentPieces.Piece
    {
        public MonumentCoreRoom()
        {
        }

        public MonumentCoreRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random)
        {
            super(1, facing, roomDefinition, 2, 2, 2);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 8, 0, 14, 8, 14, ROUGH_PRISMARINE);
            int yMin = 7;
            IBlockState blockState = BRICKS_PRISMARINE;
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, yMin, 0, 0, yMin, 15, blockState, blockState, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 15, yMin, 0, 15, yMin, 15, blockState, blockState, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, yMin, 0, 15, yMin, 0, blockState, blockState, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, yMin, 15, 14, yMin, 15, blockState, blockState, false);

            for (int index = 1; index <= 6; index++)
            {
                blockState = BRICKS_PRISMARINE;

                if (index == 2 || index == 6)
                {
                    blockState = ROUGH_PRISMARINE;
                }

                for (int sideWallX = 0; sideWallX <= 15; sideWallX += 15)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, sideWallX, index, 0, sideWallX, index, 1, blockState, blockState, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, sideWallX, index, 6, sideWallX, index, 9, blockState, blockState, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, sideWallX, index, 14, sideWallX, index, 15, blockState, blockState, false);
                }

                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, index, 0, 1, index, 0, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, index, 0, 9, index, 0, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 14, index, 0, 14, index, 0, blockState, blockState, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, index, 15, 14, index, 15, blockState, blockState, false);
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 3, 6, 9, 6, 9, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 4, 7, 8, 5, 8, Blocks.gold_block.getDefaultState(), Blocks.gold_block.getDefaultState(), false);

            for (int lanternY = 3; lanternY <= 6; lanternY += 3)
            {
                for (int lanternX = 6; lanternX <= 9; lanternX += 3)
                {
                    this.setBlockState(worldIn, SEA_LANTERN, lanternX, lanternY, 6, structureBoundingBoxIn);
                    this.setBlockState(worldIn, SEA_LANTERN, lanternX, lanternY, 9, structureBoundingBoxIn);
                }
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 6, 5, 2, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 9, 5, 2, 9, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 1, 6, 10, 2, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 1, 9, 10, 2, 9, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 5, 6, 2, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 1, 5, 9, 2, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 10, 6, 2, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 1, 10, 9, 2, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 2, 5, 5, 6, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 2, 10, 5, 6, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 2, 5, 10, 6, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 2, 10, 10, 6, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 7, 1, 5, 7, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 7, 1, 10, 7, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 7, 9, 5, 7, 14, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 7, 9, 10, 7, 14, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 7, 5, 6, 7, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 7, 10, 6, 7, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 7, 5, 14, 7, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 7, 10, 14, 7, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 1, 2, 2, 1, 3, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 2, 3, 1, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 13, 1, 2, 13, 1, 3, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 12, 1, 2, 12, 1, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 1, 12, 2, 1, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 13, 3, 1, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 13, 1, 12, 13, 1, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 12, 1, 13, 12, 1, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            return true;
        }
    }

    interface MonumentRoomFitHelper
    {
        boolean fits(StructureOceanMonumentPieces.RoomDefinition definition);

        StructureOceanMonumentPieces.Piece create(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random);
    }

    public static class Penthouse extends StructureOceanMonumentPieces.Piece
    {
        public Penthouse()
        {
        }

        public Penthouse(EnumFacing facing, StructureBoundingBox structureBoundingBox)
        {
            super(facing, structureBoundingBox);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, -1, 2, 11, -1, 11, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, -1, 0, 1, -1, 11, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 12, -1, 0, 13, -1, 11, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, -1, 0, 11, -1, 1, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, -1, 12, 11, -1, 13, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 0, 0, 0, 0, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 13, 0, 0, 13, 0, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 0, 0, 12, 0, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 0, 13, 12, 0, 13, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);

            for (int index = 2; index <= 11; index += 3)
            {
                this.setBlockState(worldIn, SEA_LANTERN, 0, 0, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 13, 0, index, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, index, 0, 0, structureBoundingBoxIn);
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 0, 3, 4, 0, 9, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 0, 3, 11, 0, 9, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 4, 0, 9, 9, 0, 11, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 5, 0, 8, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 8, 0, 8, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 10, 0, 10, structureBoundingBoxIn);
            this.setBlockState(worldIn, BRICKS_PRISMARINE, 3, 0, 10, structureBoundingBoxIn);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 0, 3, 3, 0, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 0, 3, 10, 0, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 0, 10, 7, 0, 10, DARK_PRISMARINE, DARK_PRISMARINE, false);
            int xMin = 3;

            for (int pillarRowSide = 0; pillarRowSide < 2; pillarRowSide++)
            {
                for (int pillarZ = 2; pillarZ <= 8; pillarZ += 3)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, 0, pillarZ, xMin, 2, pillarZ, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                xMin = 10;
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 0, 10, 5, 2, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 8, 0, 10, 8, 2, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, -1, 7, 7, -1, 8, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.generateWaterBox(worldIn, structureBoundingBoxIn, 6, -1, 3, 7, -1, 4, false);
            this.spawnElder(worldIn, structureBoundingBoxIn, 6, 1, 6);
            return true;
        }
    }

    public abstract static class Piece extends StructureComponent
    {
        protected static final IBlockState ROUGH_PRISMARINE = Blocks.prismarine.getStateFromMeta(BlockPrismarine.ROUGH_META);
        protected static final IBlockState BRICKS_PRISMARINE = Blocks.prismarine.getStateFromMeta(BlockPrismarine.BRICKS_META);
        protected static final IBlockState DARK_PRISMARINE = Blocks.prismarine.getStateFromMeta(BlockPrismarine.DARK_META);
        protected static final IBlockState DOT_DECO_DATA = BRICKS_PRISMARINE;
        protected static final IBlockState SEA_LANTERN = Blocks.sea_lantern.getDefaultState();
        protected static final IBlockState WATER = Blocks.water.getDefaultState();
        protected static final int GRIDROOM_SOURCE_INDEX = getRoomIndex(2, 0, 0);
        protected static final int GRIDROOM_TOP_CONNECT_INDEX = getRoomIndex(2, 2, 0);
        protected static final int GRIDROOM_LEFTWING_CONNECT_INDEX = getRoomIndex(0, 1, 0);
        protected static final int GRIDROOM_RIGHTWING_CONNECT_INDEX = getRoomIndex(4, 1, 0);
        protected StructureOceanMonumentPieces.RoomDefinition roomDefinition;

        protected static final int getRoomIndex(int gridX, int gridY, int gridZ)
        {
            return gridY * 25 + gridZ * 5 + gridX;
        }

        public Piece()
        {
            super(0);
        }

        public Piece(int type)
        {
            super(type);
        }

        public Piece(EnumFacing facing, StructureBoundingBox structureBoundingBox)
        {
            super(1);
            this.coordBaseMode = facing;
            this.boundingBox = structureBoundingBox;
        }

        protected Piece(
            int type, EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, int roomSizeX, int roomSizeY, int roomSizeZ
        )
        {
            super(type);
            this.coordBaseMode = facing;
            this.roomDefinition = roomDefinition;
            int index = roomDefinition.index;
            int gridX = index % 5;
            int gridZ = index / 5 % 5;
            int gridY = index / 25;

            if (facing != EnumFacing.NORTH && facing != EnumFacing.SOUTH)
            {
                this.boundingBox = new StructureBoundingBox(0, 0, 0, roomSizeZ * 8 - 1, roomSizeY * 4 - 1, roomSizeX * 8 - 1);
            }
            else
            {
                this.boundingBox = new StructureBoundingBox(0, 0, 0, roomSizeX * 8 - 1, roomSizeY * 4 - 1, roomSizeZ * 8 - 1);
            }

            switch (facing)
            {
                case NORTH:
                    this.boundingBox.offset(gridX * 8, gridY * 4, -(gridZ + roomSizeZ) * 8 + 1);
                    break;

                case SOUTH:
                    this.boundingBox.offset(gridX * 8, gridY * 4, gridZ * 8);
                    break;

                case WEST:
                    this.boundingBox.offset(-(gridZ + roomSizeZ) * 8 + 1, gridY * 4, gridX * 8);
                    break;

                default:
                    this.boundingBox.offset(gridZ * 8, gridY * 4, gridX * 8);
            }
        }

        @Override
        protected void writeStructureToNBT(NBTTagCompound tagCompound)
        {
        }

        @Override
        protected void readStructureFromNBT(NBTTagCompound tagCompound)
        {
        }

        protected void generateWaterBox(
            World world,
            StructureBoundingBox structureBoundingBox,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            boolean skipAirBlocks
        )
        {
            for (int index = minY; index <= maxY; index++)
            {
                for (int blockX = minX; blockX <= maxX; blockX++)
                {
                    for (int blockZ = minZ; blockZ <= maxZ; blockZ++)
                    {
                        if (!skipAirBlocks || this.getBlockStateFromPos(world, blockX, index, blockZ, structureBoundingBox).getBlock().getMaterial() != Material.air)
                        {
                            if (this.getYWithOffset(index) >= world.getSeaLevel())
                            {
                                this.setBlockState(world, Blocks.air.getDefaultState(), blockX, index, blockZ, structureBoundingBox);
                            }
                            else
                            {
                                this.setBlockState(world, WATER, blockX, index, blockZ, structureBoundingBox);
                            }
                        }
                    }
                }
            }
        }

        protected void generateDefaultFloor(World worldIn, StructureBoundingBox structureBoundingBox, int x, int z, boolean hasOpeningDownwards)
        {
            if (hasOpeningDownwards)
            {
                this.fillWithBlocks(
                    worldIn, structureBoundingBox, x + 0, 0, z + 0, x + 2, 0, z + 8 - 1, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false
                );
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBox,
                    x + 5,
                    0,
                    z + 0,
                    x + 8 - 1,
                    0,
                    z + 8 - 1,
                    ROUGH_PRISMARINE,
                    ROUGH_PRISMARINE,
                    false
                );
                this.fillWithBlocks(
                    worldIn, structureBoundingBox, x + 3, 0, z + 0, x + 4, 0, z + 2, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false
                );
                this.fillWithBlocks(
                    worldIn, structureBoundingBox, x + 3, 0, z + 5, x + 4, 0, z + 8 - 1, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false
                );
                this.fillWithBlocks(
                    worldIn, structureBoundingBox, x + 3, 0, z + 2, x + 4, 0, z + 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                );
                this.fillWithBlocks(
                    worldIn, structureBoundingBox, x + 3, 0, z + 5, x + 4, 0, z + 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                );
                this.fillWithBlocks(
                    worldIn, structureBoundingBox, x + 2, 0, z + 3, x + 2, 0, z + 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                );
                this.fillWithBlocks(
                    worldIn, structureBoundingBox, x + 5, 0, z + 3, x + 5, 0, z + 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false
                );
            }
            else
            {
                this.fillWithBlocks(
                    worldIn,
                    structureBoundingBox,
                    x + 0,
                    0,
                    z + 0,
                    x + 8 - 1,
                    0,
                    z + 8 - 1,
                    ROUGH_PRISMARINE,
                    ROUGH_PRISMARINE,
                    false
                );
            }
        }

        protected void generateBoxOnFillOnly(
            World worldIn,
            StructureBoundingBox structureBoundingBox,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            IBlockState blockState
        )
        {
            for (int index = minY; index <= maxY; index++)
            {
                for (int blockX = minX; blockX <= maxX; blockX++)
                {
                    for (int blockZ = minZ; blockZ <= maxZ; blockZ++)
                    {
                        if (this.getBlockStateFromPos(worldIn, blockX, index, blockZ, structureBoundingBox) == WATER)
                        {
                            this.setBlockState(worldIn, blockState, blockX, index, blockZ, structureBoundingBox);
                        }
                    }
                }
            }
        }

        protected boolean doesChunkIntersect(StructureBoundingBox structureBoundingBox, int x, int z, int maxX, int maxZ)
        {
            int minCornerX = this.getXWithOffset(x, z);
            int minCornerZ = this.getZWithOffset(x, z);
            int maxCornerX = this.getXWithOffset(maxX, maxZ);
            int maxCornerZ = this.getZWithOffset(maxX, maxZ);
            return structureBoundingBox.intersectsWith(Math.min(minCornerX, maxCornerX), Math.min(minCornerZ, maxCornerZ), Math.max(minCornerX, maxCornerX), Math.max(minCornerZ, maxCornerZ));
        }

        protected boolean spawnElder(World worldIn, StructureBoundingBox structureBoundingBox, int x, int y, int z)
        {
            int worldX = this.getXWithOffset(x, z);
            int worldY = this.getYWithOffset(y);
            int worldZ = this.getZWithOffset(x, z);

            if (structureBoundingBox.isVecInside(new BlockPos(worldX, worldY, worldZ)))
            {
                EntityGuardian entityGuardian = new EntityGuardian(worldIn);
                entityGuardian.setElder(true);
                entityGuardian.heal(entityGuardian.getMaxHealth());
                entityGuardian.setLocationAndAngles(worldX + 0.5, worldY, worldZ + 0.5, 0.0F, 0.0F);
                entityGuardian.onInitialSpawn(worldIn.getDifficultyForLocation(new BlockPos(entityGuardian)), null);
                worldIn.spawnEntityInWorld(entityGuardian);
                return true;
            }
            else
            {
                return false;
            }
        }
    }

    static class RoomDefinition
    {
        int index;
        StructureOceanMonumentPieces.RoomDefinition[] connections = new StructureOceanMonumentPieces.RoomDefinition[6];
        boolean[] hasOpening = new boolean[6];
        boolean claimed;
        boolean isSource;
        int scanIndex;

        public RoomDefinition(int index)
        {
            this.index = index;
        }

        public void setConnection(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition)
        {
            this.connections[facing.getIndex()] = roomDefinition;
            roomDefinition.connections[facing.getOpposite().getIndex()] = this;
        }

        public void updateOpenings()
        {
            for (int index = 0; index < 6; index++)
            {
                this.hasOpening[index] = this.connections[index] != null;
            }
        }

        public boolean findSource(int scanIndex)
        {
            if (this.isSource)
            {
                return true;
            }

            this.scanIndex = scanIndex;

            for (int index = 0; index < 6; index++)
            {
                if (this.connections[index] != null
                        && this.hasOpening[index]
                        && this.connections[index].scanIndex != scanIndex
                        && this.connections[index].findSource(scanIndex))
                {
                    return true;
                }
            }

            return false;
        }

        public boolean isSpecial()
        {
            return this.index >= 75;
        }

        public int countOpenings()
        {
            int openingCount = 0;

            for (int index = 0; index < 6; index++)
            {
                if (this.hasOpening[index])
                {
                    openingCount++;
                }
            }

            return openingCount;
        }
    }

    public static class SimpleRoom extends StructureOceanMonumentPieces.Piece
    {
        private int mainDesign;

        public SimpleRoom()
        {
        }

        public SimpleRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random)
        {
            super(1, facing, roomDefinition, 1, 1, 1);
            this.mainDesign = random.nextInt(3);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.roomDefinition.index / 25 > 0)
            {
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 0, this.roomDefinition.hasOpening[EnumFacing.DOWN.getIndex()]);
            }

            if (this.roomDefinition.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 4, 1, 6, 4, 6, ROUGH_PRISMARINE);
            }

            boolean hasCenterPillar = this.mainDesign != 0
                           && randomIn.nextBoolean()
                           && !this.roomDefinition.hasOpening[EnumFacing.DOWN.getIndex()]
                           && !this.roomDefinition.hasOpening[EnumFacing.UP.getIndex()]
                           && this.roomDefinition.countOpenings() > 1;

            if (this.mainDesign == 0)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 0, 2, 1, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 0, 2, 3, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 0, 0, 2, 2, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 0, 2, 2, 0, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.setBlockState(worldIn, SEA_LANTERN, 1, 2, 1, structureBoundingBoxIn);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 0, 7, 1, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 3, 0, 7, 3, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 2, 0, 7, 2, 2, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 2, 0, 6, 2, 0, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.setBlockState(worldIn, SEA_LANTERN, 6, 2, 1, structureBoundingBoxIn);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 5, 2, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 5, 2, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 5, 0, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 7, 2, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.setBlockState(worldIn, SEA_LANTERN, 1, 2, 6, structureBoundingBoxIn);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 5, 7, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 3, 5, 7, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 2, 5, 7, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 2, 7, 6, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.setBlockState(worldIn, SEA_LANTERN, 6, 2, 6, structureBoundingBoxIn);

                if (this.roomDefinition.hasOpening[EnumFacing.SOUTH.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 3, 0, 4, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 3, 0, 4, 3, 1, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 2, 0, 4, 2, 0, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 1, 1, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                if (this.roomDefinition.hasOpening[EnumFacing.NORTH.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 3, 7, 4, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 3, 6, 4, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 2, 7, 4, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 6, 4, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                if (this.roomDefinition.hasOpening[EnumFacing.WEST.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 3, 0, 3, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 3, 1, 3, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 3, 0, 2, 4, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 3, 1, 1, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                if (this.roomDefinition.hasOpening[EnumFacing.EAST.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 3, 3, 7, 3, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
                else
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 3, 3, 7, 3, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 2, 3, 7, 2, 4, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 3, 7, 1, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
            }
            else if (this.mainDesign == 1)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 1, 2, 2, 3, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 2, 1, 5, 2, 3, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 5, 5, 3, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 5, 1, 2, 5, 3, 2, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.setBlockState(worldIn, SEA_LANTERN, 2, 2, 2, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 2, 2, 5, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 5, 2, 5, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 5, 2, 2, structureBoundingBoxIn);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 0, 1, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 1, 0, 3, 1, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 7, 1, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 6, 0, 3, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 7, 7, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 6, 7, 3, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 1, 0, 7, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 1, 7, 3, 1, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.setBlockState(worldIn, ROUGH_PRISMARINE, 1, 2, 0, structureBoundingBoxIn);
                this.setBlockState(worldIn, ROUGH_PRISMARINE, 0, 2, 1, structureBoundingBoxIn);
                this.setBlockState(worldIn, ROUGH_PRISMARINE, 1, 2, 7, structureBoundingBoxIn);
                this.setBlockState(worldIn, ROUGH_PRISMARINE, 0, 2, 6, structureBoundingBoxIn);
                this.setBlockState(worldIn, ROUGH_PRISMARINE, 6, 2, 7, structureBoundingBoxIn);
                this.setBlockState(worldIn, ROUGH_PRISMARINE, 7, 2, 6, structureBoundingBoxIn);
                this.setBlockState(worldIn, ROUGH_PRISMARINE, 6, 2, 0, structureBoundingBoxIn);
                this.setBlockState(worldIn, ROUGH_PRISMARINE, 7, 2, 1, structureBoundingBoxIn);

                if (!this.roomDefinition.hasOpening[EnumFacing.SOUTH.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 0, 6, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 0, 6, 2, 0, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 0, 6, 1, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                if (!this.roomDefinition.hasOpening[EnumFacing.NORTH.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 7, 6, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 7, 6, 2, 7, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 7, 6, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                if (!this.roomDefinition.hasOpening[EnumFacing.WEST.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 1, 0, 3, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 1, 0, 2, 6, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 1, 0, 1, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                if (!this.roomDefinition.hasOpening[EnumFacing.EAST.getIndex()])
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 3, 1, 7, 3, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 2, 1, 7, 2, 6, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 1, 7, 1, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }
            }
            else if (this.mainDesign == 2)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 0, 0, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 0, 7, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 0, 6, 1, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 7, 6, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 0, 0, 2, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 2, 0, 7, 2, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 0, 6, 2, 0, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 7, 6, 2, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 0, 0, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 3, 0, 7, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 0, 6, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 7, 6, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 3, 0, 2, 4, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 3, 7, 2, 4, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 2, 0, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 7, 4, 2, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);

                if (this.roomDefinition.hasOpening[EnumFacing.SOUTH.getIndex()])
                {
                    this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 2, 0, false);
                }

                if (this.roomDefinition.hasOpening[EnumFacing.NORTH.getIndex()])
                {
                    this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 7, 4, 2, 7, false);
                }

                if (this.roomDefinition.hasOpening[EnumFacing.WEST.getIndex()])
                {
                    this.generateWaterBox(worldIn, structureBoundingBoxIn, 0, 1, 3, 0, 2, 4, false);
                }

                if (this.roomDefinition.hasOpening[EnumFacing.EAST.getIndex()])
                {
                    this.generateWaterBox(worldIn, structureBoundingBoxIn, 7, 1, 3, 7, 2, 4, false);
                }
            }

            if (hasCenterPillar)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 3, 4, 1, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 2, 3, 4, 2, 4, ROUGH_PRISMARINE, ROUGH_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 3, 3, 4, 3, 4, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            }

            return true;
        }
    }

    public static class SimpleTopRoom extends StructureOceanMonumentPieces.Piece
    {
        public SimpleTopRoom()
        {
        }

        public SimpleTopRoom(EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random)
        {
            super(1, facing, roomDefinition, 1, 1, 1);
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.roomDefinition.index / 25 > 0)
            {
                this.generateDefaultFloor(worldIn, structureBoundingBoxIn, 0, 0, this.roomDefinition.hasOpening[EnumFacing.DOWN.getIndex()]);
            }

            if (this.roomDefinition.connections[EnumFacing.UP.getIndex()] == null)
            {
                this.generateBoxOnFillOnly(worldIn, structureBoundingBoxIn, 1, 4, 1, 6, 4, 6, ROUGH_PRISMARINE);
            }

            for (int index = 1; index <= 6; index++)
            {
                for (int spongeZ = 1; spongeZ <= 6; spongeZ++)
                {
                    if (randomIn.nextInt(3) != 0)
                    {
                        int yMin = 2 + (randomIn.nextInt(4) == 0 ? 0 : 1);
                        this.fillWithBlocks(
                            worldIn, structureBoundingBoxIn, index, yMin, spongeZ, index, 3, spongeZ, Blocks.sponge.getStateFromMeta(1), Blocks.sponge.getStateFromMeta(1), false
                        );
                    }
                }
            }

            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 0, 0, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 0, 7, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 0, 6, 1, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 1, 7, 6, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 2, 0, 0, 2, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 2, 0, 7, 2, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 0, 6, 2, 0, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 2, 7, 6, 2, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 3, 0, 0, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 3, 0, 7, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 0, 6, 3, 0, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 1, 3, 7, 6, 3, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 0, 1, 3, 0, 2, 4, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 3, 7, 2, 4, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 2, 0, DARK_PRISMARINE, DARK_PRISMARINE, false);
            this.fillWithBlocks(worldIn, structureBoundingBoxIn, 3, 1, 7, 4, 2, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);

            if (this.roomDefinition.hasOpening[EnumFacing.SOUTH.getIndex()])
            {
                this.generateWaterBox(worldIn, structureBoundingBoxIn, 3, 1, 0, 4, 2, 0, false);
            }

            return true;
        }
    }

    public static class WingRoom extends StructureOceanMonumentPieces.Piece
    {
        private int mainDesign;

        public WingRoom()
        {
        }

        public WingRoom(EnumFacing facing, StructureBoundingBox structureBoundingBox, int designSeed)
        {
            super(facing, structureBoundingBox);
            this.mainDesign = designSeed & 1;
        }

        @Override
        public boolean addComponentParts(World worldIn, Random randomIn, StructureBoundingBox structureBoundingBoxIn)
        {
            if (this.mainDesign == 0)
            {
                for (int index = 0; index < 4; index++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10 - index, 3 - index, 20 - index, 12 + index, 3 - index, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                }

                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 0, 6, 15, 0, 16, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 0, 6, 6, 3, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 16, 0, 6, 16, 3, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 7, 7, 1, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 15, 1, 7, 15, 1, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 1, 6, 9, 3, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 13, 1, 6, 15, 3, 6, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 8, 1, 7, 9, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 13, 1, 7, 14, 1, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 0, 5, 13, 0, 5, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 10, 0, 7, 12, 0, 7, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 8, 0, 10, 8, 0, 12, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 14, 0, 10, 14, 0, 12, DARK_PRISMARINE, DARK_PRISMARINE, false);

                for (int lanternZ = 18; lanternZ >= 7; lanternZ -= 3)
                {
                    this.setBlockState(worldIn, SEA_LANTERN, 6, 3, lanternZ, structureBoundingBoxIn);
                    this.setBlockState(worldIn, SEA_LANTERN, 16, 3, lanternZ, structureBoundingBoxIn);
                }

                this.setBlockState(worldIn, SEA_LANTERN, 10, 0, 10, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 12, 0, 10, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 10, 0, 12, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 12, 0, 12, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 8, 3, 6, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 14, 3, 6, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 4, 2, 4, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 4, 1, 4, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 4, 0, 4, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 18, 2, 4, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 18, 1, 4, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 18, 0, 4, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 4, 2, 18, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 4, 1, 18, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 4, 0, 18, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 18, 2, 18, structureBoundingBoxIn);
                this.setBlockState(worldIn, SEA_LANTERN, 18, 1, 18, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 18, 0, 18, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 9, 7, 20, structureBoundingBoxIn);
                this.setBlockState(worldIn, BRICKS_PRISMARINE, 13, 7, 20, structureBoundingBoxIn);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 6, 0, 21, 7, 4, 21, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 15, 0, 21, 16, 4, 21, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.spawnElder(worldIn, structureBoundingBoxIn, 11, 2, 16);
            }
            else if (this.mainDesign == 1)
            {
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 3, 18, 13, 3, 20, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 9, 0, 18, 9, 2, 18, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 13, 0, 18, 13, 2, 18, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                int x = 9;
                int z = 20;
                int y = 5;

                for (int lanternSide = 0; lanternSide < 2; lanternSide++)
                {
                    this.setBlockState(worldIn, BRICKS_PRISMARINE, x, y + 1, z, structureBoundingBoxIn);
                    this.setBlockState(worldIn, SEA_LANTERN, x, y, z, structureBoundingBoxIn);
                    this.setBlockState(worldIn, BRICKS_PRISMARINE, x, y - 1, z, structureBoundingBoxIn);
                    x = 13;
                }

                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 7, 3, 7, 15, 3, 14, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                int xMin = 10;

                for (int centerColumnSide = 0; centerColumnSide < 2; centerColumnSide++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, 0, 10, xMin, 6, 10, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, 0, 12, xMin, 6, 12, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.setBlockState(worldIn, SEA_LANTERN, xMin, 0, 10, structureBoundingBoxIn);
                    this.setBlockState(worldIn, SEA_LANTERN, xMin, 0, 12, structureBoundingBoxIn);
                    this.setBlockState(worldIn, SEA_LANTERN, xMin, 4, 10, structureBoundingBoxIn);
                    this.setBlockState(worldIn, SEA_LANTERN, xMin, 4, 12, structureBoundingBoxIn);
                    xMin = 12;
                }

                xMin = 8;

                for (int outerColumnSide = 0; outerColumnSide < 2; outerColumnSide++)
                {
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, 0, 7, xMin, 2, 7, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    this.fillWithBlocks(worldIn, structureBoundingBoxIn, xMin, 0, 14, xMin, 2, 14, BRICKS_PRISMARINE, BRICKS_PRISMARINE, false);
                    xMin = 14;
                }

                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 8, 3, 8, 8, 3, 13, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.fillWithBlocks(worldIn, structureBoundingBoxIn, 14, 3, 8, 14, 3, 13, DARK_PRISMARINE, DARK_PRISMARINE, false);
                this.spawnElder(worldIn, structureBoundingBoxIn, 11, 5, 13);
            }

            return true;
        }
    }

    static class XDoubleRoomFitHelper implements StructureOceanMonumentPieces.MonumentRoomFitHelper
    {
        private XDoubleRoomFitHelper()
        {
        }

        @Override
        public boolean fits(StructureOceanMonumentPieces.RoomDefinition definition)
        {
            return definition.hasOpening[EnumFacing.EAST.getIndex()] && !definition.connections[EnumFacing.EAST.getIndex()].claimed;
        }

        @Override
        public StructureOceanMonumentPieces.Piece create(
            EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random
        )
        {
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = roomDefinition;
            structureoceanmonumentpieces$roomdefinition.claimed = true;
            structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.EAST.getIndex()].claimed = true;
            return new StructureOceanMonumentPieces.DoubleXRoom(facing, structureoceanmonumentpieces$roomdefinition, random);
        }
    }

    static class XYDoubleRoomFitHelper implements StructureOceanMonumentPieces.MonumentRoomFitHelper
    {
        private XYDoubleRoomFitHelper()
        {
        }

        @Override
        public boolean fits(StructureOceanMonumentPieces.RoomDefinition definition)
        {
            if (definition.hasOpening[EnumFacing.EAST.getIndex()]
                    && !definition.connections[EnumFacing.EAST.getIndex()].claimed
                    && definition.hasOpening[EnumFacing.UP.getIndex()]
                    && !definition.connections[EnumFacing.UP.getIndex()].claimed)
            {
                StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = definition.connections[EnumFacing.EAST
                    .getIndex()];
                return structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.UP.getIndex()]
                       && !structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.UP.getIndex()].claimed;
            }
            else
            {
                return false;
            }
        }

        @Override
        public StructureOceanMonumentPieces.Piece create(
            EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random
        )
        {
            roomDefinition.claimed = true;
            roomDefinition.connections[EnumFacing.EAST.getIndex()].claimed = true;
            roomDefinition.connections[EnumFacing.UP.getIndex()].claimed = true;
            roomDefinition.connections[EnumFacing.EAST.getIndex()].connections[EnumFacing.UP.getIndex()].claimed = true;
            return new StructureOceanMonumentPieces.DoubleXYRoom(facing, roomDefinition, random);
        }
    }

    static class YDoubleRoomFitHelper implements StructureOceanMonumentPieces.MonumentRoomFitHelper
    {
        private YDoubleRoomFitHelper()
        {
        }

        @Override
        public boolean fits(StructureOceanMonumentPieces.RoomDefinition definition)
        {
            return definition.hasOpening[EnumFacing.UP.getIndex()] && !definition.connections[EnumFacing.UP.getIndex()].claimed;
        }

        @Override
        public StructureOceanMonumentPieces.Piece create(
            EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random
        )
        {
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = roomDefinition;
            structureoceanmonumentpieces$roomdefinition.claimed = true;
            structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.UP.getIndex()].claimed = true;
            return new StructureOceanMonumentPieces.DoubleYRoom(facing, structureoceanmonumentpieces$roomdefinition, random);
        }
    }

    static class YZDoubleRoomFitHelper implements StructureOceanMonumentPieces.MonumentRoomFitHelper
    {
        private YZDoubleRoomFitHelper()
        {
        }

        @Override
        public boolean fits(StructureOceanMonumentPieces.RoomDefinition definition)
        {
            if (definition.hasOpening[EnumFacing.NORTH.getIndex()]
                    && !definition.connections[EnumFacing.NORTH.getIndex()].claimed
                    && definition.hasOpening[EnumFacing.UP.getIndex()]
                    && !definition.connections[EnumFacing.UP.getIndex()].claimed)
            {
                StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = definition.connections[EnumFacing.NORTH
                    .getIndex()];
                return structureoceanmonumentpieces$roomdefinition.hasOpening[EnumFacing.UP.getIndex()]
                       && !structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.UP.getIndex()].claimed;
            }
            else
            {
                return false;
            }
        }

        @Override
        public StructureOceanMonumentPieces.Piece create(
            EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random
        )
        {
            roomDefinition.claimed = true;
            roomDefinition.connections[EnumFacing.NORTH.getIndex()].claimed = true;
            roomDefinition.connections[EnumFacing.UP.getIndex()].claimed = true;
            roomDefinition.connections[EnumFacing.NORTH.getIndex()].connections[EnumFacing.UP.getIndex()].claimed = true;
            return new StructureOceanMonumentPieces.DoubleYZRoom(facing, roomDefinition, random);
        }
    }

    static class ZDoubleRoomFitHelper implements StructureOceanMonumentPieces.MonumentRoomFitHelper
    {
        private ZDoubleRoomFitHelper()
        {
        }

        @Override
        public boolean fits(StructureOceanMonumentPieces.RoomDefinition definition)
        {
            return definition.hasOpening[EnumFacing.NORTH.getIndex()] && !definition.connections[EnumFacing.NORTH.getIndex()].claimed;
        }

        @Override
        public StructureOceanMonumentPieces.Piece create(
            EnumFacing facing, StructureOceanMonumentPieces.RoomDefinition roomDefinition, Random random
        )
        {
            StructureOceanMonumentPieces.RoomDefinition structureoceanmonumentpieces$roomdefinition = roomDefinition;

            if (!roomDefinition.hasOpening[EnumFacing.NORTH.getIndex()] || roomDefinition.connections[EnumFacing.NORTH.getIndex()].claimed)
            {
                structureoceanmonumentpieces$roomdefinition = roomDefinition.connections[EnumFacing.SOUTH.getIndex()];
            }

            structureoceanmonumentpieces$roomdefinition.claimed = true;
            structureoceanmonumentpieces$roomdefinition.connections[EnumFacing.NORTH.getIndex()].claimed = true;
            return new StructureOceanMonumentPieces.DoubleZRoom(facing, structureoceanmonumentpieces$roomdefinition, random);
        }
    }
}
