package net.minecraft.client.resources.data;

import com.google.common.collect.Sets;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.resources.Language;
import net.minecraft.util.JsonUtils;

public class LanguageMetadataSectionSerializer extends BaseMetadataSectionSerializer<LanguageMetadataSection>
{
    public LanguageMetadataSection deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
    {
        JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
        Set<Language> set = Sets.newHashSet();

        for (Entry<String, JsonElement> entry : asJsonObject.entrySet())
        {
            String key = entry.getKey();
            JsonObject jsonObject = JsonUtils.getJsonObject(entry.getValue(), "language");
            String string = JsonUtils.getString(jsonObject, "region");
            String languageName = JsonUtils.getString(jsonObject, "name");
            boolean bidirectionalIn = JsonUtils.getBoolean(jsonObject, "bidirectional", false);

            if (string.isEmpty())
            {
                throw new JsonParseException("Invalid language->'" + key + "'->region: empty value");
            }

            if (languageName.isEmpty())
            {
                throw new JsonParseException("Invalid language->'" + key + "'->name: empty value");
            }

            if (!set.add(new Language(key, string, languageName, bidirectionalIn)))
            {
                throw new JsonParseException("Duplicate language->'" + key + "' defined");
            }
        }

        return new LanguageMetadataSection(set);
    }

    @Override
    public String getSectionName()
    {
        return "language";
    }
}
