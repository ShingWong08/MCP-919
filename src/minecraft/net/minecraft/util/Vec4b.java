package net.minecraft.util;

public class Vec4b
{
    /** The map decoration icon type, returned by getImage. */
    private byte image;
    private byte x;
    private byte y;
    private byte rotation;

    public Vec4b(byte image, byte x, byte y, byte rotation)
    {
        this.image = image;
        this.x = x;
        this.y = y;
        this.rotation = rotation;
    }

    public Vec4b(Vec4b vec4b)
    {
        this.image = vec4b.image;
        this.x = vec4b.x;
        this.y = vec4b.y;
        this.rotation = vec4b.rotation;
    }

    public byte getImage()
    {
        return this.image;
    }

    public byte getX()
    {
        return this.x;
    }

    public byte getY()
    {
        return this.y;
    }

    public byte getRotation()
    {
        return this.rotation;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }
        else if (!(p_equals_1_ instanceof Vec4b))
        {
            return false;
        }
        else
        {
            Vec4b vec4b = (Vec4b)p_equals_1_;

            if (this.image != vec4b.image)
            {
                return false;
            }
            else if (this.rotation != vec4b.rotation)
            {
                return false;
            }
            else
            {
                return this.x != vec4b.x ? false : this.y == vec4b.y;
            }
        }
    }

    @Override
    public int hashCode()
    {
        int image = this.image;
        image = 31 * image + this.x;
        image = 31 * image + this.y;
        return 31 * image + this.rotation;
    }
}
