package net.minecraft.client.renderer.block.statemap;

import com.google.common.collect.Maps;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.model.ModelResourceLocation;

public abstract class StateMapperBase implements IStateMapper
{
    protected Map<IBlockState, ModelResourceLocation> mapStateModelLocations = Maps.newLinkedHashMap();

    public String getPropertyString(Map<IProperty, Comparable> values)
    {
        StringBuilder stringBuilder = new StringBuilder();

        for (Entry<IProperty, Comparable> entry : values.entrySet())
        {
            if (stringBuilder.length() != 0)
            {
                stringBuilder.append(",");
            }

            IProperty key = entry.getKey();
            Comparable value = entry.getValue();
            stringBuilder.append(key.getName());
            stringBuilder.append("=");
            stringBuilder.append(key.getName(value));
        }

        if (stringBuilder.length() == 0)
        {
            stringBuilder.append("normal");
        }

        return stringBuilder.toString();
    }

    @Override
    public Map<IBlockState, ModelResourceLocation> putStateModelLocations(Block blockIn)
    {
        for (IBlockState blockState : blockIn.getBlockState().getValidStates())
        {
            this.mapStateModelLocations.put(blockState, this.getModelResourceLocation(blockState));
        }

        return this.mapStateModelLocations;
    }

    protected abstract ModelResourceLocation getModelResourceLocation(IBlockState state);
}
