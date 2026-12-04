package net.minecraft.util;

public class Vec3
{
    public final double xCoord;
    public final double yCoord;
    public final double zCoord;

    public Vec3(double x, double y, double z)
    {
        if (x == -0.0)
        {
            x = 0.0;
        }

        if (y == -0.0)
        {
            y = 0.0;
        }

        if (z == -0.0)
        {
            z = 0.0;
        }

        this.xCoord = x;
        this.yCoord = y;
        this.zCoord = z;
    }

    public Vec3(Vec3i vec3i)
    {
        this(vec3i.getX(), vec3i.getY(), vec3i.getZ());
    }

    public Vec3 subtractReverse(Vec3 vec)
    {
        return new Vec3(
                   vec.xCoord - this.xCoord, vec.yCoord - this.yCoord, vec.zCoord - this.zCoord
               );
    }

    public Vec3 normalize()
    {
        double length = MathHelper.sqrt_double(
                        this.xCoord * this.xCoord + this.yCoord * this.yCoord + this.zCoord * this.zCoord
                    );
        return length < 1.0E-4 ? new Vec3(0.0, 0.0, 0.0) : new Vec3(this.xCoord / length, this.yCoord / length, this.zCoord / length);
    }

    public double dotProduct(Vec3 vec)
    {
        return this.xCoord * vec.xCoord + this.yCoord * vec.yCoord + this.zCoord * vec.zCoord;
    }

    public Vec3 crossProduct(Vec3 vec)
    {
        return new Vec3(
                   this.yCoord * vec.zCoord - this.zCoord * vec.yCoord,
                   this.zCoord * vec.xCoord - this.xCoord * vec.zCoord,
                   this.xCoord * vec.yCoord - this.yCoord * vec.xCoord
               );
    }

    public Vec3 subtract(Vec3 vec)
    {
        return this.subtract(vec.xCoord, vec.yCoord, vec.zCoord);
    }

    public Vec3 subtract(double x, double y, double z)
    {
        return this.addVector(-x, -y, -z);
    }

    public Vec3 add(Vec3 vec)
    {
        return this.addVector(vec.xCoord, vec.yCoord, vec.zCoord);
    }

    public Vec3 addVector(double x, double y, double z)
    {
        return new Vec3(this.xCoord + x, this.yCoord + y, this.zCoord + z);
    }

    public double distanceTo(Vec3 vec)
    {
        double deltaX = vec.xCoord - this.xCoord;
        double deltaY = vec.yCoord - this.yCoord;
        double deltaZ = vec.zCoord - this.zCoord;
        return MathHelper.sqrt_double(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
    }

    public double squareDistanceTo(Vec3 vec)
    {
        double deltaX = vec.xCoord - this.xCoord;
        double deltaY = vec.yCoord - this.yCoord;
        double deltaZ = vec.zCoord - this.zCoord;
        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
    }

    public double lengthVector()
    {
        return MathHelper.sqrt_double(
                   this.xCoord * this.xCoord + this.yCoord * this.yCoord + this.zCoord * this.zCoord
               );
    }

    public Vec3 getIntermediateWithXValue(Vec3 vec, double x)
    {
        double deltaX = vec.xCoord - this.xCoord;
        double deltaY = vec.yCoord - this.yCoord;
        double deltaZ = vec.zCoord - this.zCoord;

        if (deltaX * deltaX < 1.0E-7F)
        {
            return null;
        }

        double fraction = (x - this.xCoord) / deltaX;
        return !(fraction < 0.0) && !(fraction > 1.0) ? new Vec3(this.xCoord + deltaX * fraction, this.yCoord + deltaY * fraction, this.zCoord + deltaZ * fraction) : null;
    }

    public Vec3 getIntermediateWithYValue(Vec3 vec, double y)
    {
        double deltaX = vec.xCoord - this.xCoord;
        double deltaY = vec.yCoord - this.yCoord;
        double deltaZ = vec.zCoord - this.zCoord;

        if (deltaY * deltaY < 1.0E-7F)
        {
            return null;
        }

        double fraction = (y - this.yCoord) / deltaY;
        return !(fraction < 0.0) && !(fraction > 1.0) ? new Vec3(this.xCoord + deltaX * fraction, this.yCoord + deltaY * fraction, this.zCoord + deltaZ * fraction) : null;
    }

    public Vec3 getIntermediateWithZValue(Vec3 vec, double z)
    {
        double deltaX = vec.xCoord - this.xCoord;
        double deltaY = vec.yCoord - this.yCoord;
        double deltaZ = vec.zCoord - this.zCoord;

        if (deltaZ * deltaZ < 1.0E-7F)
        {
            return null;
        }

        double fraction = (z - this.zCoord) / deltaZ;
        return !(fraction < 0.0) && !(fraction > 1.0) ? new Vec3(this.xCoord + deltaX * fraction, this.yCoord + deltaY * fraction, this.zCoord + deltaZ * fraction) : null;
    }

    @Override
    public String toString()
    {
        return "(" + this.xCoord + ", " + this.yCoord + ", " + this.zCoord + ")";
    }

    public Vec3 rotatePitch(float pitch)
    {
        float cosPitch = MathHelper.cos(pitch);
        float sinPitch = MathHelper.sin(pitch);
        double xCoord = this.xCoord;
        double y = this.yCoord * cosPitch + this.zCoord * sinPitch;
        double z = this.zCoord * cosPitch - this.yCoord * sinPitch;
        return new Vec3(xCoord, y, z);
    }

    public Vec3 rotateYaw(float yaw)
    {
        float cosYaw = MathHelper.cos(yaw);
        float sinYaw = MathHelper.sin(yaw);
        double x = this.xCoord * cosYaw + this.zCoord * sinYaw;
        double yCoord = this.yCoord;
        double z = this.zCoord * cosYaw - this.xCoord * sinYaw;
        return new Vec3(x, yCoord, z);
    }
}
