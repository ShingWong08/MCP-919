package net.minecraft.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map.Entry;

public interface IChatComponent extends Iterable<IChatComponent>
{
    IChatComponent setChatStyle(ChatStyle style);

    ChatStyle getChatStyle();

    IChatComponent appendText(String text);

    IChatComponent appendSibling(IChatComponent component);

    String getUnformattedTextForChat();

    String getUnformattedText();

    String getFormattedText();

    List<IChatComponent> getSiblings();

    IChatComponent createCopy();

    class Serializer implements JsonDeserializer<IChatComponent>, JsonSerializer<IChatComponent>
    {
        private static final Gson GSON;

        public IChatComponent deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            if (p_deserialize_1_.isJsonPrimitive())
            {
                return new ChatComponentText(p_deserialize_1_.getAsString());
            }

            if (!p_deserialize_1_.isJsonObject())
            {
                if (p_deserialize_1_.isJsonArray())
                {
                    JsonArray asJsonArray = p_deserialize_1_.getAsJsonArray();
                    IChatComponent chatComponent = null;

                    for (JsonElement jsonElement : asJsonArray)
                    {
                        IChatComponent partComponent = this.deserialize(jsonElement, jsonElement.getClass(), p_deserialize_3_);

                        if (chatComponent == null)
                        {
                            chatComponent = partComponent;
                        }
                        else
                        {
                            chatComponent.appendSibling(partComponent);
                        }
                    }

                    return chatComponent;
                }
                else
                {
                    throw new JsonParseException("Don't know how to turn " + p_deserialize_1_.toString() + " into a Component");
                }
            }
            else
            {
                JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
                IChatComponent resultComponent;

                if (asJsonObject.has("text"))
                {
                    resultComponent = new ChatComponentText(asJsonObject.get("text").getAsString());
                }
                else if (asJsonObject.has("translate"))
                {
                    String asString = asJsonObject.get("translate").getAsString();

                    if (asJsonObject.has("with"))
                    {
                        JsonArray translationArgsJson = asJsonObject.getAsJsonArray("with");
                        Object[] objects = new Object[translationArgsJson.size()];

                        for (int index = 0; index < objects.length; index++)
                        {
                            objects[index] = this.deserialize(translationArgsJson.get(index), p_deserialize_2_, p_deserialize_3_);

                            if (objects[index] instanceof ChatComponentText)
                            {
                                ChatComponentText chatComponentText = (ChatComponentText)objects[index];

                                if (chatComponentText.getChatStyle().isEmpty() && chatComponentText.getSiblings().isEmpty())
                                {
                                    objects[index] = chatComponentText.getChatComponentText_TextValue();
                                }
                            }
                        }

                        resultComponent = new ChatComponentTranslation(asString, objects);
                    }
                    else
                    {
                        resultComponent = new ChatComponentTranslation(asString);
                    }
                }
                else if (asJsonObject.has("score"))
                {
                    JsonObject scoreJson = asJsonObject.getAsJsonObject("score");

                    if (!scoreJson.has("name") || !scoreJson.has("objective"))
                    {
                        throw new JsonParseException("A score component needs a least a name and an objective");
                    }

                    resultComponent = new ChatComponentScore(JsonUtils.getString(scoreJson, "name"), JsonUtils.getString(scoreJson, "objective"));

                    if (scoreJson.has("value"))
                    {
                        ((ChatComponentScore)resultComponent).setValue(JsonUtils.getString(scoreJson, "value"));
                    }
                }
                else
                {
                    if (!asJsonObject.has("selector"))
                    {
                        throw new JsonParseException("Don't know how to turn " + p_deserialize_1_.toString() + " into a Component");
                    }

                    resultComponent = new ChatComponentSelector(JsonUtils.getString(asJsonObject, "selector"));
                }

                if (asJsonObject.has("extra"))
                {
                    JsonArray extraJson = asJsonObject.getAsJsonArray("extra");

                    if (extraJson.size() <= 0)
                    {
                        throw new JsonParseException("Unexpected empty array of components");
                    }

                    for (int extraIndex = 0; extraIndex < extraJson.size(); extraIndex++)
                    {
                        resultComponent.appendSibling(this.deserialize(extraJson.get(extraIndex), p_deserialize_2_, p_deserialize_3_));
                    }
                }

                resultComponent.setChatStyle(p_deserialize_3_.deserialize(p_deserialize_1_, ChatStyle.class));
                return resultComponent;
            }
        }

        private void serializeChatStyle(ChatStyle style, JsonObject object, JsonSerializationContext ctx)
        {
            JsonElement jsonElement = ctx.serialize(style);

            if (jsonElement.isJsonObject())
            {
                JsonObject jsonObject = (JsonObject)jsonElement;

                for (Entry<String, JsonElement> entry : jsonObject.entrySet())
                {
                    object.add(entry.getKey(), entry.getValue());
                }
            }
        }

        public JsonElement serialize(IChatComponent p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_)
        {
            if (p_serialize_1_ instanceof ChatComponentText && p_serialize_1_.getChatStyle().isEmpty() && p_serialize_1_.getSiblings().isEmpty())
            {
                return new JsonPrimitive(((ChatComponentText)p_serialize_1_).getChatComponentText_TextValue());
            }

            JsonObject jsonObject = new JsonObject();

            if (!p_serialize_1_.getChatStyle().isEmpty())
            {
                this.serializeChatStyle(p_serialize_1_.getChatStyle(), jsonObject, p_serialize_3_);
            }

            if (!p_serialize_1_.getSiblings().isEmpty())
            {
                JsonArray jsonArray = new JsonArray();

                for (IChatComponent chatComponent : p_serialize_1_.getSiblings())
                {
                    jsonArray.add(this.serialize(chatComponent, chatComponent.getClass(), p_serialize_3_));
                }

                jsonObject.add("extra", jsonArray);
            }

            if (p_serialize_1_ instanceof ChatComponentText)
            {
                jsonObject.addProperty("text", ((ChatComponentText)p_serialize_1_).getChatComponentText_TextValue());
            }
            else if (p_serialize_1_ instanceof ChatComponentTranslation)
            {
                ChatComponentTranslation chatComponentTranslation = (ChatComponentTranslation)p_serialize_1_;
                jsonObject.addProperty("translate", chatComponentTranslation.getKey());

                if (chatComponentTranslation.getFormatArgs() != null && chatComponentTranslation.getFormatArgs().length > 0)
                {
                    JsonArray translationArgsJson = new JsonArray();

                    for (Object object : chatComponentTranslation.getFormatArgs())
                    {
                        if (object instanceof IChatComponent)
                        {
                            translationArgsJson.add(this.serialize((IChatComponent)object, object.getClass(), p_serialize_3_));
                        }
                        else
                        {
                            translationArgsJson.add(new JsonPrimitive(String.valueOf(object)));
                        }
                    }

                    jsonObject.add("with", translationArgsJson);
                }
            }
            else if (p_serialize_1_ instanceof ChatComponentScore)
            {
                ChatComponentScore chatComponentScore = (ChatComponentScore)p_serialize_1_;
                JsonObject scoreJson = new JsonObject();
                scoreJson.addProperty("name", chatComponentScore.getName());
                scoreJson.addProperty("objective", chatComponentScore.getObjective());
                scoreJson.addProperty("value", chatComponentScore.getUnformattedTextForChat());
                jsonObject.add("score", scoreJson);
            }
            else
            {
                if (!(p_serialize_1_ instanceof ChatComponentSelector))
                {
                    throw new IllegalArgumentException("Don't know how to serialize " + p_serialize_1_ + " as a Component");
                }

                ChatComponentSelector chatComponentSelector = (ChatComponentSelector)p_serialize_1_;
                jsonObject.addProperty("selector", chatComponentSelector.getSelector());
            }

            return jsonObject;
        }

        public static String componentToJson(IChatComponent component)
        {
            return GSON.toJson(component);
        }

        public static IChatComponent jsonToComponent(String json)
        {
            return GSON.fromJson(json, IChatComponent.class);
        }

        static
        {
            GsonBuilder gsonBuilder = new GsonBuilder();
            gsonBuilder.registerTypeHierarchyAdapter(IChatComponent.class, new IChatComponent.Serializer());
            gsonBuilder.registerTypeHierarchyAdapter(ChatStyle.class, new ChatStyle.Serializer());
            gsonBuilder.registerTypeAdapterFactory(new EnumTypeAdapterFactory());
            GSON = gsonBuilder.create();
        }
    }
}
