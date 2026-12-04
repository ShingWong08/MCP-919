package net.minecraft.client.renderer;

import com.google.common.primitives.Floats;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.MathHelper;
import org.apache.logging.log4j.LogManager;

public class WorldRenderer
{
    private ByteBuffer byteBuffer;
    private IntBuffer rawIntBuffer;
    private ShortBuffer rawShortBuffer;
    private FloatBuffer rawFloatBuffer;
    private int vertexCount;
    private VertexFormatElement vertexFormatElement;
    private int vertexFormatIndex;
    private boolean noColor;
    private int drawMode;
    private double xOffset;
    private double yOffset;
    private double zOffset;
    private VertexFormat vertexFormat;
    private boolean isDrawing;

    public WorldRenderer(int bufferSizeIn)
    {
        this.byteBuffer = GLAllocation.createDirectByteBuffer(bufferSizeIn * 4);
        this.rawIntBuffer = this.byteBuffer.asIntBuffer();
        this.rawShortBuffer = this.byteBuffer.asShortBuffer();
        this.rawFloatBuffer = this.byteBuffer.asFloatBuffer();
    }

    private void growBuffer(int increaseAmount)
    {
        if (increaseAmount > this.rawIntBuffer.remaining())
        {
            int oldCapacity = this.byteBuffer.capacity();
            int capacityRemainder = oldCapacity % 2097152;
            int capacity = capacityRemainder + (((this.rawIntBuffer.position() + increaseAmount) * 4 - capacityRemainder) / 2097152 + 1) * 2097152;
            LogManager.getLogger().warn("Needed to grow BufferBuilder buffer: Old size " + oldCapacity + " bytes, new size " + capacity + " bytes.");
            int intPosition = this.rawIntBuffer.position();
            ByteBuffer byteBuffer = GLAllocation.createDirectByteBuffer(capacity);
            ((Buffer)this.byteBuffer).position(0);
            byteBuffer.put(this.byteBuffer);
            ((Buffer)byteBuffer).rewind();
            this.byteBuffer = byteBuffer;
            this.rawFloatBuffer = this.byteBuffer.asFloatBuffer().asReadOnlyBuffer();
            this.rawIntBuffer = this.byteBuffer.asIntBuffer();
            ((Buffer)this.rawIntBuffer).position(intPosition);
            this.rawShortBuffer = this.byteBuffer.asShortBuffer();
            ((Buffer)this.rawShortBuffer).position(intPosition << 1);
        }
    }

    public void sortVertexData(float cameraX, float cameraY, float cameraZ)
    {
        int quadCount = this.vertexCount / 4;
        final float[] floats = new float[quadCount];

        for (int index = 0; index < quadCount; index++)
        {
            floats[index] = getDistanceSq(
                            this.rawFloatBuffer,
                            (float)(cameraX + this.xOffset),
                            (float)(cameraY + this.yOffset),
                            (float)(cameraZ + this.zOffset),
                            this.vertexFormat.getIntegerSize(),
                            index * this.vertexFormat.getNextOffset()
                        );
        }

        Integer[] integers = new Integer[quadCount];

        for (int orderIndex = 0; orderIndex < integers.length; orderIndex++)
        {
            integers[orderIndex] = orderIndex;
        }

        Arrays.sort(integers, new Comparator<Integer>()
        {
            public int compare(Integer p_compare_1_, Integer p_compare_2_)
            {
                return Floats.compare(floats[p_compare_2_], floats[p_compare_1_]);
            }
        });
        BitSet bitSet = new BitSet();
        int nextOffset = this.vertexFormat.getNextOffset();
        int[] ints = new int[nextOffset];

        for (int cycleStart = 0; (cycleStart = bitSet.nextClearBit(cycleStart)) < integers.length; cycleStart++)
        {
            int sourceQuad = integers[cycleStart];

            if (sourceQuad != cycleStart)
            {
                ((Buffer)this.rawIntBuffer).limit(sourceQuad * nextOffset + nextOffset);
                ((Buffer)this.rawIntBuffer).position(sourceQuad * nextOffset);
                this.rawIntBuffer.get(ints);
                int targetQuad = sourceQuad;

                for (int nextSourceQuad = integers[targetQuad]; targetQuad != cycleStart; nextSourceQuad = integers[targetQuad])
                {
                    ((Buffer)this.rawIntBuffer).limit(nextSourceQuad * nextOffset + nextOffset);
                    ((Buffer)this.rawIntBuffer).position(nextSourceQuad * nextOffset);
                    IntBuffer intBuffer = this.rawIntBuffer.slice();
                    ((Buffer)this.rawIntBuffer).limit(targetQuad * nextOffset + nextOffset);
                    ((Buffer)this.rawIntBuffer).position(targetQuad * nextOffset);
                    this.rawIntBuffer.put(intBuffer);
                    bitSet.set(targetQuad);
                    targetQuad = nextSourceQuad;
                }

                ((Buffer)this.rawIntBuffer).limit(cycleStart * nextOffset + nextOffset);
                ((Buffer)this.rawIntBuffer).position(cycleStart * nextOffset);
                this.rawIntBuffer.put(ints);
            }

            bitSet.set(cycleStart);
        }
    }

    public WorldRenderer.State getVertexState()
    {
        ((Buffer)this.rawIntBuffer).rewind();
        int bufferSize = this.getBufferSize();
        ((Buffer)this.rawIntBuffer).limit(bufferSize);
        int[] ints = new int[bufferSize];
        this.rawIntBuffer.get(ints);
        ((Buffer)this.rawIntBuffer).limit(this.rawIntBuffer.capacity());
        ((Buffer)this.rawIntBuffer).position(bufferSize);
        return new WorldRenderer.State(ints, new VertexFormat(this.vertexFormat));
    }

    private int getBufferSize()
    {
        return this.vertexCount * this.vertexFormat.getIntegerSize();
    }

    private static float getDistanceSq(FloatBuffer floatBufferIn, float x, float y, float z, int integerSize, int offset)
    {
        float firstX = floatBufferIn.get(offset + integerSize * 0 + 0);
        float firstY = floatBufferIn.get(offset + integerSize * 0 + 1);
        float firstZ = floatBufferIn.get(offset + integerSize * 0 + 2);
        float secondX = floatBufferIn.get(offset + integerSize * 1 + 0);
        float secondY = floatBufferIn.get(offset + integerSize * 1 + 1);
        float secondZ = floatBufferIn.get(offset + integerSize * 1 + 2);
        float thirdX = floatBufferIn.get(offset + integerSize * 2 + 0);
        float thirdY = floatBufferIn.get(offset + integerSize * 2 + 1);
        float thirdZ = floatBufferIn.get(offset + integerSize * 2 + 2);
        float fourthX = floatBufferIn.get(offset + integerSize * 3 + 0);
        float fourthY = floatBufferIn.get(offset + integerSize * 3 + 1);
        float fourthZ = floatBufferIn.get(offset + integerSize * 3 + 2);
        float centerDeltaX = (firstX + secondX + thirdX + fourthX) * 0.25F - x;
        float centerDeltaY = (firstY + secondY + thirdY + fourthY) * 0.25F - y;
        float centerDeltaZ = (firstZ + secondZ + thirdZ + fourthZ) * 0.25F - z;
        return centerDeltaX * centerDeltaX + centerDeltaY * centerDeltaY + centerDeltaZ * centerDeltaZ;
    }

    public void setVertexState(WorldRenderer.State state)
    {
        ((Buffer)this.rawIntBuffer).clear();
        this.growBuffer(state.getRawBuffer().length);
        this.rawIntBuffer.put(state.getRawBuffer());
        this.vertexCount = state.getVertexCount();
        this.vertexFormat = new VertexFormat(state.getVertexFormat());
    }

    public void reset()
    {
        this.vertexCount = 0;
        this.vertexFormatElement = null;
        this.vertexFormatIndex = 0;
    }

    public void begin(int glMode, VertexFormat format)
    {
        if (this.isDrawing)
        {
            throw new IllegalStateException("Already building!");
        }

        this.isDrawing = true;
        this.reset();
        this.drawMode = glMode;
        this.vertexFormat = format;
        this.vertexFormatElement = format.getElement(this.vertexFormatIndex);
        this.noColor = false;
        ((Buffer)this.byteBuffer).limit(this.byteBuffer.capacity());
    }

    public WorldRenderer tex(double u, double v)
    {
        int byteIndex = this.vertexCount * this.vertexFormat.getNextOffset() + this.vertexFormat.getOffset(this.vertexFormatIndex);

        switch (this.vertexFormatElement.getType())
        {
            case FLOAT:
                this.byteBuffer.putFloat(byteIndex, (float)u);
                this.byteBuffer.putFloat(byteIndex + 4, (float)v);
                break;

            case UINT:
            case INT:
                this.byteBuffer.putInt(byteIndex, (int)u);
                this.byteBuffer.putInt(byteIndex + 4, (int)v);
                break;

            case USHORT:
            case SHORT:
                this.byteBuffer.putShort(byteIndex, (short)v);
                this.byteBuffer.putShort(byteIndex + 2, (short)u);
                break;

            case UBYTE:
            case BYTE:
                this.byteBuffer.put(byteIndex, (byte)v);
                this.byteBuffer.put(byteIndex + 1, (byte)u);
        }

        this.nextVertexFormatIndex();
        return this;
    }

    public WorldRenderer lightmap(int skyLight, int blockLight)
    {
        int byteIndex = this.vertexCount * this.vertexFormat.getNextOffset() + this.vertexFormat.getOffset(this.vertexFormatIndex);

        switch (this.vertexFormatElement.getType())
        {
            case FLOAT:
                this.byteBuffer.putFloat(byteIndex, skyLight);
                this.byteBuffer.putFloat(byteIndex + 4, blockLight);
                break;

            case UINT:
            case INT:
                this.byteBuffer.putInt(byteIndex, skyLight);
                this.byteBuffer.putInt(byteIndex + 4, blockLight);
                break;

            case USHORT:
            case SHORT:
                this.byteBuffer.putShort(byteIndex, (short)blockLight);
                this.byteBuffer.putShort(byteIndex + 2, (short)skyLight);
                break;

            case UBYTE:
            case BYTE:
                this.byteBuffer.put(byteIndex, (byte)blockLight);
                this.byteBuffer.put(byteIndex + 1, (byte)skyLight);
        }

        this.nextVertexFormatIndex();
        return this;
    }

    public void putBrightness4(int vertex0, int vertex1, int vertex2, int vertex3)
    {
        int brightnessIndex = (this.vertexCount - 4) * this.vertexFormat.getIntegerSize() + this.vertexFormat.getUvOffsetById(1) / 4;
        int vertexStride = this.vertexFormat.getNextOffset() >> 2;
        this.rawIntBuffer.put(brightnessIndex, vertex0);
        this.rawIntBuffer.put(brightnessIndex + vertexStride, vertex1);
        this.rawIntBuffer.put(brightnessIndex + vertexStride * 2, vertex2);
        this.rawIntBuffer.put(brightnessIndex + vertexStride * 3, vertex3);
    }

    public void putPosition(double x, double y, double z)
    {
        int integerSize = this.vertexFormat.getIntegerSize();
        int firstVertexIndex = (this.vertexCount - 4) * integerSize;

        for (int index = 0; index < 4; index++)
        {
            int xIndex = firstVertexIndex + index * integerSize;
            int yIndex = xIndex + 1;
            int zIndex = yIndex + 1;
            this.rawIntBuffer.put(xIndex, Float.floatToRawIntBits((float)(x + this.xOffset) + Float.intBitsToFloat(this.rawIntBuffer.get(xIndex))));
            this.rawIntBuffer.put(yIndex, Float.floatToRawIntBits((float)(y + this.yOffset) + Float.intBitsToFloat(this.rawIntBuffer.get(yIndex))));
            this.rawIntBuffer.put(zIndex, Float.floatToRawIntBits((float)(z + this.zOffset) + Float.intBitsToFloat(this.rawIntBuffer.get(zIndex))));
        }
    }

    private int getColorIndex(int vertexIndex)
    {
        return ((this.vertexCount - vertexIndex) * this.vertexFormat.getNextOffset() + this.vertexFormat.getColorOffset()) / 4;
    }

    public void putColorMultiplier(float red, float green, float blue, int vertexIndex)
    {
        int colorIndex = this.getColorIndex(vertexIndex);
        int packedColor = -1;

        if (!this.noColor)
        {
            packedColor = this.rawIntBuffer.get(colorIndex);

            if (ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN)
            {
                int scaledRed = (int)((packedColor & 0xFF) * red);
                int scaledGreen = (int)((packedColor >> 8 & 0xFF) * green);
                int scaledBlue = (int)((packedColor >> 16 & 0xFF) * blue);
                packedColor &= -16777216;
                packedColor |= scaledBlue << 16 | scaledGreen << 8 | scaledRed;
            }
            else
            {
                int bigEndianRed = (int)((packedColor >> 24 & 0xFF) * red);
                int bigEndianGreen = (int)((packedColor >> 16 & 0xFF) * green);
                int bigEndianBlue = (int)((packedColor >> 8 & 0xFF) * blue);
                packedColor &= 255;
                packedColor |= bigEndianRed << 24 | bigEndianGreen << 16 | bigEndianBlue << 8;
            }
        }

        this.rawIntBuffer.put(colorIndex, packedColor);
    }

    private void putColor(int argb, int vertexIndex)
    {
        int colorIndex = this.getColorIndex(vertexIndex);
        int red = argb >> 16 & 0xFF;
        int green = argb >> 8 & 0xFF;
        int blue = argb & 0xFF;
        int alpha = argb >> 24 & 0xFF;
        this.putColorRGBA(colorIndex, red, green, blue, alpha);
    }

    public void putColorRGB_F(float red, float green, float blue, int vertexIndex)
    {
        int colorIndex = this.getColorIndex(vertexIndex);
        int clampedRed = MathHelper.clamp_int((int)(red * 255.0F), 0, 255);
        int clampedGreen = MathHelper.clamp_int((int)(green * 255.0F), 0, 255);
        int clampedBlue = MathHelper.clamp_int((int)(blue * 255.0F), 0, 255);
        this.putColorRGBA(colorIndex, clampedRed, clampedGreen, clampedBlue, 255);
    }

    private void putColorRGBA(int index, int red, int green, int blue, int alpha)
    {
        if (ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN)
        {
            this.rawIntBuffer.put(index, alpha << 24 | blue << 16 | green << 8 | red);
        }
        else
        {
            this.rawIntBuffer.put(index, red << 24 | green << 16 | blue << 8 | alpha);
        }
    }

    public void noColor()
    {
        this.noColor = true;
    }

    public WorldRenderer color(float red, float green, float blue, float alpha)
    {
        return this.color((int)(red * 255.0F), (int)(green * 255.0F), (int)(blue * 255.0F), (int)(alpha * 255.0F));
    }

    public WorldRenderer color(int red, int green, int blue, int alpha)
    {
        if (this.noColor)
        {
            return this;
        }

        int byteIndex = this.vertexCount * this.vertexFormat.getNextOffset() + this.vertexFormat.getOffset(this.vertexFormatIndex);

        switch (this.vertexFormatElement.getType())
        {
            case FLOAT:
                this.byteBuffer.putFloat(byteIndex, red / 255.0F);
                this.byteBuffer.putFloat(byteIndex + 4, green / 255.0F);
                this.byteBuffer.putFloat(byteIndex + 8, blue / 255.0F);
                this.byteBuffer.putFloat(byteIndex + 12, alpha / 255.0F);
                break;

            case UINT:
            case INT:
                this.byteBuffer.putFloat(byteIndex, red);
                this.byteBuffer.putFloat(byteIndex + 4, green);
                this.byteBuffer.putFloat(byteIndex + 8, blue);
                this.byteBuffer.putFloat(byteIndex + 12, alpha);
                break;

            case USHORT:
            case SHORT:
                this.byteBuffer.putShort(byteIndex, (short)red);
                this.byteBuffer.putShort(byteIndex + 2, (short)green);
                this.byteBuffer.putShort(byteIndex + 4, (short)blue);
                this.byteBuffer.putShort(byteIndex + 6, (short)alpha);
                break;

            case UBYTE:
            case BYTE:
                if (ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN)
                {
                    this.byteBuffer.put(byteIndex, (byte)red);
                    this.byteBuffer.put(byteIndex + 1, (byte)green);
                    this.byteBuffer.put(byteIndex + 2, (byte)blue);
                    this.byteBuffer.put(byteIndex + 3, (byte)alpha);
                }
                else
                {
                    this.byteBuffer.put(byteIndex, (byte)alpha);
                    this.byteBuffer.put(byteIndex + 1, (byte)blue);
                    this.byteBuffer.put(byteIndex + 2, (byte)green);
                    this.byteBuffer.put(byteIndex + 3, (byte)red);
                }
        }

        this.nextVertexFormatIndex();
        return this;
    }

    public void addVertexData(int[] vertexData)
    {
        this.growBuffer(vertexData.length);
        ((Buffer)this.rawIntBuffer).position(this.getBufferSize());
        this.rawIntBuffer.put(vertexData);
        this.vertexCount = this.vertexCount + vertexData.length / this.vertexFormat.getIntegerSize();
    }

    public void endVertex()
    {
        this.vertexCount++;
        this.growBuffer(this.vertexFormat.getIntegerSize());
    }

    public WorldRenderer pos(double x, double y, double z)
    {
        int byteIndex = this.vertexCount * this.vertexFormat.getNextOffset() + this.vertexFormat.getOffset(this.vertexFormatIndex);

        switch (this.vertexFormatElement.getType())
        {
            case FLOAT:
                this.byteBuffer.putFloat(byteIndex, (float)(x + this.xOffset));
                this.byteBuffer.putFloat(byteIndex + 4, (float)(y + this.yOffset));
                this.byteBuffer.putFloat(byteIndex + 8, (float)(z + this.zOffset));
                break;

            case UINT:
            case INT:
                this.byteBuffer.putInt(byteIndex, Float.floatToRawIntBits((float)(x + this.xOffset)));
                this.byteBuffer.putInt(byteIndex + 4, Float.floatToRawIntBits((float)(y + this.yOffset)));
                this.byteBuffer.putInt(byteIndex + 8, Float.floatToRawIntBits((float)(z + this.zOffset)));
                break;

            case USHORT:
            case SHORT:
                this.byteBuffer.putShort(byteIndex, (short)(x + this.xOffset));
                this.byteBuffer.putShort(byteIndex + 2, (short)(y + this.yOffset));
                this.byteBuffer.putShort(byteIndex + 4, (short)(z + this.zOffset));
                break;

            case UBYTE:
            case BYTE:
                this.byteBuffer.put(byteIndex, (byte)(x + this.xOffset));
                this.byteBuffer.put(byteIndex + 1, (byte)(y + this.yOffset));
                this.byteBuffer.put(byteIndex + 2, (byte)(z + this.zOffset));
        }

        this.nextVertexFormatIndex();
        return this;
    }

    public void putNormal(float x, float y, float z)
    {
        int normalX = (byte)(x * 127.0F) & 255;
        int normalY = (byte)(y * 127.0F) & 255;
        int normalZ = (byte)(z * 127.0F) & 255;
        int packedNormal = normalX | normalY << 8 | normalZ << 16;
        int vertexStride = this.vertexFormat.getNextOffset() >> 2;
        int normalIndex = (this.vertexCount - 4) * vertexStride + this.vertexFormat.getNormalOffset() / 4;
        this.rawIntBuffer.put(normalIndex, packedNormal);
        this.rawIntBuffer.put(normalIndex + vertexStride, packedNormal);
        this.rawIntBuffer.put(normalIndex + vertexStride * 2, packedNormal);
        this.rawIntBuffer.put(normalIndex + vertexStride * 3, packedNormal);
    }

    private void nextVertexFormatIndex()
    {
        this.vertexFormatIndex++;
        this.vertexFormatIndex = this.vertexFormatIndex % this.vertexFormat.getElementCount();
        this.vertexFormatElement = this.vertexFormat.getElement(this.vertexFormatIndex);

        if (this.vertexFormatElement.getUsage() == VertexFormatElement.EnumUsage.PADDING)
        {
            this.nextVertexFormatIndex();
        }
    }

    public WorldRenderer normal(float x, float y, float z)
    {
        int byteIndex = this.vertexCount * this.vertexFormat.getNextOffset() + this.vertexFormat.getOffset(this.vertexFormatIndex);

        switch (this.vertexFormatElement.getType())
        {
            case FLOAT:
                this.byteBuffer.putFloat(byteIndex, x);
                this.byteBuffer.putFloat(byteIndex + 4, y);
                this.byteBuffer.putFloat(byteIndex + 8, z);
                break;

            case UINT:
            case INT:
                this.byteBuffer.putInt(byteIndex, (int)x);
                this.byteBuffer.putInt(byteIndex + 4, (int)y);
                this.byteBuffer.putInt(byteIndex + 8, (int)z);
                break;

            case USHORT:
            case SHORT:
                this.byteBuffer.putShort(byteIndex, (short)((int)x * 32767 & 65535));
                this.byteBuffer.putShort(byteIndex + 2, (short)((int)y * 32767 & 65535));
                this.byteBuffer.putShort(byteIndex + 4, (short)((int)z * 32767 & 65535));
                break;

            case UBYTE:
            case BYTE:
                this.byteBuffer.put(byteIndex, (byte)((int)x * 127 & 0xFF));
                this.byteBuffer.put(byteIndex + 1, (byte)((int)y * 127 & 0xFF));
                this.byteBuffer.put(byteIndex + 2, (byte)((int)z * 127 & 0xFF));
        }

        this.nextVertexFormatIndex();
        return this;
    }

    public void setTranslation(double x, double y, double z)
    {
        this.xOffset = x;
        this.yOffset = y;
        this.zOffset = z;
    }

    public void finishDrawing()
    {
        if (!this.isDrawing)
        {
            throw new IllegalStateException("Not building!");
        }

        this.isDrawing = false;
        ((Buffer)this.byteBuffer).position(0);
        ((Buffer)this.byteBuffer).limit(this.getBufferSize() * 4);
    }

    public ByteBuffer getByteBuffer()
    {
        return this.byteBuffer;
    }

    public VertexFormat getVertexFormat()
    {
        return this.vertexFormat;
    }

    public int getVertexCount()
    {
        return this.vertexCount;
    }

    public int getDrawMode()
    {
        return this.drawMode;
    }

    public void putColor4(int argb)
    {
        for (int index = 0; index < 4; index++)
        {
            this.putColor(argb, index + 1);
        }
    }

    public void putColorRGB_F4(float red, float green, float blue)
    {
        for (int index = 0; index < 4; index++)
        {
            this.putColorRGB_F(red, green, blue, index + 1);
        }
    }

    public class State
    {
        private final int[] stateRawBuffer;
        private final VertexFormat stateVertexFormat;

        public State(int[] buffer, VertexFormat format)
        {
            this.stateRawBuffer = buffer;
            this.stateVertexFormat = format;
        }

        public int[] getRawBuffer()
        {
            return this.stateRawBuffer;
        }

        public int getVertexCount()
        {
            return this.stateRawBuffer.length / this.stateVertexFormat.getIntegerSize();
        }

        public VertexFormat getVertexFormat()
        {
            return this.stateVertexFormat;
        }
    }
}
