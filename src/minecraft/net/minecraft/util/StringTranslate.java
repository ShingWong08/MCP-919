package net.minecraft.util;

import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Maps;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.IllegalFormatException;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class StringTranslate
{
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Pattern numericVariablePattern = Pattern.compile("%(\\d+\\$)?[\\d\\.]*[df]");
    private static final Splitter equalSignSplitter = Splitter.on('=').limit(2);
    private static StringTranslate instance = new StringTranslate();
    private final Map<String, String> languageList = Maps.newHashMap();
    private long lastUpdateTimeInMilliseconds;

    public StringTranslate()
    {
        try (InputStream resourceAsStream = StringTranslate.class.getResourceAsStream("/assets/minecraft/lang/en_US.lang"))
        {
            for (String string : new String(resourceAsStream.readAllBytes(), StandardCharsets.UTF_8).lines().toList())
            {
                if (!string.isEmpty() && string.charAt(0) != '#')
                {
                    String[] strings = Iterables.toArray(equalSignSplitter.split(string), String.class);

                    if (strings != null && strings.length == 2)
                    {
                        String key = strings[0];
                        String value = numericVariablePattern.matcher(strings[1]).replaceAll("%$1s");
                        this.languageList.put(key, value);
                    }
                }
            }

            this.lastUpdateTimeInMilliseconds = System.currentTimeMillis();
        }
        catch (IOException ioException)
        {
            LOGGER.error("Couldn't read the built-in English translations", ioException);
        }
    }

    static StringTranslate getInstance()
    {
        return instance;
    }

    public static synchronized void replaceWith(Map<String, String> map)
    {
        instance.languageList.clear();
        instance.languageList.putAll(map);
        instance.lastUpdateTimeInMilliseconds = System.currentTimeMillis();
    }

    public synchronized String translateKey(String key)
    {
        return this.tryTranslateKey(key);
    }

    public synchronized String translateKeyFormat(String key, Object... format)
    {
        String string = this.tryTranslateKey(key);

        try
        {
            return String.format(string, format);
        }
        catch (IllegalFormatException illegalFormatException)
        {
            return "Format error: " + string;
        }
    }

    private String tryTranslateKey(String key)
    {
        String string = this.languageList.get(key);
        return string == null ? key : string;
    }

    public synchronized boolean isKeyTranslated(String key)
    {
        return this.languageList.containsKey(key);
    }

    public long getLastUpdateTimeInMilliseconds()
    {
        return this.lastUpdateTimeInMilliseconds;
    }
}
