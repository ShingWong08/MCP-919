package net.minecraft.client.resources.data;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import net.minecraft.util.JsonUtils;
import org.apache.commons.lang3.Validate;

public class FontMetadataSectionSerializer extends BaseMetadataSectionSerializer<FontMetadataSection>
{
    public FontMetadataSection deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
    {
        JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
        float[] floats = new float[256];
        float[] charSpacings = new float[256];
        float[] charLefts = new float[256];
        float fallback = 1.0F;
        float defaultSpacing = 0.0F;
        float defaultLeft = 0.0F;

        if (asJsonObject.has("characters"))
        {
            if (!asJsonObject.get("characters").isJsonObject())
            {
                throw new JsonParseException("Invalid font->characters: expected object, was " + asJsonObject.get("characters"));
            }

            JsonObject charactersObject = asJsonObject.getAsJsonObject("characters");

            if (charactersObject.has("default"))
            {
                if (!charactersObject.get("default").isJsonObject())
                {
                    throw new JsonParseException("Invalid font->characters->default: expected object, was " + charactersObject.get("default"));
                }

                JsonObject defaultCharObject = charactersObject.getAsJsonObject("default");
                fallback = JsonUtils.getFloat(defaultCharObject, "width", fallback);
                Validate.inclusiveBetween(0.0, Float.MAX_VALUE, fallback, "Invalid default width");
                defaultSpacing = JsonUtils.getFloat(defaultCharObject, "spacing", defaultSpacing);
                Validate.inclusiveBetween(0.0, Float.MAX_VALUE, defaultSpacing, "Invalid default spacing");
                defaultLeft = JsonUtils.getFloat(defaultCharObject, "left", defaultSpacing);
                Validate.inclusiveBetween(0.0, Float.MAX_VALUE, defaultLeft, "Invalid default left");
            }

            for (int index = 0; index < 256; index++)
            {
                JsonElement jsonElement = charactersObject.get(Integer.toString(index));
                float charWidth = fallback;
                float charSpacing = defaultSpacing;
                float charLeft = defaultLeft;

                if (jsonElement != null)
                {
                    JsonObject jsonObject = JsonUtils.getJsonObject(jsonElement, "characters[" + index + "]");
                    charWidth = JsonUtils.getFloat(jsonObject, "width", fallback);
                    Validate.inclusiveBetween(0.0, Float.MAX_VALUE, charWidth, "Invalid width");
                    charSpacing = JsonUtils.getFloat(jsonObject, "spacing", defaultSpacing);
                    Validate.inclusiveBetween(0.0, Float.MAX_VALUE, charSpacing, "Invalid spacing");
                    charLeft = JsonUtils.getFloat(jsonObject, "left", defaultLeft);
                    Validate.inclusiveBetween(0.0, Float.MAX_VALUE, charLeft, "Invalid left");
                }

                floats[index] = charWidth;
                charSpacings[index] = charSpacing;
                charLefts[index] = charLeft;
            }
        }

        return new FontMetadataSection(floats, charLefts, charSpacings);
    }

    @Override
    public String getSectionName()
    {
        return "font";
    }
}
