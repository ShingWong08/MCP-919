package net.minecraft.client.renderer;

import java.util.BitSet;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ReportedException;
import net.minecraft.util.Vec3i;
import net.minecraft.world.IBlockAccess;

public class BlockModelRenderer
{
    public boolean renderModel(IBlockAccess blockAccessIn, IBakedModel modelIn, IBlockState blockStateIn, BlockPos blockPosIn, WorldRenderer worldRendererIn)
    {
        Block block = blockStateIn.getBlock();
        block.setBlockBoundsBasedOnState(blockAccessIn, blockPosIn);
        return this.renderModel(blockAccessIn, modelIn, blockStateIn, blockPosIn, worldRendererIn, true);
    }

    public boolean renderModel(
        IBlockAccess blockAccessIn, IBakedModel modelIn, IBlockState blockStateIn, BlockPos blockPosIn, WorldRenderer worldRendererIn, boolean checkSides
    )
    {
        boolean value = Minecraft.isAmbientOcclusionEnabled() && blockStateIn.getBlock().getLightValue() == 0 && modelIn.isAmbientOcclusion();

        try
        {
            Block block = blockStateIn.getBlock();
            return value
                   ? this.renderModelAmbientOcclusion(blockAccessIn, modelIn, block, blockPosIn, worldRendererIn, checkSides)
                   : this.renderModelStandard(blockAccessIn, modelIn, block, blockPosIn, worldRendererIn, checkSides);
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Tesselating block model");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("Block model being tesselated");
            CrashReportCategory.addBlockInfo(crashReportCategory, blockPosIn, blockStateIn);
            crashReportCategory.addCrashSection("Using AO", value);
            throw new ReportedException(crashReport);
        }
    }

    public boolean renderModelAmbientOcclusion(
        IBlockAccess blockAccessIn, IBakedModel modelIn, Block blockIn, BlockPos blockPosIn, WorldRenderer worldRendererIn, boolean checkSides
    )
    {
        boolean hasRendered = false;
        float[] floats = new float[EnumFacing.values().length * 2];
        BitSet bitSet = new BitSet(3);
        BlockModelRenderer.AmbientOcclusionFace blockmodelrenderer$ambientocclusionface = new BlockModelRenderer.AmbientOcclusionFace();

        for (EnumFacing facing : EnumFacing.values())
        {
            List<BakedQuad> faceQuads = modelIn.getFaceQuads(facing);

            if (!faceQuads.isEmpty())
            {
                BlockPos blockPos = blockPosIn.offset(facing);

                if (!checkSides || blockIn.shouldSideBeRendered(blockAccessIn, blockPos, facing))
                {
                    this.renderModelAmbientOcclusionQuads(blockAccessIn, blockIn, blockPosIn, worldRendererIn, faceQuads, floats, bitSet, blockmodelrenderer$ambientocclusionface);
                    hasRendered = true;
                }
            }
        }

        List<BakedQuad> generalQuads = modelIn.getGeneralQuads();

        if (generalQuads.size() > 0)
        {
            this.renderModelAmbientOcclusionQuads(blockAccessIn, blockIn, blockPosIn, worldRendererIn, generalQuads, floats, bitSet, blockmodelrenderer$ambientocclusionface);
            hasRendered = true;
        }

        return hasRendered;
    }

    public boolean renderModelStandard(
        IBlockAccess blockAccessIn, IBakedModel modelIn, Block blockIn, BlockPos blockPosIn, WorldRenderer worldRendererIn, boolean checkSides
    )
    {
        boolean hasRendered = false;
        BitSet bitSet = new BitSet(3);

        for (EnumFacing facing : EnumFacing.values())
        {
            List<BakedQuad> faceQuads = modelIn.getFaceQuads(facing);

            if (!faceQuads.isEmpty())
            {
                BlockPos blockPos = blockPosIn.offset(facing);

                if (!checkSides || blockIn.shouldSideBeRendered(blockAccessIn, blockPos, facing))
                {
                    int mixedBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, blockPos);
                    this.renderModelStandardQuads(blockAccessIn, blockIn, blockPosIn, facing, mixedBrightness, false, worldRendererIn, faceQuads, bitSet);
                    hasRendered = true;
                }
            }
        }

        List<BakedQuad> generalQuads = modelIn.getGeneralQuads();

        if (generalQuads.size() > 0)
        {
            this.renderModelStandardQuads(blockAccessIn, blockIn, blockPosIn, null, -1, true, worldRendererIn, generalQuads, bitSet);
            hasRendered = true;
        }

        return hasRendered;
    }

    private void renderModelAmbientOcclusionQuads(
        IBlockAccess blockAccessIn,
        Block blockIn,
        BlockPos blockPosIn,
        WorldRenderer worldRendererIn,
        List<BakedQuad> listQuadsIn,
        float[] quadBounds,
        BitSet boundsFlags,
        BlockModelRenderer.AmbientOcclusionFace aoFaceIn
    )
    {
        double x = blockPosIn.getX();
        double y = blockPosIn.getY();
        double z = blockPosIn.getZ();
        Block.EnumOffsetType block$enumoffsettype = blockIn.getOffsetType();

        if (block$enumoffsettype != Block.EnumOffsetType.NONE)
        {
            long positionRandom = MathHelper.getPositionRandom(blockPosIn);
            x += ((float)(positionRandom >> 16 & 15L) / 15.0F - 0.5) * 0.5;
            z += ((float)(positionRandom >> 24 & 15L) / 15.0F - 0.5) * 0.5;

            if (block$enumoffsettype == Block.EnumOffsetType.XYZ)
            {
                y += ((float)(positionRandom >> 20 & 15L) / 15.0F - 1.0) * 0.2;
            }
        }

        for (BakedQuad bakedQuad : listQuadsIn)
        {
            this.fillQuadBounds(blockIn, bakedQuad.getVertexData(), bakedQuad.getFace(), quadBounds, boundsFlags);
            aoFaceIn.updateVertexBrightness(blockAccessIn, blockIn, blockPosIn, bakedQuad.getFace(), quadBounds, boundsFlags);
            worldRendererIn.addVertexData(bakedQuad.getVertexData());
            worldRendererIn.putBrightness4(aoFaceIn.vertexBrightness[0], aoFaceIn.vertexBrightness[1], aoFaceIn.vertexBrightness[2], aoFaceIn.vertexBrightness[3]);

            if (bakedQuad.hasTintIndex())
            {
                int tintColor = blockIn.colorMultiplier(blockAccessIn, blockPosIn, bakedQuad.getTintIndex());

                if (EntityRenderer.anaglyphEnable)
                {
                    tintColor = TextureUtil.anaglyphColor(tintColor);
                }

                float tintRed = (tintColor >> 16 & 0xFF) / 255.0F;
                float tintGreen = (tintColor >> 8 & 0xFF) / 255.0F;
                float tintBlue = (tintColor & 0xFF) / 255.0F;
                worldRendererIn.putColorMultiplier(aoFaceIn.vertexColorMultiplier[0] * tintRed, aoFaceIn.vertexColorMultiplier[0] * tintGreen, aoFaceIn.vertexColorMultiplier[0] * tintBlue, 4);
                worldRendererIn.putColorMultiplier(aoFaceIn.vertexColorMultiplier[1] * tintRed, aoFaceIn.vertexColorMultiplier[1] * tintGreen, aoFaceIn.vertexColorMultiplier[1] * tintBlue, 3);
                worldRendererIn.putColorMultiplier(aoFaceIn.vertexColorMultiplier[2] * tintRed, aoFaceIn.vertexColorMultiplier[2] * tintGreen, aoFaceIn.vertexColorMultiplier[2] * tintBlue, 2);
                worldRendererIn.putColorMultiplier(aoFaceIn.vertexColorMultiplier[3] * tintRed, aoFaceIn.vertexColorMultiplier[3] * tintGreen, aoFaceIn.vertexColorMultiplier[3] * tintBlue, 1);
            }
            else
            {
                worldRendererIn.putColorMultiplier(aoFaceIn.vertexColorMultiplier[0], aoFaceIn.vertexColorMultiplier[0], aoFaceIn.vertexColorMultiplier[0], 4);
                worldRendererIn.putColorMultiplier(aoFaceIn.vertexColorMultiplier[1], aoFaceIn.vertexColorMultiplier[1], aoFaceIn.vertexColorMultiplier[1], 3);
                worldRendererIn.putColorMultiplier(aoFaceIn.vertexColorMultiplier[2], aoFaceIn.vertexColorMultiplier[2], aoFaceIn.vertexColorMultiplier[2], 2);
                worldRendererIn.putColorMultiplier(aoFaceIn.vertexColorMultiplier[3], aoFaceIn.vertexColorMultiplier[3], aoFaceIn.vertexColorMultiplier[3], 1);
            }

            worldRendererIn.putPosition(x, y, z);
        }
    }

    private void fillQuadBounds(Block blockIn, int[] vertexData, EnumFacing facingIn, float[] quadBounds, BitSet boundsFlags)
    {
        float minX = 32.0F;
        float minY = 32.0F;
        float minZ = 32.0F;
        float maxX = -32.0F;
        float maxY = -32.0F;
        float maxZ = -32.0F;

        for (int index = 0; index < 4; index++)
        {
            float vertexX = Float.intBitsToFloat(vertexData[index * 7]);
            float vertexY = Float.intBitsToFloat(vertexData[index * 7 + 1]);
            float vertexZ = Float.intBitsToFloat(vertexData[index * 7 + 2]);
            minX = Math.min(minX, vertexX);
            minY = Math.min(minY, vertexY);
            minZ = Math.min(minZ, vertexZ);
            maxX = Math.max(maxX, vertexX);
            maxY = Math.max(maxY, vertexY);
            maxZ = Math.max(maxZ, vertexZ);
        }

        if (quadBounds != null)
        {
            quadBounds[EnumFacing.WEST.getIndex()] = minX;
            quadBounds[EnumFacing.EAST.getIndex()] = maxX;
            quadBounds[EnumFacing.DOWN.getIndex()] = minY;
            quadBounds[EnumFacing.UP.getIndex()] = maxY;
            quadBounds[EnumFacing.NORTH.getIndex()] = minZ;
            quadBounds[EnumFacing.SOUTH.getIndex()] = maxZ;
            quadBounds[EnumFacing.WEST.getIndex() + EnumFacing.values().length] = 1.0F - minX;
            quadBounds[EnumFacing.EAST.getIndex() + EnumFacing.values().length] = 1.0F - maxX;
            quadBounds[EnumFacing.DOWN.getIndex() + EnumFacing.values().length] = 1.0F - minY;
            quadBounds[EnumFacing.UP.getIndex() + EnumFacing.values().length] = 1.0F - maxY;
            quadBounds[EnumFacing.NORTH.getIndex() + EnumFacing.values().length] = 1.0F - minZ;
            quadBounds[EnumFacing.SOUTH.getIndex() + EnumFacing.values().length] = 1.0F - maxZ;
        }

        float lowerThreshold = 1.0E-4F;
        float upperThreshold = 0.9999F;

        switch (facingIn)
        {
            case DOWN:
                boundsFlags.set(1, minX >= 1.0E-4F || minZ >= 1.0E-4F || maxX <= 0.9999F || maxZ <= 0.9999F);
                boundsFlags.set(0, (minY < 1.0E-4F || blockIn.isFullCube()) && minY == maxY);
                break;

            case UP:
                boundsFlags.set(1, minX >= 1.0E-4F || minZ >= 1.0E-4F || maxX <= 0.9999F || maxZ <= 0.9999F);
                boundsFlags.set(0, (maxY > 0.9999F || blockIn.isFullCube()) && minY == maxY);
                break;

            case NORTH:
                boundsFlags.set(1, minX >= 1.0E-4F || minY >= 1.0E-4F || maxX <= 0.9999F || maxY <= 0.9999F);
                boundsFlags.set(0, (minZ < 1.0E-4F || blockIn.isFullCube()) && minZ == maxZ);
                break;

            case SOUTH:
                boundsFlags.set(1, minX >= 1.0E-4F || minY >= 1.0E-4F || maxX <= 0.9999F || maxY <= 0.9999F);
                boundsFlags.set(0, (maxZ > 0.9999F || blockIn.isFullCube()) && minZ == maxZ);
                break;

            case WEST:
                boundsFlags.set(1, minY >= 1.0E-4F || minZ >= 1.0E-4F || maxY <= 0.9999F || maxZ <= 0.9999F);
                boundsFlags.set(0, (minX < 1.0E-4F || blockIn.isFullCube()) && minX == maxX);
                break;

            case EAST:
                boundsFlags.set(1, minY >= 1.0E-4F || minZ >= 1.0E-4F || maxY <= 0.9999F || maxZ <= 0.9999F);
                boundsFlags.set(0, (maxX > 0.9999F || blockIn.isFullCube()) && minX == maxX);
        }
    }

    private void renderModelStandardQuads(
        IBlockAccess blockAccessIn,
        Block blockIn,
        BlockPos blockPosIn,
        EnumFacing faceIn,
        int brightnessIn,
        boolean ownBrightness,
        WorldRenderer worldRendererIn,
        List<BakedQuad> listQuadsIn,
        BitSet boundsFlags
    )
    {
        double x = blockPosIn.getX();
        double y = blockPosIn.getY();
        double z = blockPosIn.getZ();
        Block.EnumOffsetType block$enumoffsettype = blockIn.getOffsetType();

        if (block$enumoffsettype != Block.EnumOffsetType.NONE)
        {
            int blockX = blockPosIn.getX();
            int blockZ = blockPosIn.getZ();
            long positionRandom = blockX * 3129871 ^ blockZ * 116129781L;
            positionRandom = positionRandom * positionRandom * 42317861L + positionRandom * 11L;
            x += ((float)(positionRandom >> 16 & 15L) / 15.0F - 0.5) * 0.5;
            z += ((float)(positionRandom >> 24 & 15L) / 15.0F - 0.5) * 0.5;

            if (block$enumoffsettype == Block.EnumOffsetType.XYZ)
            {
                y += ((float)(positionRandom >> 20 & 15L) / 15.0F - 1.0) * 0.2;
            }
        }

        for (BakedQuad bakedQuad : listQuadsIn)
        {
            if (ownBrightness)
            {
                this.fillQuadBounds(blockIn, bakedQuad.getVertexData(), bakedQuad.getFace(), null, boundsFlags);
                brightnessIn = boundsFlags.get(0)
                              ? blockIn.getMixedBrightnessForBlock(blockAccessIn, blockPosIn.offset(bakedQuad.getFace()))
                              : blockIn.getMixedBrightnessForBlock(blockAccessIn, blockPosIn);
            }

            worldRendererIn.addVertexData(bakedQuad.getVertexData());
            worldRendererIn.putBrightness4(brightnessIn, brightnessIn, brightnessIn, brightnessIn);

            if (bakedQuad.hasTintIndex())
            {
                int tintColor = blockIn.colorMultiplier(blockAccessIn, blockPosIn, bakedQuad.getTintIndex());

                if (EntityRenderer.anaglyphEnable)
                {
                    tintColor = TextureUtil.anaglyphColor(tintColor);
                }

                float red = (tintColor >> 16 & 0xFF) / 255.0F;
                float green = (tintColor >> 8 & 0xFF) / 255.0F;
                float blue = (tintColor & 0xFF) / 255.0F;
                worldRendererIn.putColorMultiplier(red, green, blue, 4);
                worldRendererIn.putColorMultiplier(red, green, blue, 3);
                worldRendererIn.putColorMultiplier(red, green, blue, 2);
                worldRendererIn.putColorMultiplier(red, green, blue, 1);
            }

            worldRendererIn.putPosition(x, y, z);
        }
    }

    public void renderModelBrightnessColor(IBakedModel bakedModel, float brightness, float red, float green, float blue)
    {
        for (EnumFacing facing : EnumFacing.values())
        {
            this.renderModelBrightnessColorQuads(brightness, red, green, blue, bakedModel.getFaceQuads(facing));
        }

        this.renderModelBrightnessColorQuads(brightness, red, green, blue, bakedModel.getGeneralQuads());
    }

    public void renderModelBrightness(IBakedModel model, IBlockState state, float brightness, boolean skipGlColor)
    {
        Block block = state.getBlock();
        block.setBlockBoundsForItemRender();
        GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
        int renderColor = block.getRenderColor(block.getStateForEntityRender(state));

        if (EntityRenderer.anaglyphEnable)
        {
            renderColor = TextureUtil.anaglyphColor(renderColor);
        }

        float red = (renderColor >> 16 & 0xFF) / 255.0F;
        float green = (renderColor >> 8 & 0xFF) / 255.0F;
        float blue = (renderColor & 0xFF) / 255.0F;

        if (!skipGlColor)
        {
            GlStateManager.color(brightness, brightness, brightness, 1.0F);
        }

        this.renderModelBrightnessColor(model, brightness, red, green, blue);
    }

    private void renderModelBrightnessColorQuads(float brightness, float red, float green, float blue, List<BakedQuad> listQuads)
    {
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();

        for (BakedQuad bakedQuad : listQuads)
        {
            worldRenderer.begin(7, DefaultVertexFormats.ITEM);
            worldRenderer.addVertexData(bakedQuad.getVertexData());

            if (bakedQuad.hasTintIndex())
            {
                worldRenderer.putColorRGB_F4(red * brightness, green * brightness, blue * brightness);
            }
            else
            {
                worldRenderer.putColorRGB_F4(brightness, brightness, brightness);
            }

            Vec3i directionVec = bakedQuad.getFace().getDirectionVec();
            worldRenderer.putNormal(directionVec.getX(), directionVec.getY(), directionVec.getZ());
            instance.draw();
        }
    }

    class AmbientOcclusionFace
    {
        private final float[] vertexColorMultiplier = new float[4];
        private final int[] vertexBrightness = new int[4];

        public AmbientOcclusionFace()
        {
        }

        public void updateVertexBrightness(
            IBlockAccess blockAccessIn, Block blockIn, BlockPos blockPosIn, EnumFacing facingIn, float[] quadBounds, BitSet boundsFlags
        )
        {
            BlockPos blockPos = boundsFlags.get(0) ? blockPosIn.offset(facingIn) : blockPosIn;
            BlockModelRenderer.EnumNeighborInfo blockmodelrenderer$enumneighborinfo = BlockModelRenderer.EnumNeighborInfo.getNeighbourInfo(facingIn);
            BlockPos firstSidePos = blockPos.offset(blockmodelrenderer$enumneighborinfo.corners[0]);
            BlockPos secondSidePos = blockPos.offset(blockmodelrenderer$enumneighborinfo.corners[1]);
            BlockPos thirdSidePos = blockPos.offset(blockmodelrenderer$enumneighborinfo.corners[2]);
            BlockPos fourthSidePos = blockPos.offset(blockmodelrenderer$enumneighborinfo.corners[3]);
            int mixedBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, firstSidePos);
            int secondSideBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, secondSidePos);
            int thirdSideBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, thirdSidePos);
            int fourthSideBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, fourthSidePos);
            float ambientOcclusionLightValue = blockAccessIn.getBlockState(firstSidePos).getBlock().getAmbientOcclusionLightValue();
            float secondSideAo = blockAccessIn.getBlockState(secondSidePos).getBlock().getAmbientOcclusionLightValue();
            float thirdSideAo = blockAccessIn.getBlockState(thirdSidePos).getBlock().getAmbientOcclusionLightValue();
            float fourthSideAo = blockAccessIn.getBlockState(fourthSidePos).getBlock().getAmbientOcclusionLightValue();
            boolean isTranslucent = blockAccessIn.getBlockState(firstSidePos.offset(facingIn)).getBlock().isTranslucent();
            boolean isSecondSideTranslucent = blockAccessIn.getBlockState(secondSidePos.offset(facingIn)).getBlock().isTranslucent();
            boolean isThirdSideTranslucent = blockAccessIn.getBlockState(thirdSidePos.offset(facingIn)).getBlock().isTranslucent();
            boolean isFourthSideTranslucent = blockAccessIn.getBlockState(fourthSidePos.offset(facingIn)).getBlock().isTranslucent();
            float firstThirdDiagonalAo;
            int firstThirdDiagonalBrightness;

            if (!isThirdSideTranslucent && !isTranslucent)
            {
                firstThirdDiagonalAo = ambientOcclusionLightValue;
                firstThirdDiagonalBrightness = mixedBrightness;
            }
            else
            {
                BlockPos firstThirdDiagonalPos = firstSidePos.offset(blockmodelrenderer$enumneighborinfo.corners[2]);
                firstThirdDiagonalAo = blockAccessIn.getBlockState(firstThirdDiagonalPos).getBlock().getAmbientOcclusionLightValue();
                firstThirdDiagonalBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, firstThirdDiagonalPos);
            }

            float firstFourthDiagonalAo;
            int firstFourthDiagonalBrightness;

            if (!isFourthSideTranslucent && !isTranslucent)
            {
                firstFourthDiagonalAo = ambientOcclusionLightValue;
                firstFourthDiagonalBrightness = mixedBrightness;
            }
            else
            {
                BlockPos firstFourthDiagonalPos = firstSidePos.offset(blockmodelrenderer$enumneighborinfo.corners[3]);
                firstFourthDiagonalAo = blockAccessIn.getBlockState(firstFourthDiagonalPos).getBlock().getAmbientOcclusionLightValue();
                firstFourthDiagonalBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, firstFourthDiagonalPos);
            }

            float secondThirdDiagonalAo;
            int secondThirdDiagonalBrightness;

            if (!isThirdSideTranslucent && !isSecondSideTranslucent)
            {
                secondThirdDiagonalAo = secondSideAo;
                secondThirdDiagonalBrightness = secondSideBrightness;
            }
            else
            {
                BlockPos secondThirdDiagonalPos = secondSidePos.offset(blockmodelrenderer$enumneighborinfo.corners[2]);
                secondThirdDiagonalAo = blockAccessIn.getBlockState(secondThirdDiagonalPos).getBlock().getAmbientOcclusionLightValue();
                secondThirdDiagonalBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, secondThirdDiagonalPos);
            }

            float secondFourthDiagonalAo;
            int secondFourthDiagonalBrightness;

            if (!isFourthSideTranslucent && !isSecondSideTranslucent)
            {
                secondFourthDiagonalAo = secondSideAo;
                secondFourthDiagonalBrightness = secondSideBrightness;
            }
            else
            {
                BlockPos secondFourthDiagonalPos = secondSidePos.offset(blockmodelrenderer$enumneighborinfo.corners[3]);
                secondFourthDiagonalAo = blockAccessIn.getBlockState(secondFourthDiagonalPos).getBlock().getAmbientOcclusionLightValue();
                secondFourthDiagonalBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, secondFourthDiagonalPos);
            }

            int centerBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, blockPosIn);

            if (boundsFlags.get(0) || !blockAccessIn.getBlockState(blockPosIn.offset(facingIn)).getBlock().isOpaqueCube())
            {
                centerBrightness = blockIn.getMixedBrightnessForBlock(blockAccessIn, blockPosIn.offset(facingIn));
            }

            float centerAo = boundsFlags.get(0)
                       ? blockAccessIn.getBlockState(blockPos).getBlock().getAmbientOcclusionLightValue()
                       : blockAccessIn.getBlockState(blockPosIn).getBlock().getAmbientOcclusionLightValue();
            BlockModelRenderer.VertexTranslations blockmodelrenderer$vertextranslations = BlockModelRenderer.VertexTranslations.getVertexTranslations(facingIn);

            if (boundsFlags.get(1) && blockmodelrenderer$enumneighborinfo.doNonCubicWeight)
            {
                float firstCornerAo = (fourthSideAo + ambientOcclusionLightValue + firstFourthDiagonalAo + centerAo) * 0.25F;
                float secondCornerAo = (thirdSideAo + ambientOcclusionLightValue + firstThirdDiagonalAo + centerAo) * 0.25F;
                float thirdCornerAo = (thirdSideAo + secondSideAo + secondThirdDiagonalAo + centerAo) * 0.25F;
                float fourthCornerAo = (fourthSideAo + secondSideAo + secondFourthDiagonalAo + centerAo) * 0.25F;
                float firstVertexFirstCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert0Weights[0].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert0Weights[1].shape];
                float firstVertexSecondCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert0Weights[2].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert0Weights[3].shape];
                float firstVertexThirdCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert0Weights[4].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert0Weights[5].shape];
                float firstVertexFourthCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert0Weights[6].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert0Weights[7].shape];
                float secondVertexFirstCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert1Weights[0].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert1Weights[1].shape];
                float secondVertexSecondCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert1Weights[2].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert1Weights[3].shape];
                float secondVertexThirdCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert1Weights[4].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert1Weights[5].shape];
                float secondVertexFourthCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert1Weights[6].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert1Weights[7].shape];
                float thirdVertexFirstCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert2Weights[0].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert2Weights[1].shape];
                float thirdVertexSecondCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert2Weights[2].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert2Weights[3].shape];
                float thirdVertexThirdCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert2Weights[4].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert2Weights[5].shape];
                float thirdVertexFourthCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert2Weights[6].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert2Weights[7].shape];
                float fourthVertexFirstCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert3Weights[0].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert3Weights[1].shape];
                float fourthVertexSecondCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert3Weights[2].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert3Weights[3].shape];
                float fourthVertexThirdCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert3Weights[4].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert3Weights[5].shape];
                float fourthVertexFourthCornerWeight = quadBounds[blockmodelrenderer$enumneighborinfo.vert3Weights[6].shape]
                            * quadBounds[blockmodelrenderer$enumneighborinfo.vert3Weights[7].shape];
                this.vertexColorMultiplier[blockmodelrenderer$vertextranslations.vert0] = firstCornerAo * firstVertexFirstCornerWeight + secondCornerAo * firstVertexSecondCornerWeight + thirdCornerAo * firstVertexThirdCornerWeight + fourthCornerAo * firstVertexFourthCornerWeight;
                this.vertexColorMultiplier[blockmodelrenderer$vertextranslations.vert1] = firstCornerAo * secondVertexFirstCornerWeight + secondCornerAo * secondVertexSecondCornerWeight + thirdCornerAo * secondVertexThirdCornerWeight + fourthCornerAo * secondVertexFourthCornerWeight;
                this.vertexColorMultiplier[blockmodelrenderer$vertextranslations.vert2] = firstCornerAo * thirdVertexFirstCornerWeight + secondCornerAo * thirdVertexSecondCornerWeight + thirdCornerAo * thirdVertexThirdCornerWeight + fourthCornerAo * thirdVertexFourthCornerWeight;
                this.vertexColorMultiplier[blockmodelrenderer$vertextranslations.vert3] = firstCornerAo * fourthVertexFirstCornerWeight + secondCornerAo * fourthVertexSecondCornerWeight + thirdCornerAo * fourthVertexThirdCornerWeight + fourthCornerAo * fourthVertexFourthCornerWeight;
                int aoBrightness = this.getAoBrightness(fourthSideBrightness, mixedBrightness, firstFourthDiagonalBrightness, centerBrightness);
                int secondCornerBrightness = this.getAoBrightness(thirdSideBrightness, mixedBrightness, firstThirdDiagonalBrightness, centerBrightness);
                int thirdCornerBrightness = this.getAoBrightness(thirdSideBrightness, secondSideBrightness, secondThirdDiagonalBrightness, centerBrightness);
                int fourthCornerBrightness = this.getAoBrightness(fourthSideBrightness, secondSideBrightness, secondFourthDiagonalBrightness, centerBrightness);
                this.vertexBrightness[blockmodelrenderer$vertextranslations.vert0] = this.getVertexBrightness(aoBrightness, secondCornerBrightness, thirdCornerBrightness, fourthCornerBrightness, firstVertexFirstCornerWeight, firstVertexSecondCornerWeight, firstVertexThirdCornerWeight, firstVertexFourthCornerWeight);
                this.vertexBrightness[blockmodelrenderer$vertextranslations.vert1] = this.getVertexBrightness(aoBrightness, secondCornerBrightness, thirdCornerBrightness, fourthCornerBrightness, secondVertexFirstCornerWeight, secondVertexSecondCornerWeight, secondVertexThirdCornerWeight, secondVertexFourthCornerWeight);
                this.vertexBrightness[blockmodelrenderer$vertextranslations.vert2] = this.getVertexBrightness(aoBrightness, secondCornerBrightness, thirdCornerBrightness, fourthCornerBrightness, thirdVertexFirstCornerWeight, thirdVertexSecondCornerWeight, thirdVertexThirdCornerWeight, thirdVertexFourthCornerWeight);
                this.vertexBrightness[blockmodelrenderer$vertextranslations.vert3] = this.getVertexBrightness(aoBrightness, secondCornerBrightness, thirdCornerBrightness, fourthCornerBrightness, fourthVertexFirstCornerWeight, fourthVertexSecondCornerWeight, fourthVertexThirdCornerWeight, fourthVertexFourthCornerWeight);
            }
            else
            {
                float firstVertexShade = (fourthSideAo + ambientOcclusionLightValue + firstFourthDiagonalAo + centerAo) * 0.25F;
                float secondVertexShade = (thirdSideAo + ambientOcclusionLightValue + firstThirdDiagonalAo + centerAo) * 0.25F;
                float thirdVertexShade = (thirdSideAo + secondSideAo + secondThirdDiagonalAo + centerAo) * 0.25F;
                float fourthVertexShade = (fourthSideAo + secondSideAo + secondFourthDiagonalAo + centerAo) * 0.25F;
                this.vertexBrightness[blockmodelrenderer$vertextranslations.vert0] = this.getAoBrightness(fourthSideBrightness, mixedBrightness, firstFourthDiagonalBrightness, centerBrightness);
                this.vertexBrightness[blockmodelrenderer$vertextranslations.vert1] = this.getAoBrightness(thirdSideBrightness, mixedBrightness, firstThirdDiagonalBrightness, centerBrightness);
                this.vertexBrightness[blockmodelrenderer$vertextranslations.vert2] = this.getAoBrightness(thirdSideBrightness, secondSideBrightness, secondThirdDiagonalBrightness, centerBrightness);
                this.vertexBrightness[blockmodelrenderer$vertextranslations.vert3] = this.getAoBrightness(fourthSideBrightness, secondSideBrightness, secondFourthDiagonalBrightness, centerBrightness);
                this.vertexColorMultiplier[blockmodelrenderer$vertextranslations.vert0] = firstVertexShade;
                this.vertexColorMultiplier[blockmodelrenderer$vertextranslations.vert1] = secondVertexShade;
                this.vertexColorMultiplier[blockmodelrenderer$vertextranslations.vert2] = thirdVertexShade;
                this.vertexColorMultiplier[blockmodelrenderer$vertextranslations.vert3] = fourthVertexShade;
            }
        }

        private int getAoBrightness(int br1, int br2, int br3, int br4)
        {
            if (br1 == 0)
            {
                br1 = br4;
            }

            if (br2 == 0)
            {
                br2 = br4;
            }

            if (br3 == 0)
            {
                br3 = br4;
            }

            return br1 + br2 + br3 + br4 >> 2 & 16711935;
        }

        private int getVertexBrightness(
            int b1, int b2, int b3, int b4, float w1, float w2, float w3, float w4
        )
        {
            int skyLight = (int)(
                        (b1 >> 16 & 0xFF) * w1
                        + (b2 >> 16 & 0xFF) * w2
                        + (b3 >> 16 & 0xFF) * w3
                        + (b4 >> 16 & 0xFF) * w4
                    )
                    & 0xFF;
            int blockLight = (int)(
                        (b1 & 0xFF) * w1
                        + (b2 & 0xFF) * w2
                        + (b3 & 0xFF) * w3
                        + (b4 & 0xFF) * w4
                    )
                    & 0xFF;
            return skyLight << 16 | blockLight;
        }
    }

    public enum EnumNeighborInfo
    {
        DOWN(
            new EnumFacing[]{EnumFacing.WEST, EnumFacing.EAST, EnumFacing.NORTH, EnumFacing.SOUTH},
            0.5F,
            false,
            new BlockModelRenderer.Orientation[0],
            new BlockModelRenderer.Orientation[0],
            new BlockModelRenderer.Orientation[0],
            new BlockModelRenderer.Orientation[0]
        ),
        UP(
            new EnumFacing[]{EnumFacing.EAST, EnumFacing.WEST, EnumFacing.NORTH, EnumFacing.SOUTH},
            1.0F,
            false,
            new BlockModelRenderer.Orientation[0],
            new BlockModelRenderer.Orientation[0],
            new BlockModelRenderer.Orientation[0],
            new BlockModelRenderer.Orientation[0]
        ),
        NORTH(
            new EnumFacing[]{EnumFacing.UP, EnumFacing.DOWN, EnumFacing.EAST, EnumFacing.WEST},
            0.8F,
            true,
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.FLIP_WEST,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.WEST,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.WEST,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.FLIP_WEST
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.FLIP_EAST,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.EAST,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.EAST,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.FLIP_EAST
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.FLIP_EAST,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.EAST,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.EAST,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.FLIP_EAST
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.FLIP_WEST,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.WEST,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.WEST,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.FLIP_WEST
            }
        ),
        SOUTH(
            new EnumFacing[]{EnumFacing.WEST, EnumFacing.EAST, EnumFacing.DOWN, EnumFacing.UP},
            0.8F,
            true,
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.FLIP_WEST,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.FLIP_WEST,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.WEST,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.WEST
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.FLIP_WEST,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.FLIP_WEST,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.WEST,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.WEST
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.FLIP_EAST,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.FLIP_EAST,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.EAST,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.EAST
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.FLIP_EAST,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.FLIP_EAST,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.EAST,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.EAST
            }
        ),
        WEST(
            new EnumFacing[]{EnumFacing.UP, EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH},
            0.6F,
            true,
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.SOUTH,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.FLIP_SOUTH,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.FLIP_SOUTH,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.SOUTH
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.NORTH,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.FLIP_NORTH,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.FLIP_NORTH,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.NORTH
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.NORTH,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.FLIP_NORTH,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.FLIP_NORTH,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.NORTH
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.SOUTH,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.FLIP_SOUTH,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.FLIP_SOUTH,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.SOUTH
            }
        ),
        EAST(
            new EnumFacing[]{EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH},
            0.6F,
            true,
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.SOUTH,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.FLIP_SOUTH,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.FLIP_SOUTH,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.SOUTH
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.NORTH,
                BlockModelRenderer.Orientation.FLIP_DOWN,
                BlockModelRenderer.Orientation.FLIP_NORTH,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.FLIP_NORTH,
                BlockModelRenderer.Orientation.DOWN,
                BlockModelRenderer.Orientation.NORTH
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.NORTH,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.FLIP_NORTH,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.FLIP_NORTH,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.NORTH
            },
            new BlockModelRenderer.Orientation[]{
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.SOUTH,
                BlockModelRenderer.Orientation.FLIP_UP,
                BlockModelRenderer.Orientation.FLIP_SOUTH,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.FLIP_SOUTH,
                BlockModelRenderer.Orientation.UP,
                BlockModelRenderer.Orientation.SOUTH
            }
        );

        protected final EnumFacing[] corners;
        protected final float shadeWeight;
        protected final boolean doNonCubicWeight;
        protected final BlockModelRenderer.Orientation[] vert0Weights;
        protected final BlockModelRenderer.Orientation[] vert1Weights;
        protected final BlockModelRenderer.Orientation[] vert2Weights;
        protected final BlockModelRenderer.Orientation[] vert3Weights;
        private static final BlockModelRenderer.EnumNeighborInfo[] VALUES = new BlockModelRenderer.EnumNeighborInfo[6];

        EnumNeighborInfo(
            EnumFacing[] cornersIn,
            float brightness,
            boolean doNonCubicWeightIn,
            BlockModelRenderer.Orientation[] vert0WeightsIn,
            BlockModelRenderer.Orientation[] vert1WeightsIn,
            BlockModelRenderer.Orientation[] vert2WeightsIn,
            BlockModelRenderer.Orientation[] vert3WeightsIn
        )
        {
            this.corners = cornersIn;
            this.shadeWeight = brightness;
            this.doNonCubicWeight = doNonCubicWeightIn;
            this.vert0Weights = vert0WeightsIn;
            this.vert1Weights = vert1WeightsIn;
            this.vert2Weights = vert2WeightsIn;
            this.vert3Weights = vert3WeightsIn;
        }

        public static BlockModelRenderer.EnumNeighborInfo getNeighbourInfo(EnumFacing facing)
        {
            return VALUES[facing.getIndex()];
        }

        static {
            VALUES[EnumFacing.DOWN.getIndex()] = DOWN;
            VALUES[EnumFacing.UP.getIndex()] = UP;
            VALUES[EnumFacing.NORTH.getIndex()] = NORTH;
            VALUES[EnumFacing.SOUTH.getIndex()] = SOUTH;
            VALUES[EnumFacing.WEST.getIndex()] = WEST;
            VALUES[EnumFacing.EAST.getIndex()] = EAST;
        }
    }

    public enum Orientation
    {
        DOWN(EnumFacing.DOWN, false),
        UP(EnumFacing.UP, false),
        NORTH(EnumFacing.NORTH, false),
        SOUTH(EnumFacing.SOUTH, false),
        WEST(EnumFacing.WEST, false),
        EAST(EnumFacing.EAST, false),
        FLIP_DOWN(EnumFacing.DOWN, true),
        FLIP_UP(EnumFacing.UP, true),
        FLIP_NORTH(EnumFacing.NORTH, true),
        FLIP_SOUTH(EnumFacing.SOUTH, true),
        FLIP_WEST(EnumFacing.WEST, true),
        FLIP_EAST(EnumFacing.EAST, true);

        protected final int shape;

        Orientation(EnumFacing facingIn, boolean flip)
        {
            this.shape = facingIn.getIndex() + (flip ? EnumFacing.values().length : 0);
        }
    }

    enum VertexTranslations
    {
        DOWN(0, 1, 2, 3),
        UP(2, 3, 0, 1),
        NORTH(3, 0, 1, 2),
        SOUTH(0, 1, 2, 3),
        WEST(3, 0, 1, 2),
        EAST(1, 2, 3, 0);

        private final int vert0;
        private final int vert1;
        private final int vert2;
        private final int vert3;
        private static final BlockModelRenderer.VertexTranslations[] VALUES = new BlockModelRenderer.VertexTranslations[6];

        VertexTranslations(int vert0In, int vert1In, int vert2In, int vert3In)
        {
            this.vert0 = vert0In;
            this.vert1 = vert1In;
            this.vert2 = vert2In;
            this.vert3 = vert3In;
        }

        public static BlockModelRenderer.VertexTranslations getVertexTranslations(EnumFacing facingIn)
        {
            return VALUES[facingIn.getIndex()];
        }

        static {
            VALUES[EnumFacing.DOWN.getIndex()] = DOWN;
            VALUES[EnumFacing.UP.getIndex()] = UP;
            VALUES[EnumFacing.NORTH.getIndex()] = NORTH;
            VALUES[EnumFacing.SOUTH.getIndex()] = SOUTH;
            VALUES[EnumFacing.WEST.getIndex()] = WEST;
            VALUES[EnumFacing.EAST.getIndex()] = EAST;
        }
    }
}
