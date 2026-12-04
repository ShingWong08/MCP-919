package net.minecraft.world.gen.layer;

public class GenLayerFuzzyZoom extends GenLayerZoom
{
    public GenLayerFuzzyZoom(long layerSeed, GenLayer genLayer)
    {
        super(layerSeed, genLayer);
    }

    @Override
    protected int selectModeOrRandom(int topLeft, int topRight, int bottomLeft, int bottomRight)
    {
        return this.selectRandom(topLeft, topRight, bottomLeft, bottomRight);
    }
}
