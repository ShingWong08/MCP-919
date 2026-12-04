package net.minecraft.util;

import net.minecraft.client.Minecraft;

public class Timer
{
    float ticksPerSecond;
    private double lastHRTime;
    public int elapsedTicks;
    public float renderPartialTicks;
    public float timerSpeed = 1.0F;
    public float elapsedPartialTicks;
    private long lastSyncSysClock;
    private long lastSyncHRClock;
    private long counter;
    private double timeSyncAdjustment = 1.0;

    public Timer(float tps)
    {
        this.ticksPerSecond = tps;
        this.lastSyncSysClock = Minecraft.getSystemTime();
        this.lastSyncHRClock = System.nanoTime() / 1000000L;
    }

    public void updateTimer()
    {
        long systemTime = Minecraft.getSystemTime();
        long sysClockDelta = systemTime - this.lastSyncSysClock;
        long lastSyncHRClock = System.nanoTime() / 1000000L;
        double lastHRTime = lastSyncHRClock / 1000.0;

        if (sysClockDelta <= 1000L && sysClockDelta >= 0L)
        {
            this.counter += sysClockDelta;

            if (this.counter > 1000L)
            {
                long hrClockDelta = lastSyncHRClock - this.lastSyncHRClock;
                double clockRatio = (double)this.counter / hrClockDelta;
                this.timeSyncAdjustment = this.timeSyncAdjustment + (clockRatio - this.timeSyncAdjustment) * 0.2F;
                this.lastSyncHRClock = lastSyncHRClock;
                this.counter = 0L;
            }

            if (this.counter < 0L)
            {
                this.lastSyncHRClock = lastSyncHRClock;
            }
        }
        else
        {
            this.lastHRTime = lastHRTime;
        }

        this.lastSyncSysClock = systemTime;
        double elapsedSeconds = (lastHRTime - this.lastHRTime) * this.timeSyncAdjustment;
        this.lastHRTime = lastHRTime;
        elapsedSeconds = MathHelper.clamp_double(elapsedSeconds, 0.0, 1.0);
        this.elapsedPartialTicks = (float)(this.elapsedPartialTicks + elapsedSeconds * this.timerSpeed * this.ticksPerSecond);
        this.elapsedTicks = (int)this.elapsedPartialTicks;
        this.elapsedPartialTicks = this.elapsedPartialTicks - this.elapsedTicks;

        if (this.elapsedTicks > 10)
        {
            this.elapsedTicks = 10;
        }

        this.renderPartialTicks = this.elapsedPartialTicks;
    }
}
