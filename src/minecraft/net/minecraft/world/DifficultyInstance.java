package net.minecraft.world;

import net.minecraft.util.MathHelper;

public class DifficultyInstance
{
    private final EnumDifficulty worldDifficulty;
    private final float additionalDifficulty;

    public DifficultyInstance(EnumDifficulty worldDifficulty, long worldTime, long chunkInhabitedTime, float moonPhaseFactor)
    {
        this.worldDifficulty = worldDifficulty;
        this.additionalDifficulty = this.calculateAdditionalDifficulty(worldDifficulty, worldTime, chunkInhabitedTime, moonPhaseFactor);
    }

    public float getAdditionalDifficulty()
    {
        return this.additionalDifficulty;
    }

    public float getClampedAdditionalDifficulty()
    {
        if (this.additionalDifficulty < 2.0F)
        {
            return 0.0F;
        }
        else
        {
            return this.additionalDifficulty > 4.0F ? 1.0F : (this.additionalDifficulty - 2.0F) / 2.0F;
        }
    }

    private float calculateAdditionalDifficulty(EnumDifficulty difficulty, long worldTime, long chunkInhabitedTime, float moonPhaseFactor)
    {
        if (difficulty == EnumDifficulty.PEACEFUL)
        {
            return 0.0F;
        }

        boolean isHard = difficulty == EnumDifficulty.HARD;
        float difficultyMultiplier = 0.75F;
        float worldTimeFactor = MathHelper.clamp_float(((float)worldTime + -72000.0F) / 1440000.0F, 0.0F, 1.0F) * 0.25F;
        difficultyMultiplier += worldTimeFactor;
        float regionalFactor = 0.0F;
        regionalFactor += MathHelper.clamp_float((float)chunkInhabitedTime / 3600000.0F, 0.0F, 1.0F) * (isHard ? 1.0F : 0.75F);
        regionalFactor += MathHelper.clamp_float(moonPhaseFactor * 0.25F, 0.0F, worldTimeFactor);

        if (difficulty == EnumDifficulty.EASY)
        {
            regionalFactor *= 0.5F;
        }

        difficultyMultiplier += regionalFactor;
        return difficulty.getDifficultyId() * difficultyMultiplier;
    }
}
