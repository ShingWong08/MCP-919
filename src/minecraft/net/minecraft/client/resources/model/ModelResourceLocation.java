package net.minecraft.client.resources.model;

import net.minecraft.util.ResourceLocation;
import org.apache.commons.lang3.StringUtils;

public class ModelResourceLocation extends ResourceLocation
{
    private final String variant;

    protected ModelResourceLocation(int unused, String... resourceName)
    {
        super(0, resourceName[0], resourceName[1]);
        this.variant = StringUtils.isEmpty(resourceName[2]) ? "normal" : resourceName[2].toLowerCase();
    }

    public ModelResourceLocation(String pathIn)
    {
        this(0, parsePathString(pathIn));
    }

    public ModelResourceLocation(ResourceLocation location, String variantIn)
    {
        this(location.toString(), variantIn);
    }

    public ModelResourceLocation(String location, String variantIn)
    {
        this(0, parsePathString(location + '#' + (variantIn == null ? "normal" : variantIn)));
    }

    protected static String[] parsePathString(String pathIn)
    {
        String[] strings = new String[] {null, pathIn, null};
        int variantSeparatorIndex = pathIn.indexOf(35);
        String toSplit = pathIn;

        if (variantSeparatorIndex >= 0)
        {
            strings[2] = pathIn.substring(variantSeparatorIndex + 1, pathIn.length());

            if (variantSeparatorIndex > 1)
            {
                toSplit = pathIn.substring(0, variantSeparatorIndex);
            }
        }

        System.arraycopy(ResourceLocation.splitObjectName(toSplit), 0, strings, 0, 2);
        return strings;
    }

    public String getVariant()
    {
        return this.variant;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }
        else if (p_equals_1_ instanceof ModelResourceLocation && super.equals(p_equals_1_))
        {
            ModelResourceLocation modelResourceLocation = (ModelResourceLocation)p_equals_1_;
            return this.variant.equals(modelResourceLocation.variant);
        }
        else
        {
            return false;
        }
    }

    @Override
    public int hashCode()
    {
        return 31 * super.hashCode() + this.variant.hashCode();
    }

    @Override
    public String toString()
    {
        return super.toString() + '#' + this.variant;
    }
}
