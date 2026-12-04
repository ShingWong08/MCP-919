package net.minecraft.client.resources;

import com.google.common.collect.Maps;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Map;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;

public class SimpleResource implements IResource
{
    private final Map<String, IMetadataSection> mapMetadataSections = Maps.newHashMap();
    private final String resourcePackName;
    private final ResourceLocation srResourceLocation;
    private final InputStream resourceInputStream;
    private final InputStream mcmetaInputStream;
    private final IMetadataSerializer srMetadataSerializer;
    private boolean mcmetaJsonChecked;
    private JsonObject mcmetaJson;

    public SimpleResource(String resourcePackNameIn, ResourceLocation srResourceLocationIn, InputStream resourceInputStreamIn, InputStream mcmetaInputStreamIn, IMetadataSerializer srMetadataSerializerIn)
    {
        this.resourcePackName = resourcePackNameIn;
        this.srResourceLocation = srResourceLocationIn;
        this.resourceInputStream = resourceInputStreamIn;
        this.mcmetaInputStream = mcmetaInputStreamIn;
        this.srMetadataSerializer = srMetadataSerializerIn;
    }

    @Override
    public ResourceLocation getResourceLocation()
    {
        return this.srResourceLocation;
    }

    @Override
    public InputStream getInputStream()
    {
        return this.resourceInputStream;
    }

    @Override
    public boolean hasMetadata()
    {
        return this.mcmetaInputStream != null;
    }

    @Override
    public <T extends IMetadataSection> T getMetadata(String sectionName)
    {
        if (!this.hasMetadata())
        {
            return null;
        }

        if (this.mcmetaJson == null && !this.mcmetaJsonChecked)
        {
            this.mcmetaJsonChecked = true;
            BufferedReader bufferedReader = null;

            try
            {
                bufferedReader = new BufferedReader(new InputStreamReader(this.mcmetaInputStream));
                this.mcmetaJson = new JsonParser().parse(bufferedReader).getAsJsonObject();
            }
            finally
            {
                IOUtils.closeQuietly(bufferedReader);
            }
        }

        T metadataSection = (T)this.mapMetadataSections.get(sectionName);

        if (metadataSection == null)
        {
            metadataSection = this.srMetadataSerializer.parseMetadataSection(sectionName, this.mcmetaJson);
        }

        return metadataSection;
    }

    @Override
    public String getResourcePackName()
    {
        return this.resourcePackName;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }
        else if (!(p_equals_1_ instanceof SimpleResource))
        {
            return false;
        }
        else
        {
            SimpleResource simpleResource = (SimpleResource)p_equals_1_;

            if (this.srResourceLocation != null ? this.srResourceLocation.equals(simpleResource.srResourceLocation) : simpleResource.srResourceLocation == null)
            {
                return this.resourcePackName != null ? this.resourcePackName.equals(simpleResource.resourcePackName) : simpleResource.resourcePackName == null;
            }
            else
            {
                return false;
            }
        }
    }

    @Override
    public int hashCode()
    {
        int packNameHash = this.resourcePackName != null ? this.resourcePackName.hashCode() : 0;
        return 31 * packNameHash + (this.srResourceLocation != null ? this.srResourceLocation.hashCode() : 0);
    }
}
