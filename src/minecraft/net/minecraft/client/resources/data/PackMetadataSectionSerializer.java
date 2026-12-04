package net.minecraft.client.resources.data;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.JsonUtils;

public class PackMetadataSectionSerializer extends BaseMetadataSectionSerializer<PackMetadataSection> implements JsonSerializer<PackMetadataSection>
{
    public PackMetadataSection deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
    {
        JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
        IChatComponent chatComponent = p_deserialize_3_.deserialize(asJsonObject.get("description"), IChatComponent.class);

        if (chatComponent == null)
        {
            throw new JsonParseException("Invalid/missing description!");
        }

        int packFormatIn = JsonUtils.getInt(asJsonObject, "pack_format");
        return new PackMetadataSection(chatComponent, packFormatIn);
    }

    public JsonElement serialize(PackMetadataSection p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_)
    {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("pack_format", p_serialize_1_.getPackFormat());
        jsonObject.add("description", p_serialize_3_.serialize(p_serialize_1_.getPackDescription()));
        return jsonObject;
    }

    @Override
    public String getSectionName()
    {
        return "pack";
    }
}
