package net.minecraft.client.resources;

import com.google.common.collect.Sets;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import org.apache.commons.io.filefilter.DirectoryFileFilter;

public class FolderResourcePack extends AbstractResourcePack
{
    public FolderResourcePack(File resourcePackFileIn)
    {
        super(resourcePackFileIn);
    }

    @Override
    protected InputStream getInputStreamByName(String name) throws IOException
    {
        return new BufferedInputStream(new FileInputStream(new File(this.resourcePackFile, name)));
    }

    @Override
    protected boolean hasResourceName(String name)
    {
        return new File(this.resourcePackFile, name).isFile();
    }

    @Override
    public Set<String> getResourceDomains()
    {
        Set<String> set = Sets.newHashSet();
        File assetsDir = new File(this.resourcePackFile, "assets/");

        if (assetsDir.isDirectory())
        {
            for (File domainDir : assetsDir.listFiles((FileFilter)DirectoryFileFilter.DIRECTORY))
            {
                String relativeName = getRelativeName(assetsDir, domainDir);

                if (!relativeName.equals(relativeName.toLowerCase()))
                {
                    this.logNameNotLowercase(relativeName);
                }
                else
                {
                    set.add(relativeName.substring(0, relativeName.length() - 1));
                }
            }
        }

        return set;
    }
}
