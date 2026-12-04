package net.minecraft.client.renderer;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;

public class BlockFluidRenderer
{
    private TextureAtlasSprite[] atlasSpritesLava = new TextureAtlasSprite[2];
    private TextureAtlasSprite[] atlasSpritesWater = new TextureAtlasSprite[2];

    public BlockFluidRenderer()
    {
        this.initAtlasSprites();
    }

    protected void initAtlasSprites()
    {
        TextureMap textureMapBlocks = Minecraft.getMinecraft().getTextureMapBlocks();
        this.atlasSpritesLava[0] = textureMapBlocks.getAtlasSprite("minecraft:blocks/lava_still");
        this.atlasSpritesLava[1] = textureMapBlocks.getAtlasSprite("minecraft:blocks/lava_flow");
        this.atlasSpritesWater[0] = textureMapBlocks.getAtlasSprite("minecraft:blocks/water_still");
        this.atlasSpritesWater[1] = textureMapBlocks.getAtlasSprite("minecraft:blocks/water_flow");
    }

    public boolean renderFluid(IBlockAccess blockAccess, IBlockState blockStateIn, BlockPos blockPosIn, WorldRenderer worldRendererIn)
    {
        BlockLiquid blockLiquid = (BlockLiquid)blockStateIn.getBlock();
        blockLiquid.setBlockBoundsBasedOnState(blockAccess, blockPosIn);
        TextureAtlasSprite[] textureAtlasSprites = blockLiquid.getMaterial() == Material.lava ? this.atlasSpritesLava : this.atlasSpritesWater;
        int fluidColor = blockLiquid.colorMultiplier(blockAccess, blockPosIn);
        float fluidRed = (fluidColor >> 16 & 0xFF) / 255.0F;
        float fluidGreen = (fluidColor >> 8 & 0xFF) / 255.0F;
        float fluidBlue = (fluidColor & 0xFF) / 255.0F;
        boolean shouldSideBeRendered = blockLiquid.shouldSideBeRendered(blockAccess, blockPosIn.up(), EnumFacing.UP);
        boolean shouldRenderBottom = blockLiquid.shouldSideBeRendered(blockAccess, blockPosIn.down(), EnumFacing.DOWN);
        boolean[] booleans = new boolean[]
        {
            blockLiquid.shouldSideBeRendered(blockAccess, blockPosIn.north(), EnumFacing.NORTH),
            blockLiquid.shouldSideBeRendered(blockAccess, blockPosIn.south(), EnumFacing.SOUTH),
            blockLiquid.shouldSideBeRendered(blockAccess, blockPosIn.west(), EnumFacing.WEST),
            blockLiquid.shouldSideBeRendered(blockAccess, blockPosIn.east(), EnumFacing.EAST)
        };

        if (!shouldSideBeRendered && !shouldRenderBottom && !booleans[0] && !booleans[1] && !booleans[2] && !booleans[3])
        {
            return false;
        }

        boolean hasRendered = false;
        float red = 0.5F;
        float topShade = 1.0F;
        float northSouthShade = 0.8F;
        float eastWestShade = 0.6F;
        Material material = blockLiquid.getMaterial();
        float fluidHeight = this.getFluidHeight(blockAccess, blockPosIn, material);
        float heightSouthWest = this.getFluidHeight(blockAccess, blockPosIn.south(), material);
        float heightSouthEast = this.getFluidHeight(blockAccess, blockPosIn.east().south(), material);
        float heightNorthEast = this.getFluidHeight(blockAccess, blockPosIn.east(), material);
        double x = blockPosIn.getX();
        double y = blockPosIn.getY();
        double z = blockPosIn.getZ();
        float edgeInset = 0.001F;

        if (shouldSideBeRendered)
        {
            hasRendered = true;
            TextureAtlasSprite textureAtlasSprite = textureAtlasSprites[0];
            float flowDirection = (float)BlockLiquid.getFlowDirection(blockAccess, blockPosIn, material);

            if (flowDirection > -999.0F)
            {
                textureAtlasSprite = textureAtlasSprites[1];
            }

            fluidHeight -= edgeInset;
            heightSouthWest -= edgeInset;
            heightSouthEast -= edgeInset;
            heightNorthEast -= edgeInset;
            float northWestU;
            float southWestU;
            float southEastU;
            float northEastU;
            float northWestV;
            float southWestV;
            float southEastV;
            float northEastV;

            if (flowDirection < -999.0F)
            {
                northWestU = textureAtlasSprite.getInterpolatedU(0.0);
                northWestV = textureAtlasSprite.getInterpolatedV(0.0);
                southWestU = northWestU;
                southWestV = textureAtlasSprite.getInterpolatedV(16.0);
                southEastU = textureAtlasSprite.getInterpolatedU(16.0);
                southEastV = southWestV;
                northEastU = southEastU;
                northEastV = northWestV;
            }
            else
            {
                float flowSin = MathHelper.sin(flowDirection) * 0.25F;
                float flowCos = MathHelper.cos(flowDirection) * 0.25F;
                float textureCenter = 8.0F;
                northWestU = textureAtlasSprite.getInterpolatedU(8.0F + (-flowCos - flowSin) * 16.0F);
                northWestV = textureAtlasSprite.getInterpolatedV(8.0F + (-flowCos + flowSin) * 16.0F);
                southWestU = textureAtlasSprite.getInterpolatedU(8.0F + (-flowCos + flowSin) * 16.0F);
                southWestV = textureAtlasSprite.getInterpolatedV(8.0F + (flowCos + flowSin) * 16.0F);
                southEastU = textureAtlasSprite.getInterpolatedU(8.0F + (flowCos + flowSin) * 16.0F);
                southEastV = textureAtlasSprite.getInterpolatedV(8.0F + (flowCos - flowSin) * 16.0F);
                northEastU = textureAtlasSprite.getInterpolatedU(8.0F + (flowCos - flowSin) * 16.0F);
                northEastV = textureAtlasSprite.getInterpolatedV(8.0F + (-flowCos - flowSin) * 16.0F);
            }

            int mixedBrightness = blockLiquid.getMixedBrightnessForBlock(blockAccess, blockPosIn);
            int topSkyLight = mixedBrightness >> 16 & 65535;
            int topBlockLight = mixedBrightness & 65535;
            float topRed = topShade * fluidRed;
            float green = topShade * fluidGreen;
            float blue = topShade * fluidBlue;
            worldRendererIn.pos(x + 0.0, y + fluidHeight, z + 0.0)
            .color(topRed, green, blue, 1.0F)
            .tex(northWestU, northWestV)
            .lightmap(topSkyLight, topBlockLight)
            .endVertex();
            worldRendererIn.pos(x + 0.0, y + heightSouthWest, z + 1.0)
            .color(topRed, green, blue, 1.0F)
            .tex(southWestU, southWestV)
            .lightmap(topSkyLight, topBlockLight)
            .endVertex();
            worldRendererIn.pos(x + 1.0, y + heightSouthEast, z + 1.0)
            .color(topRed, green, blue, 1.0F)
            .tex(southEastU, southEastV)
            .lightmap(topSkyLight, topBlockLight)
            .endVertex();
            worldRendererIn.pos(x + 1.0, y + heightNorthEast, z + 0.0)
            .color(topRed, green, blue, 1.0F)
            .tex(northEastU, northEastV)
            .lightmap(topSkyLight, topBlockLight)
            .endVertex();

            if (blockLiquid.shouldRenderSides(blockAccess, blockPosIn.up()))
            {
                worldRendererIn.pos(x + 0.0, y + fluidHeight, z + 0.0)
                .color(topRed, green, blue, 1.0F)
                .tex(northWestU, northWestV)
                .lightmap(topSkyLight, topBlockLight)
                .endVertex();
                worldRendererIn.pos(x + 1.0, y + heightNorthEast, z + 0.0)
                .color(topRed, green, blue, 1.0F)
                .tex(northEastU, northEastV)
                .lightmap(topSkyLight, topBlockLight)
                .endVertex();
                worldRendererIn.pos(x + 1.0, y + heightSouthEast, z + 1.0)
                .color(topRed, green, blue, 1.0F)
                .tex(southEastU, southEastV)
                .lightmap(topSkyLight, topBlockLight)
                .endVertex();
                worldRendererIn.pos(x + 0.0, y + heightSouthWest, z + 1.0)
                .color(topRed, green, blue, 1.0F)
                .tex(southWestU, southWestV)
                .lightmap(topSkyLight, topBlockLight)
                .endVertex();
            }
        }

        if (shouldRenderBottom)
        {
            float minU = textureAtlasSprites[0].getMinU();
            float maxU = textureAtlasSprites[0].getMaxU();
            float minV = textureAtlasSprites[0].getMinV();
            float maxV = textureAtlasSprites[0].getMaxV();
            int bottomBrightness = blockLiquid.getMixedBrightnessForBlock(blockAccess, blockPosIn.down());
            int bottomSkyLight = bottomBrightness >> 16 & 65535;
            int bottomBlockLight = bottomBrightness & 65535;
            worldRendererIn.pos(x, y, z + 1.0).color(red, red, red, 1.0F).tex(minU, maxV).lightmap(bottomSkyLight, bottomBlockLight).endVertex();
            worldRendererIn.pos(x, y, z).color(red, red, red, 1.0F).tex(minU, minV).lightmap(bottomSkyLight, bottomBlockLight).endVertex();
            worldRendererIn.pos(x + 1.0, y, z).color(red, red, red, 1.0F).tex(maxU, minV).lightmap(bottomSkyLight, bottomBlockLight).endVertex();
            worldRendererIn.pos(x + 1.0, y, z + 1.0).color(red, red, red, 1.0F).tex(maxU, maxV).lightmap(bottomSkyLight, bottomBlockLight).endVertex();
            hasRendered = true;
        }

        for (int index = 0; index < 4; index++)
        {
            int offsetX = 0;
            int offsetZ = 0;

            if (index == 0)
            {
                offsetZ--;
            }

            if (index == 1)
            {
                offsetZ++;
            }

            if (index == 2)
            {
                offsetX--;
            }

            if (index == 3)
            {
                offsetX++;
            }

            BlockPos blockPos = blockPosIn.add(offsetX, 0, offsetZ);
            TextureAtlasSprite flowingSprite = textureAtlasSprites[1];

            if (booleans[index])
            {
                float sideStartHeight;
                float sideEndHeight;
                double sideStartX;
                double sideStartZ;
                double sideEndX;
                double sideEndZ;

                if (index == 0)
                {
                    sideStartHeight = fluidHeight;
                    sideEndHeight = heightNorthEast;
                    sideStartX = x;
                    sideEndX = x + 1.0;
                    sideStartZ = z + edgeInset;
                    sideEndZ = z + edgeInset;
                }
                else if (index == 1)
                {
                    sideStartHeight = heightSouthEast;
                    sideEndHeight = heightSouthWest;
                    sideStartX = x + 1.0;
                    sideEndX = x;
                    sideStartZ = z + 1.0 - edgeInset;
                    sideEndZ = z + 1.0 - edgeInset;
                }
                else if (index == 2)
                {
                    sideStartHeight = heightSouthWest;
                    sideEndHeight = fluidHeight;
                    sideStartX = x + edgeInset;
                    sideEndX = x + edgeInset;
                    sideStartZ = z + 1.0;
                    sideEndZ = z;
                }
                else
                {
                    sideStartHeight = heightNorthEast;
                    sideEndHeight = heightSouthEast;
                    sideStartX = x + 1.0 - edgeInset;
                    sideEndX = x + 1.0 - edgeInset;
                    sideStartZ = z;
                    sideEndZ = z + 1.0;
                }

                hasRendered = true;
                float interpolatedU = flowingSprite.getInterpolatedU(0.0);
                float sideEndU = flowingSprite.getInterpolatedU(8.0);
                float interpolatedV = flowingSprite.getInterpolatedV((1.0F - sideStartHeight) * 16.0F * 0.5F);
                float sideEndTopV = flowingSprite.getInterpolatedV((1.0F - sideEndHeight) * 16.0F * 0.5F);
                float sideBottomV = flowingSprite.getInterpolatedV(8.0);
                int sideBrightness = blockLiquid.getMixedBrightnessForBlock(blockAccess, blockPos);
                int sideSkyLight = sideBrightness >> 16 & 65535;
                int sideBlockLight = sideBrightness & 65535;
                float sideShade = index < 2 ? northSouthShade : eastWestShade;
                float sideRed = topShade * sideShade * fluidRed;
                float sideGreen = topShade * sideShade * fluidGreen;
                float sideBlue = topShade * sideShade * fluidBlue;
                worldRendererIn.pos(sideStartX, y + sideStartHeight, sideStartZ).color(sideRed, sideGreen, sideBlue, 1.0F).tex(interpolatedU, interpolatedV).lightmap(sideSkyLight, sideBlockLight).endVertex();
                worldRendererIn.pos(sideEndX, y + sideEndHeight, sideEndZ).color(sideRed, sideGreen, sideBlue, 1.0F).tex(sideEndU, sideEndTopV).lightmap(sideSkyLight, sideBlockLight).endVertex();
                worldRendererIn.pos(sideEndX, y + 0.0, sideEndZ).color(sideRed, sideGreen, sideBlue, 1.0F).tex(sideEndU, sideBottomV).lightmap(sideSkyLight, sideBlockLight).endVertex();
                worldRendererIn.pos(sideStartX, y + 0.0, sideStartZ).color(sideRed, sideGreen, sideBlue, 1.0F).tex(interpolatedU, sideBottomV).lightmap(sideSkyLight, sideBlockLight).endVertex();
                worldRendererIn.pos(sideStartX, y + 0.0, sideStartZ).color(sideRed, sideGreen, sideBlue, 1.0F).tex(interpolatedU, sideBottomV).lightmap(sideSkyLight, sideBlockLight).endVertex();
                worldRendererIn.pos(sideEndX, y + 0.0, sideEndZ).color(sideRed, sideGreen, sideBlue, 1.0F).tex(sideEndU, sideBottomV).lightmap(sideSkyLight, sideBlockLight).endVertex();
                worldRendererIn.pos(sideEndX, y + sideEndHeight, sideEndZ).color(sideRed, sideGreen, sideBlue, 1.0F).tex(sideEndU, sideEndTopV).lightmap(sideSkyLight, sideBlockLight).endVertex();
                worldRendererIn.pos(sideStartX, y + sideStartHeight, sideStartZ).color(sideRed, sideGreen, sideBlue, 1.0F).tex(interpolatedU, interpolatedV).lightmap(sideSkyLight, sideBlockLight).endVertex();
            }
        }

        return hasRendered;
    }

    private float getFluidHeight(IBlockAccess blockAccess, BlockPos blockPosIn, Material blockMaterial)
    {
        int totalWeight = 0;
        float heightPercentSum = 0.0F;

        for (int index = 0; index < 4; index++)
        {
            BlockPos blockPos = blockPosIn.add(-(index & 1), 0, -(index >> 1 & 1));

            if (blockAccess.getBlockState(blockPos.up()).getBlock().getMaterial() == blockMaterial)
            {
                return 1.0F;
            }

            IBlockState blockState = blockAccess.getBlockState(blockPos);
            Material material = blockState.getBlock().getMaterial();

            if (material == blockMaterial)
            {
                int value = blockState.getValue(BlockLiquid.LEVEL);

                if (value >= 8 || value == 0)
                {
                    heightPercentSum += BlockLiquid.getLiquidHeightPercent(value) * 10.0F;
                    totalWeight += 10;
                }

                heightPercentSum += BlockLiquid.getLiquidHeightPercent(value);
                totalWeight++;
            }
            else if (!material.isSolid())
            {
                heightPercentSum++;
                totalWeight++;
            }
        }

        return 1.0F - heightPercentSum / totalWeight;
    }
}
