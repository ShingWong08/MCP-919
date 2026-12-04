package net.minecraft.server.management;

import com.google.common.base.Charsets;
import com.google.common.collect.Iterators;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.io.Files;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.services.response.NameAndId;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import org.apache.commons.io.IOUtils;

public class PlayerProfileCache
{
    public static final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z");
    private final Map<String, PlayerProfileCache.ProfileEntry> usernameToProfileEntryMap = Maps.newHashMap();
    private final Map<UUID, PlayerProfileCache.ProfileEntry> uuidToProfileEntryMap = Maps.newHashMap();
    private final LinkedList<GameProfile> gameProfiles = Lists.newLinkedList();
    private final MinecraftServer mcServer;
    protected final Gson gson;
    private final File usercacheFile;
    private static final ParameterizedType TYPE = new ParameterizedType()
    {
        @Override
        public Type[] getActualTypeArguments()
        {
            return new Type[] {PlayerProfileCache.ProfileEntry.class};
        }
        @Override
        public Type getRawType()
        {
            return List.class;
        }
        @Override
        public Type getOwnerType()
        {
            return null;
        }
    };

    public PlayerProfileCache(MinecraftServer server, File cacheFile)
    {
        this.mcServer = server;
        this.usercacheFile = cacheFile;
        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeHierarchyAdapter(PlayerProfileCache.ProfileEntry.class, new PlayerProfileCache.Serializer());
        this.gson = gsonBuilder.create();
        this.load();
    }

    /**
     * Looks a player up by name with the profile service. An offline-mode server falls back to the
     * offline UUID for names the service does not know or cannot be reached for.
     *
     * Parameters:
     *     Mandatory:
     *         - server (MinecraftServer): The server, for its profile repository and online mode.
     *         - username (String): The name to look up.
     * Returns:
     *     GameProfile: The profile without properties, or null when an online-mode server finds no such player.
     */
    private static GameProfile getGameProfile(MinecraftServer server, String username)
    {
        Optional<NameAndId> nameAndId = server.getGameProfileRepository().findProfileByName(username);

        if (nameAndId.isPresent())
        {
            return new GameProfile(nameAndId.get().id(), nameAndId.get().name());
        }

        if (server.isServerInOnlineMode())
        {
            return null;
        }

        return new GameProfile(EntityPlayer.getOfflineUUID(username), username);
    }

    public void addEntry(GameProfile gameProfile)
    {
        this.addEntry(gameProfile, null);
    }

    private void addEntry(GameProfile gameProfile, Date expirationDate)
    {
        UUID id = gameProfile.id();

        if (expirationDate == null)
        {
            Calendar instance = Calendar.getInstance();
            instance.setTime(new Date());
            instance.add(2, 1);
            expirationDate = instance.getTime();
        }

        String string = gameProfile.name().toLowerCase(Locale.ROOT);
        PlayerProfileCache.ProfileEntry playerprofilecache$profileentry = new PlayerProfileCache.ProfileEntry(gameProfile, expirationDate);

        if (this.uuidToProfileEntryMap.containsKey(id))
        {
            PlayerProfileCache.ProfileEntry playerprofilecache$profileentry1 = this.uuidToProfileEntryMap.get(id);
            this.usernameToProfileEntryMap.remove(playerprofilecache$profileentry1.getGameProfile().name().toLowerCase(Locale.ROOT));
            this.gameProfiles.remove(playerprofilecache$profileentry1.getGameProfile());
        }

        this.usernameToProfileEntryMap.put(gameProfile.name().toLowerCase(Locale.ROOT), playerprofilecache$profileentry);
        this.uuidToProfileEntryMap.put(id, playerprofilecache$profileentry);
        this.gameProfiles.addFirst(gameProfile);
        this.save();
    }

    public GameProfile getGameProfileForUsername(String username)
    {
        String lowercaseUsername = username.toLowerCase(Locale.ROOT);
        PlayerProfileCache.ProfileEntry playerprofilecache$profileentry = this.usernameToProfileEntryMap.get(lowercaseUsername);

        if (playerprofilecache$profileentry != null && new Date().getTime() >= playerprofilecache$profileentry.expirationDate.getTime())
        {
            this.uuidToProfileEntryMap.remove(playerprofilecache$profileentry.getGameProfile().id());
            this.usernameToProfileEntryMap.remove(playerprofilecache$profileentry.getGameProfile().name().toLowerCase(Locale.ROOT));
            this.gameProfiles.remove(playerprofilecache$profileentry.getGameProfile());
            playerprofilecache$profileentry = null;
        }

        if (playerprofilecache$profileentry != null)
        {
            GameProfile gameProfile = playerprofilecache$profileentry.getGameProfile();
            this.gameProfiles.remove(gameProfile);
            this.gameProfiles.addFirst(gameProfile);
        }
        else
        {
            GameProfile fetchedProfile = getGameProfile(this.mcServer, lowercaseUsername);

            if (fetchedProfile != null)
            {
                this.addEntry(fetchedProfile);
                playerprofilecache$profileentry = this.usernameToProfileEntryMap.get(lowercaseUsername);
            }
        }

        this.save();
        return playerprofilecache$profileentry == null ? null : playerprofilecache$profileentry.getGameProfile();
    }

    public String[] getUsernames()
    {
        List<String> list = Lists.newArrayList(this.usernameToProfileEntryMap.keySet());
        return list.toArray(new String[list.size()]);
    }

    public GameProfile getProfileByUUID(UUID uuid)
    {
        PlayerProfileCache.ProfileEntry playerprofilecache$profileentry = this.uuidToProfileEntryMap.get(uuid);
        return playerprofilecache$profileentry == null ? null : playerprofilecache$profileentry.getGameProfile();
    }

    private PlayerProfileCache.ProfileEntry getByUUID(UUID uuid)
    {
        PlayerProfileCache.ProfileEntry playerprofilecache$profileentry = this.uuidToProfileEntryMap.get(uuid);

        if (playerprofilecache$profileentry != null)
        {
            GameProfile gameProfile = playerprofilecache$profileentry.getGameProfile();
            this.gameProfiles.remove(gameProfile);
            this.gameProfiles.addFirst(gameProfile);
        }

        return playerprofilecache$profileentry;
    }

    public void load()
    {
        BufferedReader bufferedReader = null;

        try
        {
            bufferedReader = Files.newReader(this.usercacheFile, Charsets.UTF_8);
            List<PlayerProfileCache.ProfileEntry> list = this.gson.fromJson(bufferedReader, TYPE);
            this.usernameToProfileEntryMap.clear();
            this.uuidToProfileEntryMap.clear();
            this.gameProfiles.clear();

            for (PlayerProfileCache.ProfileEntry playerprofilecache$profileentry : Lists.reverse(list))
            {
                if (playerprofilecache$profileentry != null)
                {
                    this.addEntry(playerprofilecache$profileentry.getGameProfile(), playerprofilecache$profileentry.getExpirationDate());
                }
            }
        }
        catch (FileNotFoundException fileNotFoundException)
        {
        }
        catch (JsonParseException jsonParseException)
        {
        }
        finally
        {
            IOUtils.closeQuietly(bufferedReader);
        }
    }

    public void save()
    {
        String string = this.gson.toJson(this.getEntriesWithLimit(1000));
        BufferedWriter bufferedWriter = null;

        try
        {
            bufferedWriter = Files.newWriter(this.usercacheFile, Charsets.UTF_8);
            bufferedWriter.write(string);
            return;
        }
        catch (FileNotFoundException fileNotFoundException)
        {
            return;
        }
        catch (IOException ioException)
        {
        }
        finally
        {
            IOUtils.closeQuietly(bufferedWriter);
        }
    }

    private List<PlayerProfileCache.ProfileEntry> getEntriesWithLimit(int limitSize)
    {
        ArrayList<PlayerProfileCache.ProfileEntry> arrayList = Lists.newArrayList();

        for (GameProfile gameProfile : Lists.newArrayList(Iterators.limit(this.gameProfiles.iterator(), limitSize)))
        {
            PlayerProfileCache.ProfileEntry playerprofilecache$profileentry = this.getByUUID(gameProfile.id());

            if (playerprofilecache$profileentry != null)
            {
                arrayList.add(playerprofilecache$profileentry);
            }
        }

        return arrayList;
    }

    class ProfileEntry
    {
        private final GameProfile gameProfile;
        private final Date expirationDate;

        private ProfileEntry(GameProfile gameProfileIn, Date expirationDateIn)
        {
            this.gameProfile = gameProfileIn;
            this.expirationDate = expirationDateIn;
        }

        public GameProfile getGameProfile()
        {
            return this.gameProfile;
        }

        public Date getExpirationDate()
        {
            return this.expirationDate;
        }
    }

    class Serializer implements JsonDeserializer<PlayerProfileCache.ProfileEntry>, JsonSerializer<PlayerProfileCache.ProfileEntry>
    {
        private Serializer()
        {
        }

        public JsonElement serialize(PlayerProfileCache.ProfileEntry p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_)
        {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("name", p_serialize_1_.getGameProfile().name());
            UUID id = p_serialize_1_.getGameProfile().id();
            jsonObject.addProperty("uuid", id == null ? "" : id.toString());
            jsonObject.addProperty("expiresOn", PlayerProfileCache.dateFormat.format(p_serialize_1_.getExpirationDate()));
            return jsonObject;
        }

        public PlayerProfileCache.ProfileEntry deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            if (p_deserialize_1_.isJsonObject())
            {
                JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
                JsonElement jsonElement = asJsonObject.get("name");
                JsonElement uuidElement = asJsonObject.get("uuid");
                JsonElement expiresOnElement = asJsonObject.get("expiresOn");

                if (jsonElement != null && uuidElement != null)
                {
                    String asString = uuidElement.getAsString();
                    String playerName = jsonElement.getAsString();
                    Date date = null;

                    if (expiresOnElement != null)
                    {
                        try
                        {
                            date = PlayerProfileCache.dateFormat.parse(expiresOnElement.getAsString());
                        }
                        catch (ParseException parseException)
                        {
                            date = null;
                        }
                    }

                    if (playerName != null && asString != null)
                    {
                        UUID uuid;

                        try
                        {
                            uuid = UUID.fromString(asString);
                        }
                        catch (Throwable throwable)
                        {
                            return null;
                        }

                        return PlayerProfileCache.this.new ProfileEntry(new GameProfile(uuid, playerName), date);
                    }
                    else
                    {
                        return null;
                    }
                }
                else
                {
                    return null;
                }
            }
            else
            {
                return null;
            }
        }
    }
}
