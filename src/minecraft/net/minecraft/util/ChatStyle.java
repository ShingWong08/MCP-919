package net.minecraft.util;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;

public class ChatStyle
{
    private ChatStyle parentStyle;
    private EnumChatFormatting color;
    private Boolean bold;
    private Boolean italic;
    private Boolean underlined;
    private Boolean strikethrough;
    private Boolean obfuscated;
    private ClickEvent chatClickEvent;
    private HoverEvent chatHoverEvent;
    private String insertion;
    private static final ChatStyle rootStyle = new ChatStyle()
    {
        @Override
        public EnumChatFormatting getColor()
        {
            return null;
        }
        @Override
        public boolean getBold()
        {
            return false;
        }
        @Override
        public boolean getItalic()
        {
            return false;
        }
        @Override
        public boolean getStrikethrough()
        {
            return false;
        }
        @Override
        public boolean getUnderlined()
        {
            return false;
        }
        @Override
        public boolean getObfuscated()
        {
            return false;
        }
        @Override
        public ClickEvent getChatClickEvent()
        {
            return null;
        }
        @Override
        public HoverEvent getChatHoverEvent()
        {
            return null;
        }
        @Override
        public String getInsertion()
        {
            return null;
        }
        @Override
        public ChatStyle setColor(EnumChatFormatting color)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public ChatStyle setBold(Boolean boldIn)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public ChatStyle setItalic(Boolean italic)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public ChatStyle setStrikethrough(Boolean strikethrough)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public ChatStyle setUnderlined(Boolean underlined)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public ChatStyle setObfuscated(Boolean obfuscated)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public ChatStyle setChatClickEvent(ClickEvent event)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public ChatStyle setChatHoverEvent(HoverEvent event)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public ChatStyle setParentStyle(ChatStyle parent)
        {
            throw new UnsupportedOperationException();
        }
        @Override
        public String toString()
        {
            return "Style.ROOT";
        }
        @Override
        public ChatStyle createShallowCopy()
        {
            return this;
        }
        @Override
        public ChatStyle createDeepCopy()
        {
            return this;
        }
        @Override
        public String getFormattingCode()
        {
            return "";
        }
    };

    public EnumChatFormatting getColor()
    {
        return this.color == null ? this.getParent().getColor() : this.color;
    }

    public boolean getBold()
    {
        return this.bold == null ? this.getParent().getBold() : this.bold;
    }

    public boolean getItalic()
    {
        return this.italic == null ? this.getParent().getItalic() : this.italic;
    }

    public boolean getStrikethrough()
    {
        return this.strikethrough == null ? this.getParent().getStrikethrough() : this.strikethrough;
    }

    public boolean getUnderlined()
    {
        return this.underlined == null ? this.getParent().getUnderlined() : this.underlined;
    }

    public boolean getObfuscated()
    {
        return this.obfuscated == null ? this.getParent().getObfuscated() : this.obfuscated;
    }

    public boolean isEmpty()
    {
        return this.bold == null
               && this.italic == null
               && this.strikethrough == null
               && this.underlined == null
               && this.obfuscated == null
               && this.color == null
               && this.chatClickEvent == null
               && this.chatHoverEvent == null;
    }

    public ClickEvent getChatClickEvent()
    {
        return this.chatClickEvent == null ? this.getParent().getChatClickEvent() : this.chatClickEvent;
    }

    public HoverEvent getChatHoverEvent()
    {
        return this.chatHoverEvent == null ? this.getParent().getChatHoverEvent() : this.chatHoverEvent;
    }

    public String getInsertion()
    {
        return this.insertion == null ? this.getParent().getInsertion() : this.insertion;
    }

    public ChatStyle setColor(EnumChatFormatting color)
    {
        this.color = color;
        return this;
    }

    public ChatStyle setBold(Boolean boldIn)
    {
        this.bold = boldIn;
        return this;
    }

    public ChatStyle setItalic(Boolean italic)
    {
        this.italic = italic;
        return this;
    }

    public ChatStyle setStrikethrough(Boolean strikethrough)
    {
        this.strikethrough = strikethrough;
        return this;
    }

    public ChatStyle setUnderlined(Boolean underlined)
    {
        this.underlined = underlined;
        return this;
    }

    public ChatStyle setObfuscated(Boolean obfuscated)
    {
        this.obfuscated = obfuscated;
        return this;
    }

    public ChatStyle setChatClickEvent(ClickEvent event)
    {
        this.chatClickEvent = event;
        return this;
    }

    public ChatStyle setChatHoverEvent(HoverEvent event)
    {
        this.chatHoverEvent = event;
        return this;
    }

    public ChatStyle setInsertion(String insertion)
    {
        this.insertion = insertion;
        return this;
    }

    public ChatStyle setParentStyle(ChatStyle parent)
    {
        this.parentStyle = parent;
        return this;
    }

    public String getFormattingCode()
    {
        if (this.isEmpty())
        {
            return this.parentStyle != null ? this.parentStyle.getFormattingCode() : "";
        }

        StringBuilder stringBuilder = new StringBuilder();

        if (this.getColor() != null)
        {
            stringBuilder.append(this.getColor());
        }

        if (this.getBold())
        {
            stringBuilder.append(EnumChatFormatting.BOLD);
        }

        if (this.getItalic())
        {
            stringBuilder.append(EnumChatFormatting.ITALIC);
        }

        if (this.getUnderlined())
        {
            stringBuilder.append(EnumChatFormatting.UNDERLINE);
        }

        if (this.getObfuscated())
        {
            stringBuilder.append(EnumChatFormatting.OBFUSCATED);
        }

        if (this.getStrikethrough())
        {
            stringBuilder.append(EnumChatFormatting.STRIKETHROUGH);
        }

        return stringBuilder.toString();
    }

    private ChatStyle getParent()
    {
        return this.parentStyle == null ? rootStyle : this.parentStyle;
    }

    @Override
    public String toString()
    {
        return "Style{hasParent="
               + (this.parentStyle != null)
               + ", color="
               + this.color
               + ", bold="
               + this.bold
               + ", italic="
               + this.italic
               + ", underlined="
               + this.underlined
               + ", obfuscated="
               + this.obfuscated
               + ", clickEvent="
               + this.getChatClickEvent()
               + ", hoverEvent="
               + this.getChatHoverEvent()
               + ", insertion="
               + this.getInsertion()
               + '}';
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }

        if (!(p_equals_1_ instanceof ChatStyle))
        {
            return false;
        }

        ChatStyle chatStyle = (ChatStyle)p_equals_1_;
        return this.getBold() == chatStyle.getBold()
               && this.getColor() == chatStyle.getColor()
               && this.getItalic() == chatStyle.getItalic()
               && this.getObfuscated() == chatStyle.getObfuscated()
               && this.getStrikethrough() == chatStyle.getStrikethrough()
               && this.getUnderlined() == chatStyle.getUnderlined()
               && (this.getChatClickEvent() != null ? this.getChatClickEvent().equals(chatStyle.getChatClickEvent()) : chatStyle.getChatClickEvent() == null)
               && (this.getChatHoverEvent() != null ? this.getChatHoverEvent().equals(chatStyle.getChatHoverEvent()) : chatStyle.getChatHoverEvent() == null)
               && (this.getInsertion() != null ? this.getInsertion().equals(chatStyle.getInsertion()) : chatStyle.getInsertion() == null);
    }

    @Override
    public int hashCode()
    {
        int hash = this.color.hashCode();
        hash = 31 * hash + this.bold.hashCode();
        hash = 31 * hash + this.italic.hashCode();
        hash = 31 * hash + this.underlined.hashCode();
        hash = 31 * hash + this.strikethrough.hashCode();
        hash = 31 * hash + this.obfuscated.hashCode();
        hash = 31 * hash + this.chatClickEvent.hashCode();
        hash = 31 * hash + this.chatHoverEvent.hashCode();
        return 31 * hash + this.insertion.hashCode();
    }

    public ChatStyle createShallowCopy()
    {
        ChatStyle chatStyle = new ChatStyle();
        chatStyle.bold = this.bold;
        chatStyle.italic = this.italic;
        chatStyle.strikethrough = this.strikethrough;
        chatStyle.underlined = this.underlined;
        chatStyle.obfuscated = this.obfuscated;
        chatStyle.color = this.color;
        chatStyle.chatClickEvent = this.chatClickEvent;
        chatStyle.chatHoverEvent = this.chatHoverEvent;
        chatStyle.parentStyle = this.parentStyle;
        chatStyle.insertion = this.insertion;
        return chatStyle;
    }

    public ChatStyle createDeepCopy()
    {
        ChatStyle chatStyle = new ChatStyle();
        chatStyle.setBold(this.getBold());
        chatStyle.setItalic(this.getItalic());
        chatStyle.setStrikethrough(this.getStrikethrough());
        chatStyle.setUnderlined(this.getUnderlined());
        chatStyle.setObfuscated(this.getObfuscated());
        chatStyle.setColor(this.getColor());
        chatStyle.setChatClickEvent(this.getChatClickEvent());
        chatStyle.setChatHoverEvent(this.getChatHoverEvent());
        chatStyle.setInsertion(this.getInsertion());
        return chatStyle;
    }

    public static class Serializer implements JsonDeserializer<ChatStyle>, JsonSerializer<ChatStyle>
    {
        public ChatStyle deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            if (p_deserialize_1_.isJsonObject())
            {
                ChatStyle chatStyle = new ChatStyle();
                JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();

                if (asJsonObject == null)
                {
                    return null;
                }

                if (asJsonObject.has("bold"))
                {
                    chatStyle.bold = asJsonObject.get("bold").getAsBoolean();
                }

                if (asJsonObject.has("italic"))
                {
                    chatStyle.italic = asJsonObject.get("italic").getAsBoolean();
                }

                if (asJsonObject.has("underlined"))
                {
                    chatStyle.underlined = asJsonObject.get("underlined").getAsBoolean();
                }

                if (asJsonObject.has("strikethrough"))
                {
                    chatStyle.strikethrough = asJsonObject.get("strikethrough").getAsBoolean();
                }

                if (asJsonObject.has("obfuscated"))
                {
                    chatStyle.obfuscated = asJsonObject.get("obfuscated").getAsBoolean();
                }

                if (asJsonObject.has("color"))
                {
                    chatStyle.color = p_deserialize_3_.deserialize(asJsonObject.get("color"), EnumChatFormatting.class);
                }

                if (asJsonObject.has("insertion"))
                {
                    chatStyle.insertion = asJsonObject.get("insertion").getAsString();
                }

                if (asJsonObject.has("clickEvent"))
                {
                    JsonObject clickEventJson = asJsonObject.getAsJsonObject("clickEvent");

                    if (clickEventJson != null)
                    {
                        JsonPrimitive asJsonPrimitive = clickEventJson.getAsJsonPrimitive("action");
                        ClickEvent.Action clickevent$action = asJsonPrimitive == null ? null : ClickEvent.Action.getValueByCanonicalName(asJsonPrimitive.getAsString());
                        JsonPrimitive clickValuePrimitive = clickEventJson.getAsJsonPrimitive("value");
                        String theValue = clickValuePrimitive == null ? null : clickValuePrimitive.getAsString();

                        if (clickevent$action != null && theValue != null && clickevent$action.shouldAllowInChat())
                        {
                            chatStyle.chatClickEvent = new ClickEvent(clickevent$action, theValue);
                        }
                    }
                }

                if (asJsonObject.has("hoverEvent"))
                {
                    JsonObject hoverEventJson = asJsonObject.getAsJsonObject("hoverEvent");

                    if (hoverEventJson != null)
                    {
                        JsonPrimitive hoverActionPrimitive = hoverEventJson.getAsJsonPrimitive("action");
                        HoverEvent.Action hoverevent$action = hoverActionPrimitive == null ? null : HoverEvent.Action.getValueByCanonicalName(hoverActionPrimitive.getAsString());
                        IChatComponent chatComponent = p_deserialize_3_.deserialize(hoverEventJson.get("value"), IChatComponent.class);

                        if (hoverevent$action != null && chatComponent != null && hoverevent$action.shouldAllowInChat())
                        {
                            chatStyle.chatHoverEvent = new HoverEvent(hoverevent$action, chatComponent);
                        }
                    }
                }

                return chatStyle;
            }
            else
            {
                return null;
            }
        }

        public JsonElement serialize(ChatStyle p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_)
        {
            if (p_serialize_1_.isEmpty())
            {
                return null;
            }

            JsonObject jsonObject = new JsonObject();

            if (p_serialize_1_.bold != null)
            {
                jsonObject.addProperty("bold", p_serialize_1_.bold);
            }

            if (p_serialize_1_.italic != null)
            {
                jsonObject.addProperty("italic", p_serialize_1_.italic);
            }

            if (p_serialize_1_.underlined != null)
            {
                jsonObject.addProperty("underlined", p_serialize_1_.underlined);
            }

            if (p_serialize_1_.strikethrough != null)
            {
                jsonObject.addProperty("strikethrough", p_serialize_1_.strikethrough);
            }

            if (p_serialize_1_.obfuscated != null)
            {
                jsonObject.addProperty("obfuscated", p_serialize_1_.obfuscated);
            }

            if (p_serialize_1_.color != null)
            {
                jsonObject.add("color", p_serialize_3_.serialize(p_serialize_1_.color));
            }

            if (p_serialize_1_.insertion != null)
            {
                jsonObject.add("insertion", p_serialize_3_.serialize(p_serialize_1_.insertion));
            }

            if (p_serialize_1_.chatClickEvent != null)
            {
                JsonObject clickEventJson = new JsonObject();
                clickEventJson.addProperty("action", p_serialize_1_.chatClickEvent.getAction().getCanonicalName());
                clickEventJson.addProperty("value", p_serialize_1_.chatClickEvent.getValue());
                jsonObject.add("clickEvent", clickEventJson);
            }

            if (p_serialize_1_.chatHoverEvent != null)
            {
                JsonObject hoverEventJson = new JsonObject();
                hoverEventJson.addProperty("action", p_serialize_1_.chatHoverEvent.getAction().getCanonicalName());
                hoverEventJson.add("value", p_serialize_3_.serialize(p_serialize_1_.chatHoverEvent.getValue()));
                jsonObject.add("hoverEvent", hoverEventJson);
            }

            return jsonObject;
        }
    }
}
