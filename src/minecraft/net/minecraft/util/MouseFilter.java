package net.minecraft.util;

public class MouseFilter
{
    private float targetValue;
    private float remainingValue;
    private float lastAmount;

    public float smooth(float delta, float smoothFactor)
    {
        this.targetValue += delta;
        delta = (this.targetValue - this.remainingValue) * smoothFactor;
        this.lastAmount = this.lastAmount + (delta - this.lastAmount) * 0.5F;

        if (delta > 0.0F && delta > this.lastAmount || delta < 0.0F && delta < this.lastAmount)
        {
            delta = this.lastAmount;
        }

        this.remainingValue += delta;
        return delta;
    }

    public void reset()
    {
        this.targetValue = 0.0F;
        this.remainingValue = 0.0F;
        this.lastAmount = 0.0F;
    }
}
