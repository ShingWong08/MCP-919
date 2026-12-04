package net.minecraft.nbt;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.util.ReportedException;

public class CompressedStreamTools
{
    public static NBTTagCompound readCompressed(InputStream is) throws IOException
    {
        DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(is)));

        try
        {
            return read(dataInputStream, NBTSizeTracker.INFINITE);
        }
        finally
        {
            dataInputStream.close();
        }
    }

    public static void writeCompressed(NBTTagCompound compound, OutputStream outputStream) throws IOException
    {
        DataOutputStream dataOutputStream = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(outputStream)));

        try
        {
            write(compound, dataOutputStream);
        }
        finally
        {
            dataOutputStream.close();
        }
    }

    public static void safeWrite(NBTTagCompound nbtTagCompound, File file) throws IOException
    {
        File tempFile = new File(file.getAbsolutePath() + "_tmp");

        if (tempFile.exists())
        {
            tempFile.delete();
        }

        write(nbtTagCompound, tempFile);

        if (file.exists())
        {
            file.delete();
        }

        if (file.exists())
        {
            throw new IOException("Failed to delete " + file);
        }

        tempFile.renameTo(file);
    }

    public static void write(NBTTagCompound nbtTagCompound, File file) throws IOException
    {
        DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file));

        try
        {
            write(nbtTagCompound, dataOutputStream);
        }
        finally
        {
            dataOutputStream.close();
        }
    }

    public static NBTTagCompound read(File file) throws IOException
    {
        if (!file.exists())
        {
            return null;
        }

        DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file));

        try
        {
            return read(dataInputStream, NBTSizeTracker.INFINITE);
        }
        finally
        {
            dataInputStream.close();
        }
    }

    public static NBTTagCompound read(DataInputStream inputStream) throws IOException
    {
        return read(inputStream, NBTSizeTracker.INFINITE);
    }

    public static NBTTagCompound read(DataInput input, NBTSizeTracker accounter) throws IOException
    {
        NBTBase nbtBase = readTag(input, 0, accounter);

        if (nbtBase instanceof NBTTagCompound)
        {
            return (NBTTagCompound)nbtBase;
        }
        else
        {
            throw new IOException("Root tag must be a named compound tag");
        }
    }

    public static void write(NBTTagCompound compound, DataOutput output) throws IOException
    {
        writeTag(compound, output);
    }

    private static void writeTag(NBTBase tag, DataOutput output) throws IOException
    {
        output.writeByte(tag.getId());

        if (tag.getId() != 0)
        {
            output.writeUTF("");
            tag.write(output);
        }
    }

    /**
     * Reads one tag (type byte, unused name and payload) from the input, wrapping read errors in a crash report.
     */
    private static NBTBase readTag(DataInput input, int depth, NBTSizeTracker accounter) throws IOException
    {
        byte id = input.readByte();

        if (id == 0)
        {
            return new NBTTagEnd();
        }

        input.readUTF();
        NBTBase nbtBase = NBTBase.createNewByType(id);

        try
        {
            nbtBase.read(input, depth, accounter);
            return nbtBase;
        }
        catch (IOException ioException)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(ioException, "Loading NBT data");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("NBT Tag");
            crashReportCategory.addCrashSection("Tag name", "[UNNAMED TAG]");
            crashReportCategory.addCrashSection("Tag type", id);
            throw new ReportedException(crashReport);
        }
    }
}
