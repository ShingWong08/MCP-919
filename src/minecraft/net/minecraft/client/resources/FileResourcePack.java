package net.minecraft.client.resources;

import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class FileResourcePack extends AbstractResourcePack implements Closeable
{
    public static final Splitter entryNameSplitter = Splitter.on('/').omitEmptyStrings().limit(3);
    private ZipFile resourcePackZipFile;

    public FileResourcePack(File resourcePackFileIn)
    {
        super(resourcePackFileIn);
    }

    private ZipFile getResourcePackZipFile() throws IOException
    {
        if (this.resourcePackZipFile == null)
        {
            this.resourcePackZipFile = new ZipFile(this.resourcePackFile);
        }

        return this.resourcePackZipFile;
    }

    @Override
    protected InputStream getInputStreamByName(String name) throws IOException
    {
        ZipFile resourcePackZipFile = this.getResourcePackZipFile();
        ZipEntry entry = resourcePackZipFile.getEntry(name);

        if (entry == null)
        {
            throw new ResourcePackFileNotFoundException(this.resourcePackFile, name);
        }
        else
        {
            return resourcePackZipFile.getInputStream(entry);
        }
    }

    @Override
    public boolean hasResourceName(String name)
    {
        try
        {
            return this.getResourcePackZipFile().getEntry(name) != null;
        }
        catch (IOException ioException)
        {
            return false;
        }
    }

    @Override
    public Set<String> getResourceDomains()
    {
        ZipFile zipFile;

        try
        {
            zipFile = this.getResourcePackZipFile();
        }
        catch (IOException ioException)
        {
            return Collections.emptySet();
        }

        Enumeration<? extends ZipEntry> enumeration = zipFile.entries();
        Set<String> set = Sets.newHashSet();

        while (enumeration.hasMoreElements())
        {
            ZipEntry zipEntry = enumeration.nextElement();
            String name = zipEntry.getName();

            if (name.startsWith("assets/"))
            {
                List<String> list = Lists.newArrayList(entryNameSplitter.split(name));

                if (list.size() > 1)
                {
                    String resourceDomain = list.get(1);

                    if (!resourceDomain.equals(resourceDomain.toLowerCase()))
                    {
                        this.logNameNotLowercase(resourceDomain);
                    }
                    else
                    {
                        set.add(resourceDomain);
                    }
                }
            }
        }

        return set;
    }

    @Override
    protected void finalize() throws Throwable
    {
        this.close();
        super.finalize();
    }

    @Override
    public void close() throws IOException
    {
        if (this.resourcePackZipFile != null)
        {
            this.resourcePackZipFile.close();
            this.resourcePackZipFile = null;
        }
    }
}
