package net.minecraft.client.resources.model;

import com.google.common.collect.ComparisonChain;
import com.google.common.collect.Lists;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.WeightedRandom;

public class WeightedBakedModel implements IBakedModel
{
    private final int totalWeight;
    private final List<WeightedBakedModel.MyWeighedRandomItem> models;
    private final IBakedModel baseModel;

    public WeightedBakedModel(List<WeightedBakedModel.MyWeighedRandomItem> modelsIn)
    {
        this.models = modelsIn;
        this.totalWeight = WeightedRandom.getTotalWeight(modelsIn);
        this.baseModel = modelsIn.get(0).model;
    }

    @Override
    public List<BakedQuad> getFaceQuads(EnumFacing facing)
    {
        return this.baseModel.getFaceQuads(facing);
    }

    @Override
    public List<BakedQuad> getGeneralQuads()
    {
        return this.baseModel.getGeneralQuads();
    }

    @Override
    public boolean isAmbientOcclusion()
    {
        return this.baseModel.isAmbientOcclusion();
    }

    @Override
    public boolean isGui3d()
    {
        return this.baseModel.isGui3d();
    }

    @Override
    public boolean isBuiltInRenderer()
    {
        return this.baseModel.isBuiltInRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleTexture()
    {
        return this.baseModel.getParticleTexture();
    }

    @Override
    public ItemCameraTransforms getItemCameraTransforms()
    {
        return this.baseModel.getItemCameraTransforms();
    }

    public IBakedModel getAlternativeModel(long positionRandom)
    {
        return WeightedRandom.getRandomItem(this.models, Math.abs((int)positionRandom >> 16) % this.totalWeight).model;
    }

    public static class Builder
    {
        private List<WeightedBakedModel.MyWeighedRandomItem> listItems = Lists.newArrayList();

        public WeightedBakedModel.Builder add(IBakedModel model, int weight)
        {
            this.listItems.add(new WeightedBakedModel.MyWeighedRandomItem(model, weight));
            return this;
        }

        public WeightedBakedModel build()
        {
            Collections.sort(this.listItems);
            return new WeightedBakedModel(this.listItems);
        }

        public IBakedModel first()
        {
            return this.listItems.get(0).model;
        }
    }

    static class MyWeighedRandomItem extends WeightedRandom.Item implements Comparable<WeightedBakedModel.MyWeighedRandomItem>
    {
        protected final IBakedModel model;

        public MyWeighedRandomItem(IBakedModel bakedModel, int itemWeightIn)
        {
            super(itemWeightIn);
            this.model = bakedModel;
        }

        public int compareTo(WeightedBakedModel.MyWeighedRandomItem p_compareTo_1_)
        {
            return ComparisonChain.start()
                   .compare(p_compareTo_1_.itemWeight, this.itemWeight)
                   .compare(this.getCountQuads(), p_compareTo_1_.getCountQuads())
                   .result();
        }

        protected int getCountQuads()
        {
            int size = this.model.getGeneralQuads().size();

            for (EnumFacing facing : EnumFacing.values())
            {
                size += this.model.getFaceQuads(facing).size();
            }

            return size;
        }

        @Override
        public String toString()
        {
            return "MyWeighedRandomItem{weight=" + this.itemWeight + ", model=" + this.model + '}';
        }
    }
}
