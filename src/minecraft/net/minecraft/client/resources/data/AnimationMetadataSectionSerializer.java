package net.minecraft.client.resources.data;

import com.google.common.collect.Lists;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import java.util.List;
import net.minecraft.util.JsonUtils;
import org.apache.commons.lang3.Validate;

public class AnimationMetadataSectionSerializer
    extends BaseMetadataSectionSerializer<AnimationMetadataSection>
    implements JsonSerializer<AnimationMetadataSection>
{
    public AnimationMetadataSection deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
    {
        List<AnimationFrame> list = Lists.newArrayList();
        JsonObject jsonObject = JsonUtils.getJsonObject(p_deserialize_1_, "metadata section");
        int frameTimeIn = JsonUtils.getInt(jsonObject, "frametime", 1);

        if (frameTimeIn != 1)
        {
            Validate.inclusiveBetween(1L, 2147483647L, frameTimeIn, "Invalid default frame time");
        }

        if (jsonObject.has("frames"))
        {
            try
            {
                JsonArray jsonArray = JsonUtils.getJsonArray(jsonObject, "frames");

                for (int index = 0; index < jsonArray.size(); index++)
                {
                    JsonElement jsonElement = jsonArray.get(index);
                    AnimationFrame animationFrame = this.parseAnimationFrame(index, jsonElement);

                    if (animationFrame != null)
                    {
                        list.add(animationFrame);
                    }
                }
            }
            catch (ClassCastException classCastException)
            {
                throw new JsonParseException("Invalid animation->frames: expected array, was " + jsonObject.get("frames"), classCastException);
            }
        }

        int frameWidthIn = JsonUtils.getInt(jsonObject, "width", -1);
        int frameHeightIn = JsonUtils.getInt(jsonObject, "height", -1);

        if (frameWidthIn != -1)
        {
            Validate.inclusiveBetween(1L, 2147483647L, frameWidthIn, "Invalid width");
        }

        if (frameHeightIn != -1)
        {
            Validate.inclusiveBetween(1L, 2147483647L, frameHeightIn, "Invalid height");
        }

        boolean interpolateIn = JsonUtils.getBoolean(jsonObject, "interpolate", false);
        return new AnimationMetadataSection(list, frameWidthIn, frameHeightIn, frameTimeIn, interpolateIn);
    }

    private AnimationFrame parseAnimationFrame(int frame, JsonElement element)
    {
        if (element.isJsonPrimitive())
        {
            return new AnimationFrame(JsonUtils.getInt(element, "frames[" + frame + "]"));
        }

        if (element.isJsonObject())
        {
            JsonObject jsonObject = JsonUtils.getJsonObject(element, "frames[" + frame + "]");
            int frameTimeIn = JsonUtils.getInt(jsonObject, "time", -1);

            if (jsonObject.has("time"))
            {
                Validate.inclusiveBetween(1L, 2147483647L, frameTimeIn, "Invalid frame time");
            }

            int frameIndexIn = JsonUtils.getInt(jsonObject, "index");
            Validate.inclusiveBetween(0L, 2147483647L, frameIndexIn, "Invalid frame index");
            return new AnimationFrame(frameIndexIn, frameTimeIn);
        }
        else
        {
            return null;
        }
    }

    public JsonElement serialize(AnimationMetadataSection p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_)
    {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("frametime", p_serialize_1_.getFrameTime());

        if (p_serialize_1_.getFrameWidth() != -1)
        {
            jsonObject.addProperty("width", p_serialize_1_.getFrameWidth());
        }

        if (p_serialize_1_.getFrameHeight() != -1)
        {
            jsonObject.addProperty("height", p_serialize_1_.getFrameHeight());
        }

        if (p_serialize_1_.getFrameCount() > 0)
        {
            JsonArray jsonArray = new JsonArray();

            for (int index = 0; index < p_serialize_1_.getFrameCount(); index++)
            {
                if (p_serialize_1_.frameHasTime(index))
                {
                    JsonObject frameObject = new JsonObject();
                    frameObject.addProperty("index", p_serialize_1_.getFrameIndex(index));
                    frameObject.addProperty("time", p_serialize_1_.getFrameTimeSingle(index));
                    jsonArray.add(frameObject);
                }
                else
                {
                    jsonArray.add(new JsonPrimitive(p_serialize_1_.getFrameIndex(index)));
                }
            }

            jsonObject.add("frames", jsonArray);
        }

        return jsonObject;
    }

    @Override
    public String getSectionName()
    {
        return "animation";
    }
}
