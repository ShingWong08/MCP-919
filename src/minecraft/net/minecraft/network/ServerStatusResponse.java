package net.minecraft.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Type;
import java.util.UUID;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.JsonUtils;

public class ServerStatusResponse
{
    private IChatComponent serverMotd;
    private ServerStatusResponse.PlayerCountData playerCount;
    private ServerStatusResponse.MinecraftProtocolVersionIdentifier protocolVersion;
    private String favicon;

    public IChatComponent getServerDescription()
    {
        return this.serverMotd;
    }

    public void setServerDescription(IChatComponent motd)
    {
        this.serverMotd = motd;
    }

    public ServerStatusResponse.PlayerCountData getPlayerCountData()
    {
        return this.playerCount;
    }

    public void setPlayerCountData(ServerStatusResponse.PlayerCountData countData)
    {
        this.playerCount = countData;
    }

    public ServerStatusResponse.MinecraftProtocolVersionIdentifier getProtocolVersionInfo()
    {
        return this.protocolVersion;
    }

    public void setProtocolVersionInfo(ServerStatusResponse.MinecraftProtocolVersionIdentifier protocolVersionData)
    {
        this.protocolVersion = protocolVersionData;
    }

    public void setFavicon(String faviconBlob)
    {
        this.favicon = faviconBlob;
    }

    public String getFavicon()
    {
        return this.favicon;
    }

    public static class MinecraftProtocolVersionIdentifier
    {
        private final String name;
        private final int protocol;

        public MinecraftProtocolVersionIdentifier(String nameIn, int protocolIn)
        {
            this.name = nameIn;
            this.protocol = protocolIn;
        }

        public String getName()
        {
            return this.name;
        }

        public int getProtocol()
        {
            return this.protocol;
        }

        public static class Serializer
            implements JsonDeserializer<ServerStatusResponse.MinecraftProtocolVersionIdentifier>,
            JsonSerializer<ServerStatusResponse.MinecraftProtocolVersionIdentifier>
        {
            public ServerStatusResponse.MinecraftProtocolVersionIdentifier deserialize(
                JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_
            ) throws JsonParseException
            {
                JsonObject jsonObject = JsonUtils.getJsonObject(p_deserialize_1_, "version");
                return new ServerStatusResponse.MinecraftProtocolVersionIdentifier(
                           JsonUtils.getString(jsonObject, "name"), JsonUtils.getInt(jsonObject, "protocol")
                       );
            }

            public JsonElement serialize(
                ServerStatusResponse.MinecraftProtocolVersionIdentifier p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_
            )
            {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("name", p_serialize_1_.getName());
                jsonObject.addProperty("protocol", p_serialize_1_.getProtocol());
                return jsonObject;
            }
        }
    }

    public static class PlayerCountData
    {
        private final int maxPlayers;
        private final int onlinePlayerCount;
        private GameProfile[] players;

        public PlayerCountData(int maxOnlinePlayers, int onlinePlayers)
        {
            this.maxPlayers = maxOnlinePlayers;
            this.onlinePlayerCount = onlinePlayers;
        }

        public int getMaxPlayers()
        {
            return this.maxPlayers;
        }

        public int getOnlinePlayerCount()
        {
            return this.onlinePlayerCount;
        }

        public GameProfile[] getPlayers()
        {
            return this.players;
        }

        public void setPlayers(GameProfile[] playersIn)
        {
            this.players = playersIn;
        }

        public static class Serializer implements JsonDeserializer<ServerStatusResponse.PlayerCountData>, JsonSerializer<ServerStatusResponse.PlayerCountData>
        {
            public ServerStatusResponse.PlayerCountData deserialize(
                JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_
            ) throws JsonParseException
            {
                JsonObject jsonObject = JsonUtils.getJsonObject(p_deserialize_1_, "players");
                ServerStatusResponse.PlayerCountData serverstatusresponse$playercountdata = new ServerStatusResponse.PlayerCountData(
                    JsonUtils.getInt(jsonObject, "max"), JsonUtils.getInt(jsonObject, "online")
                );

                if (JsonUtils.isJsonArray(jsonObject, "sample"))
                {
                    JsonArray jsonArray = JsonUtils.getJsonArray(jsonObject, "sample");

                    if (jsonArray.size() > 0)
                    {
                        GameProfile[] gameProfiles = new GameProfile[jsonArray.size()];

                        for (int index = 0; index < gameProfiles.length; index++)
                        {
                            JsonObject playerObject = JsonUtils.getJsonObject(jsonArray.get(index), "player[" + index + "]");
                            String string = JsonUtils.getString(playerObject, "id");
                            gameProfiles[index] = new GameProfile(UUID.fromString(string), JsonUtils.getString(playerObject, "name"));
                        }

                        serverstatusresponse$playercountdata.setPlayers(gameProfiles);
                    }
                }

                return serverstatusresponse$playercountdata;
            }

            public JsonElement serialize(ServerStatusResponse.PlayerCountData p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_)
            {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("max", p_serialize_1_.getMaxPlayers());
                jsonObject.addProperty("online", p_serialize_1_.getOnlinePlayerCount());

                if (p_serialize_1_.getPlayers() != null && p_serialize_1_.getPlayers().length > 0)
                {
                    JsonArray jsonArray = new JsonArray();

                    for (int index = 0; index < p_serialize_1_.getPlayers().length; index++)
                    {
                        JsonObject playerObject = new JsonObject();
                        UUID id = p_serialize_1_.getPlayers()[index].id();
                        playerObject.addProperty("id", id == null ? "" : id.toString());
                        playerObject.addProperty("name", p_serialize_1_.getPlayers()[index].name());
                        jsonArray.add(playerObject);
                    }

                    jsonObject.add("sample", jsonArray);
                }

                return jsonObject;
            }
        }
    }

    public static class Serializer implements JsonDeserializer<ServerStatusResponse>, JsonSerializer<ServerStatusResponse>
    {
        public ServerStatusResponse deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            JsonObject jsonObject = JsonUtils.getJsonObject(p_deserialize_1_, "status");
            ServerStatusResponse serverStatusResponse = new ServerStatusResponse();

            if (jsonObject.has("description"))
            {
                serverStatusResponse.setServerDescription(p_deserialize_3_.deserialize(jsonObject.get("description"), IChatComponent.class));
            }

            if (jsonObject.has("players"))
            {
                serverStatusResponse.setPlayerCountData(p_deserialize_3_.deserialize(jsonObject.get("players"), ServerStatusResponse.PlayerCountData.class));
            }

            if (jsonObject.has("version"))
            {
                serverStatusResponse.setProtocolVersionInfo(
                    p_deserialize_3_.deserialize(jsonObject.get("version"), ServerStatusResponse.MinecraftProtocolVersionIdentifier.class)
                );
            }

            if (jsonObject.has("favicon"))
            {
                serverStatusResponse.setFavicon(JsonUtils.getString(jsonObject, "favicon"));
            }

            return serverStatusResponse;
        }

        public JsonElement serialize(ServerStatusResponse p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_)
        {
            JsonObject jsonObject = new JsonObject();

            if (p_serialize_1_.getServerDescription() != null)
            {
                jsonObject.add("description", p_serialize_3_.serialize(p_serialize_1_.getServerDescription()));
            }

            if (p_serialize_1_.getPlayerCountData() != null)
            {
                jsonObject.add("players", p_serialize_3_.serialize(p_serialize_1_.getPlayerCountData()));
            }

            if (p_serialize_1_.getProtocolVersionInfo() != null)
            {
                jsonObject.add("version", p_serialize_3_.serialize(p_serialize_1_.getProtocolVersionInfo()));
            }

            if (p_serialize_1_.getFavicon() != null)
            {
                jsonObject.addProperty("favicon", p_serialize_1_.getFavicon());
            }

            return jsonObject;
        }
    }
}
