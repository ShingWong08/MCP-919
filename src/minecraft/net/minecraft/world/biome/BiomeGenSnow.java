package net.minecraft.world.biome;

import java.util.Random;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenIcePath;
import net.minecraft.world.gen.feature.WorldGenIceSpike;
import net.minecraft.world.gen.feature.WorldGenTaiga2;

public class BiomeGenSnow extends BiomeGenBase
{
    private boolean superIcy;
    private WorldGenIceSpike iceSpike = new WorldGenIceSpike();
    private WorldGenIcePath icePatch = new WorldGenIcePath(4);

    public BiomeGenSnow(int id, boolean superIcy)
    {
        super(id);
        this.superIcy = superIcy;

        if (superIcy)
        {
            this.topBlock = Blocks.snow.getDefaultState();
        }

        this.spawnableCreatureList.clear();
    }

    @Override
    public void decorate(World worldIn, Random rand, BlockPos pos)
    {
        if (this.superIcy)
        {
            for (int index = 0; index < 3; index++)
            {
                int x = rand.nextInt(16) + 8;
                int z = rand.nextInt(16) + 8;
                this.iceSpike.generate(worldIn, rand, worldIn.getHeight(pos.add(x, 0, z)));
            }

            for (int icePatchAttempt = 0; icePatchAttempt < 2; icePatchAttempt++)
            {
                int icePatchX = rand.nextInt(16) + 8;
                int icePatchZ = rand.nextInt(16) + 8;
                this.icePatch.generate(worldIn, rand, worldIn.getHeight(pos.add(icePatchX, 0, icePatchZ)));
            }
        }

        super.decorate(worldIn, rand, pos);
    }

    @Override
    public WorldGenAbstractTree genBigTreeChance(Random rand)
    {
        return new WorldGenTaiga2(false);
    }

    @Override
    protected BiomeGenBase createMutatedBiome(int mutatedBiomeId)
    {
        BiomeGenBase biomeGenBase = new BiomeGenSnow(mutatedBiomeId, true)
        .setColorWithSecondary(13828095, true)
        .setBiomeName(this.biomeName + " Spikes")
        .setEnableSnow()
        .setTemperatureRainfall(0.0F, 0.5F)
        .setHeight(new BiomeGenBase.Height(this.minHeight + 0.1F, this.maxHeight + 0.1F));
        biomeGenBase.minHeight = this.minHeight + 0.3F;
        biomeGenBase.maxHeight = this.maxHeight + 0.4F;
        return biomeGenBase;
    }
}
