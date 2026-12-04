package net.minecraft.world;

public class ColorizerFoliage
{
    private static int[] foliageBuffer = new int[65536];

    public static void setFoliageBiomeColorizer(int[] foliageBufferIn)
    {
        foliageBuffer = foliageBufferIn;
    }

    public static int getFoliageColor(double temperature, double humidity)
    {
        humidity *= temperature;
        int temperatureIndex = (int)((1.0 - temperature) * 255.0);
        int humidityIndex = (int)((1.0 - humidity) * 255.0);
        return foliageBuffer[humidityIndex << 8 | temperatureIndex];
    }

    public static int getFoliageColorPine()
    {
        return 6396257;
    }

    public static int getFoliageColorBirch()
    {
        return 8431445;
    }

    public static int getFoliageColorBasic()
    {
        return 4764952;
    }
}
