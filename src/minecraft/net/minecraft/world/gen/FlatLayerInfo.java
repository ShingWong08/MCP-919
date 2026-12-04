package net.minecraft.world.gen;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;

public class FlatLayerInfo
{
    private final int version;
    private IBlockState layerMaterial;
    private int layerCount = 1;
    private int layerMinimumY;

    public FlatLayerInfo(int layerCount, Block layerMaterialIn)
    {
        this(3, layerCount, layerMaterialIn);
    }

    public FlatLayerInfo(int version, int height, Block layerMaterialIn)
    {
        this.version = version;
        this.layerCount = height;
        this.layerMaterial = layerMaterialIn.getDefaultState();
    }

    public FlatLayerInfo(int version, int height, Block layerMaterialIn, int meta)
    {
        this(version, height, layerMaterialIn);
        this.layerMaterial = layerMaterialIn.getStateFromMeta(meta);
    }

    public int getLayerCount()
    {
        return this.layerCount;
    }

    public IBlockState getLayerMaterial()
    {
        return this.layerMaterial;
    }

    private Block getLayerMaterialBlock()
    {
        return this.layerMaterial.getBlock();
    }

    private int getFillBlockMeta()
    {
        return this.layerMaterial.getBlock().getMetaFromState(this.layerMaterial);
    }

    public int getMinY()
    {
        return this.layerMinimumY;
    }

    public void setMinY(int minY)
    {
        this.layerMinimumY = minY;
    }

    @Override
    public String toString()
    {
        String string;

        if (this.version >= 3)
        {
            ResourceLocation name = Block.blockRegistry.getNameForObject(this.getLayerMaterialBlock());
            string = name == null ? "null" : name.toString();

            if (this.layerCount > 1)
            {
                string = this.layerCount + "*" + string;
            }
        }
        else
        {
            string = Integer.toString(Block.getIdFromBlock(this.getLayerMaterialBlock()));

            if (this.layerCount > 1)
            {
                string = this.layerCount + "x" + string;
            }
        }

        int fillBlockMeta = this.getFillBlockMeta();

        if (fillBlockMeta > 0)
        {
            string = string + ":" + fillBlockMeta;
        }

        return string;
    }
}
