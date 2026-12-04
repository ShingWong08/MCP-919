package net.minecraft.client.audio;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import net.minecraft.util.JsonUtils;
import org.apache.commons.lang3.Validate;

public class SoundListSerializer implements JsonDeserializer<SoundList>
{
    public SoundList deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
    {
        JsonObject jsonObject = JsonUtils.getJsonObject(p_deserialize_1_, "entry");
        SoundList soundList = new SoundList();
        soundList.setReplaceExisting(JsonUtils.getBoolean(jsonObject, "replace", false));
        SoundCategory category = SoundCategory.getCategory(JsonUtils.getString(jsonObject, "category", SoundCategory.MASTER.getCategoryName()));
        soundList.setSoundCategory(category);
        Validate.notNull(category, "Invalid category");

        if (jsonObject.has("sounds"))
        {
            JsonArray jsonArray = JsonUtils.getJsonArray(jsonObject, "sounds");

            for (int index = 0; index < jsonArray.size(); index++)
            {
                JsonElement jsonElement = jsonArray.get(index);
                SoundList.SoundEntry soundlist$soundentry = new SoundList.SoundEntry();

                if (JsonUtils.isString(jsonElement))
                {
                    soundlist$soundentry.setSoundEntryName(JsonUtils.getString(jsonElement, "sound"));
                }
                else
                {
                    JsonObject soundObject = JsonUtils.getJsonObject(jsonElement, "sound");
                    soundlist$soundentry.setSoundEntryName(JsonUtils.getString(soundObject, "name"));

                    if (soundObject.has("type"))
                    {
                        SoundList.SoundEntry.Type soundlist$soundentry$type = SoundList.SoundEntry.Type.getType(JsonUtils.getString(soundObject, "type"));
                        Validate.notNull(soundlist$soundentry$type, "Invalid type");
                        soundlist$soundentry.setSoundEntryType(soundlist$soundentry$type);
                    }

                    if (soundObject.has("volume"))
                    {
                        float volumeIn = JsonUtils.getFloat(soundObject, "volume");
                        Validate.isTrue(volumeIn > 0.0F, "Invalid volume");
                        soundlist$soundentry.setSoundEntryVolume(volumeIn);
                    }

                    if (soundObject.has("pitch"))
                    {
                        float pitchIn = JsonUtils.getFloat(soundObject, "pitch");
                        Validate.isTrue(pitchIn > 0.0F, "Invalid pitch");
                        soundlist$soundentry.setSoundEntryPitch(pitchIn);
                    }

                    if (soundObject.has("weight"))
                    {
                        int weightIn = JsonUtils.getInt(soundObject, "weight");
                        Validate.isTrue(weightIn > 0, "Invalid weight");
                        soundlist$soundentry.setSoundEntryWeight(weightIn);
                    }

                    if (soundObject.has("stream"))
                    {
                        soundlist$soundentry.setStreaming(JsonUtils.getBoolean(soundObject, "stream"));
                    }
                }

                soundList.getSoundList().add(soundlist$soundentry);
            }
        }

        return soundList;
    }
}
