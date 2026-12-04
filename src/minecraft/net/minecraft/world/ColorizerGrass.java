package net.minecraft.world;

public class ColorizerGrass
{
    private static int[] grassBuffer = new int[65536];

    public static void setGrassBiomeColorizer(int[] grassBufferIn)
    {
        grassBuffer = grassBufferIn;
    }

    public static int getGrassColor(double temperature, double humidity)
    {
        humidity *= temperature;
        int temperatureIndex = (int)((1.0 - temperature) * 255.0);
        int humidityIndex = (int)((1.0 - humidity) * 255.0);
        int bufferIndex = humidityIndex << 8 | temperatureIndex;
        return bufferIndex > grassBuffer.length ? -65281 : grassBuffer[bufferIndex];
    }
}
