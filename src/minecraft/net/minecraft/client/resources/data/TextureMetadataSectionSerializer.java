package net.minecraft.client.resources.data;

import com.google.common.collect.Lists;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import java.util.List;
import net.minecraft.util.JsonUtils;

public class TextureMetadataSectionSerializer extends BaseMetadataSectionSerializer<TextureMetadataSection>
{
    public TextureMetadataSection deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
    {
        JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
        boolean textureBlur = JsonUtils.getBoolean(asJsonObject, "blur", false);
        boolean textureClamp = JsonUtils.getBoolean(asJsonObject, "clamp", false);
        List<Integer> list = Lists.newArrayList();

        if (asJsonObject.has("mipmaps"))
        {
            try
            {
                JsonArray asJsonArray = asJsonObject.getAsJsonArray("mipmaps");

                for (int index = 0; index < asJsonArray.size(); index++)
                {
                    JsonElement jsonElement = asJsonArray.get(index);

                    if (jsonElement.isJsonPrimitive())
                    {
                        try
                        {
                            list.add(jsonElement.getAsInt());
                        }
                        catch (NumberFormatException numberFormatException)
                        {
                            throw new JsonParseException("Invalid texture->mipmap->" + index + ": expected number, was " + jsonElement, numberFormatException);
                        }
                    }
                    else if (jsonElement.isJsonObject())
                    {
                        throw new JsonParseException("Invalid texture->mipmap->" + index + ": expected number, was " + jsonElement);
                    }
                }
            }
            catch (ClassCastException classCastException)
            {
                throw new JsonParseException("Invalid texture->mipmaps: expected array, was " + asJsonObject.get("mipmaps"), classCastException);
            }
        }

        return new TextureMetadataSection(textureBlur, textureClamp, list);
    }

    @Override
    public String getSectionName()
    {
        return "texture";
    }
}
