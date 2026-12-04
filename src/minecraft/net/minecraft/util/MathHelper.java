package net.minecraft.util;

import java.util.Random;
import java.util.UUID;

public class MathHelper
{
    public static final float SQRT_2 = sqrt_float(2.0F);
    private static final float[] SIN_TABLE = new float[65536];
    private static final int[] multiplyDeBruijnBitPosition;
    private static final double FRAC_BIAS;
    private static final double[] ASINE_TAB;
    private static final double[] COS_TAB;

    public static float sin(float value)
    {
        return SIN_TABLE[(int)(value * 10430.378F) & 65535];
    }

    public static float cos(float value)
    {
        return SIN_TABLE[(int)(value * 10430.378F + 16384.0F) & 65535];
    }

    public static float sqrt_float(float value)
    {
        return (float)Math.sqrt(value);
    }

    public static float sqrt_double(double value)
    {
        return (float)Math.sqrt(value);
    }

    public static int floor_float(float value)
    {
        int truncated = (int)value;
        return value < truncated ? truncated - 1 : truncated;
    }

    public static int truncateDoubleToInt(double value)
    {
        return (int)(value + 1024.0) - 1024;
    }

    public static int floor_double(double value)
    {
        int truncated = (int)value;
        return value < truncated ? truncated - 1 : truncated;
    }

    public static long floor_double_long(double value)
    {
        long truncated = (long)value;
        return value < truncated ? truncated - 1L : truncated;
    }

    /**
     * Returns the absolute value of a double truncated to an int, adding one for negative inputs.
     */
    public static int absFloor(double value)
    {
        return (int)(value >= 0.0 ? value : -value + 1.0);
    }

    public static float abs(float value)
    {
        return value >= 0.0F ? value : -value;
    }

    public static int abs_int(int value)
    {
        return value >= 0 ? value : -value;
    }

    public static int ceiling_float_int(float value)
    {
        int truncated = (int)value;
        return value > truncated ? truncated + 1 : truncated;
    }

    public static int ceiling_double_int(double value)
    {
        int truncated = (int)value;
        return value > truncated ? truncated + 1 : truncated;
    }

    public static int clamp_int(int num, int min, int max)
    {
        if (num < min)
        {
            return min;
        }
        else
        {
            return num > max ? max : num;
        }
    }

    public static float clamp_float(float num, float min, float max)
    {
        if (num < min)
        {
            return min;
        }
        else
        {
            return num > max ? max : num;
        }
    }

    public static double clamp_double(double num, double min, double max)
    {
        if (num < min)
        {
            return min;
        }
        else
        {
            return num > max ? max : num;
        }
    }

    public static double denormalizeClamp(double lowerBnd, double upperBnd, double slide)
    {
        if (slide < 0.0)
        {
            return lowerBnd;
        }
        else
        {
            return slide > 1.0 ? upperBnd : lowerBnd + (upperBnd - lowerBnd) * slide;
        }
    }

    public static double abs_max(double x, double y)
    {
        if (x < 0.0)
        {
            x = -x;
        }

        if (y < 0.0)
        {
            y = -y;
        }

        return x > y ? x : y;
    }

    public static int bucketInt(int dividend, int divisor)
    {
        return dividend < 0 ? -((-dividend - 1) / divisor) - 1 : dividend / divisor;
    }

    public static int getRandomIntegerInRange(Random random, int minimum, int maximum)
    {
        return minimum >= maximum ? minimum : random.nextInt(maximum - minimum + 1) + minimum;
    }

    public static float randomFloatClamp(Random random, float minimum, float maximum)
    {
        return minimum >= maximum ? minimum : random.nextFloat() * (maximum - minimum) + minimum;
    }

    public static double getRandomDoubleInRange(Random random, double minimum, double maximum)
    {
        return minimum >= maximum ? minimum : random.nextDouble() * (maximum - minimum) + minimum;
    }

    public static double average(long[] values)
    {
        long sum = 0L;

        for (long value : values)
        {
            sum += value;
        }

        return (double)sum / values.length;
    }

    public static boolean epsilonEquals(float first, float second)
    {
        return abs(second - first) < 1.0E-5F;
    }

    public static int normalizeAngle(int angle, int modulus)
    {
        return (angle % modulus + modulus) % modulus;
    }

    public static float wrapAngleTo180_float(float value)
    {
        value %= 360.0F;

        if (value >= 180.0F)
        {
            value -= 360.0F;
        }

        if (value < -180.0F)
        {
            value += 360.0F;
        }

        return value;
    }

    public static double wrapAngleTo180_double(double value)
    {
        value %= 360.0;

        if (value >= 180.0)
        {
            value -= 360.0;
        }

        if (value < -180.0)
        {
            value += 360.0;
        }

        return value;
    }

    public static int parseIntWithDefault(String value, int defaultValue)
    {
        try
        {
            return Integer.parseInt(value);
        }
        catch (Throwable throwable)
        {
            return defaultValue;
        }
    }

    public static int parseIntWithDefaultAndMax(String value, int defaultValue, int max)
    {
        return Math.max(max, parseIntWithDefault(value, defaultValue));
    }

    public static double parseDoubleWithDefault(String value, double defaultValue)
    {
        try
        {
            return Double.parseDouble(value);
        }
        catch (Throwable throwable)
        {
            return defaultValue;
        }
    }

    public static double parseDoubleWithDefaultAndMax(String value, double defaultValue, double max)
    {
        return Math.max(max, parseDoubleWithDefault(value, defaultValue));
    }

    public static int roundUpToPowerOfTwo(int value)
    {
        int powerOfTwoMinusOne = value - 1;
        powerOfTwoMinusOne |= powerOfTwoMinusOne >> 1;
        powerOfTwoMinusOne |= powerOfTwoMinusOne >> 2;
        powerOfTwoMinusOne |= powerOfTwoMinusOne >> 4;
        powerOfTwoMinusOne |= powerOfTwoMinusOne >> 8;
        powerOfTwoMinusOne |= powerOfTwoMinusOne >> 16;
        return powerOfTwoMinusOne + 1;
    }

    private static boolean isPowerOfTwo(int value)
    {
        return value != 0 && (value & value - 1) == 0;
    }

    private static int calculateLogBaseTwoDeBruijn(int value)
    {
        value = isPowerOfTwo(value) ? value : roundUpToPowerOfTwo(value);
        return multiplyDeBruijnBitPosition[(int)(value * 125613361L >> 27) & 31];
    }

    public static int calculateLogBaseTwo(int value)
    {
        return calculateLogBaseTwoDeBruijn(value) - (isPowerOfTwo(value) ? 0 : 1);
    }

    public static int roundUp(int number, int interval)
    {
        if (interval == 0)
        {
            return 0;
        }

        if (number == 0)
        {
            return interval;
        }

        if (number < 0)
        {
            interval *= -1;
        }

        int remainder = number % interval;
        return remainder == 0 ? number : number + interval - remainder;
    }

    /**
     * Packs red, green and blue components given as floats from 0 to 1 into a single 0xRRGGBB int.
     */
    public static int packFloatRGB(float red, float green, float blue)
    {
        return packRGB(floor_float(red * 255.0F), floor_float(green * 255.0F), floor_float(blue * 255.0F));
    }

    /**
     * Packs red, green and blue components (0 to 255) into a single 0xRRGGBB int.
     */
    public static int packRGB(int red, int green, int blue)
    {
        int color = red;
        color = (color << 8) + green;
        return (color << 8) + blue;
    }

    /**
     * Multiplies two packed RGB colors channel by channel, keeping the alpha of the first color.
     */
    public static int multiplyColor(int firstColor, int secondColor)
    {
        int firstRed = (firstColor & 0xFF0000) >> 16;
        int secondRed = (secondColor & 0xFF0000) >> 16;
        int firstGreen = (firstColor & 0xFF00) >> 8;
        int secondGreen = (secondColor & 0xFF00) >> 8;
        int firstBlue = (firstColor & 0xFF) >> 0;
        int secondBlue = (secondColor & 0xFF) >> 0;
        int red = (int)((float)firstRed * secondRed / 255.0F);
        int green = (int)((float)firstGreen * secondGreen / 255.0F);
        int blue = (int)((float)firstBlue * secondBlue / 255.0F);
        return firstColor & 0xFF000000 | red << 16 | green << 8 | blue;
    }

    /**
     * Returns the fractional part of a double, that is the value minus its floor.
     */
    public static double getFractionalPart(double value)
    {
        return value - Math.floor(value);
    }

    public static long getPositionRandom(Vec3i pos)
    {
        return getCoordinateRandom(pos.getX(), pos.getY(), pos.getZ());
    }

    public static long getCoordinateRandom(int x, int y, int z)
    {
        long seed = x * 3129871 ^ z * 116129781L ^ y;
        return seed * seed * 42317861L + seed * 11L;
    }

    public static UUID getRandomUuid(Random rand)
    {
        long mostSignificantBits = rand.nextLong() & -61441L | 16384L;
        long leastSignificantBits = rand.nextLong() & 4611686018427387903L | Long.MIN_VALUE;
        return new UUID(mostSignificantBits, leastSignificantBits);
    }

    public static double pct(double value, double min, double max)
    {
        return (value - min) / (max - min);
    }

    public static double atan2(double deltaY, double deltaX)
    {
        double lengthSquared = deltaX * deltaX + deltaY * deltaY;

        if (Double.isNaN(lengthSquared))
        {
            return Double.NaN;
        }

        boolean isYNegative = deltaY < 0.0;

        if (isYNegative)
        {
            deltaY = -deltaY;
        }

        boolean isXNegative = deltaX < 0.0;

        if (isXNegative)
        {
            deltaX = -deltaX;
        }

        boolean isSteep = deltaY > deltaX;

        if (isSteep)
        {
            double previousDeltaY = deltaX;
            deltaX = deltaY;
            deltaY = previousDeltaY;
        }

        double inverseLength = fastInvSqrt(lengthSquared);
        deltaX *= inverseLength;
        deltaY *= inverseLength;
        double biasedDeltaY = FRAC_BIAS + deltaY;
        int tableIndex = (int)Double.doubleToRawLongBits(biasedDeltaY);
        double tableAngle = ASINE_TAB[tableIndex];
        double tableCos = COS_TAB[tableIndex];
        double tableSine = biasedDeltaY - FRAC_BIAS;
        double sineDelta = deltaY * tableCos - deltaX * tableSine;
        double angleDelta = (6.0 + sineDelta * sineDelta) * sineDelta * 0.16666666666666666;
        double angle = tableAngle + angleDelta;

        if (isSteep)
        {
            angle = (Math.PI / 2) - angle;
        }

        if (isXNegative)
        {
            angle = Math.PI - angle;
        }

        if (isYNegative)
        {
            angle = -angle;
        }

        return angle;
    }

    /**
     * Computes 1/sqrt(n) using <a href="https://en.wikipedia.org/wiki/Fast_inverse_square_root">the fast inverse square
     * root</a> with a constant of 0x5FE6EB50C7B537AA.
     */
    public static double fastInvSqrt(double number)
    {
        double halfNumber = 0.5 * number;
        long bits = Double.doubleToRawLongBits(number);
        bits = 6910469410427058090L - (bits >> 1);
        number = Double.longBitsToDouble(bits);
        return number * (1.5 - halfNumber * number * number);
    }

    public static int hsvToRGB(float hue, float saturation, float brightness)
    {
        int sector = (int)(hue * 6.0F) % 6;
        float sectorFraction = hue * 6.0F - sector;
        float minChannel = brightness * (1.0F - saturation);
        float fallingChannel = brightness * (1.0F - sectorFraction * saturation);
        float risingChannel = brightness * (1.0F - (1.0F - sectorFraction) * saturation);
        float red;
        float green;
        float blue;

        switch (sector)
        {
            case 0:
                red = brightness;
                green = risingChannel;
                blue = minChannel;
                break;

            case 1:
                red = fallingChannel;
                green = brightness;
                blue = minChannel;
                break;

            case 2:
                red = minChannel;
                green = brightness;
                blue = risingChannel;
                break;

            case 3:
                red = minChannel;
                green = fallingChannel;
                blue = brightness;
                break;

            case 4:
                red = risingChannel;
                green = minChannel;
                blue = brightness;
                break;

            case 5:
                red = brightness;
                green = minChannel;
                blue = fallingChannel;
                break;

            default:
                throw new RuntimeException(
                    "Something went wrong when converting from HSV to RGB. Input was " + hue + ", " + saturation + ", " + brightness
                );
        }

        int redByte = clamp_int((int)(red * 255.0F), 0, 255);
        int greenByte = clamp_int((int)(green * 255.0F), 0, 255);
        int blueByte = clamp_int((int)(blue * 255.0F), 0, 255);
        return redByte << 16 | greenByte << 8 | blueByte;
    }

    static
    {
        for (int index = 0; index < 65536; index++)
        {
            SIN_TABLE[index] = (float)Math.sin(index * Math.PI * 2.0 / 65536.0);
        }

        multiplyDeBruijnBitPosition = new int[] {0, 1, 28, 2, 29, 14, 24, 3, 30, 22, 20, 15, 25, 17, 4, 8, 31, 27, 13, 23, 21, 19, 16, 7, 26, 12, 18, 6, 11, 5, 10, 9};
        FRAC_BIAS = Double.longBitsToDouble(4805340802404319232L);
        ASINE_TAB = new double[257];
        COS_TAB = new double[257];

        for (int asineIndex = 0; asineIndex < 257; asineIndex++)
        {
            double sineValue = asineIndex / 256.0;
            double angle = Math.asin(sineValue);
            COS_TAB[asineIndex] = Math.cos(angle);
            ASINE_TAB[asineIndex] = angle;
        }
    }
}
