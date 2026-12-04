package net.minecraft.nbt;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Arrays;

public class NBTTagIntArray extends NBTBase
{
    private int[] intArray;

    NBTTagIntArray()
    {
    }

    public NBTTagIntArray(int[] intArray)
    {
        this.intArray = intArray;
    }

    @Override
    void write(DataOutput output) throws IOException
    {
        output.writeInt(this.intArray.length);

        for (int index = 0; index < this.intArray.length; index++)
        {
            output.writeInt(this.intArray[index]);
        }
    }

    @Override
    void read(DataInput input, int depth, NBTSizeTracker sizeTracker) throws IOException
    {
        sizeTracker.read(192L);
        int arrayLength = input.readInt();
        sizeTracker.read(32 * arrayLength);
        this.intArray = new int[arrayLength];

        for (int index = 0; index < arrayLength; index++)
        {
            this.intArray[index] = input.readInt();
        }
    }

    @Override
    public byte getId()
    {
        return 11;
    }

    @Override
    public String toString()
    {
        String string = "[";

        for (int element : this.intArray)
        {
            string = string + element + ",";
        }

        return string + "]";
    }

    @Override
    public NBTBase copy()
    {
        int[] ints = new int[this.intArray.length];
        System.arraycopy(this.intArray, 0, ints, 0, this.intArray.length);
        return new NBTTagIntArray(ints);
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        return super.equals(p_equals_1_) ? Arrays.equals(this.intArray, ((NBTTagIntArray)p_equals_1_).intArray) : false;
    }

    @Override
    public int hashCode()
    {
        return super.hashCode() ^ Arrays.hashCode(this.intArray);
    }

    public int[] getIntArray()
    {
        return this.intArray;
    }
}
