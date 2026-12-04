package net.minecraft.client.util;

import com.google.common.collect.Lists;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import org.apache.commons.lang3.StringUtils;

public class JsonException extends IOException
{
    private final List<JsonException.Entry> entries = Lists.newArrayList();
    private final String exceptionMessage;

    public JsonException(String message)
    {
        this.entries.add(new JsonException.Entry());
        this.exceptionMessage = message;
    }

    public JsonException(String message, Throwable cause)
    {
        super(cause);
        this.entries.add(new JsonException.Entry());
        this.exceptionMessage = message;
    }

    public void prependJsonKey(String key)
    {
        this.entries.get(0).addJsonKey(key);
    }

    public void setFilenameAndFlush(String filenameIn)
    {
        this.entries.get(0).filename = filenameIn;
        this.entries.add(0, new JsonException.Entry());
    }

    @Override
    public String getMessage()
    {
        return "Invalid " + this.entries.get(this.entries.size() - 1).toString() + ": " + this.exceptionMessage;
    }

    public static JsonException forException(Exception exception)
    {
        if (exception instanceof JsonException)
        {
            return (JsonException)exception;
        }

        String message = exception.getMessage();

        if (exception instanceof FileNotFoundException)
        {
            message = "File not found";
        }

        return new JsonException(message, exception);
    }

    public static class Entry
    {
        private String filename = null;
        private final List<String> jsonKeys = Lists.newArrayList();

        private Entry()
        {
        }

        private void addJsonKey(String key)
        {
            this.jsonKeys.add(0, key);
        }

        public String getJsonKeys()
        {
            return StringUtils.join(this.jsonKeys, "->");
        }

        @Override
        public String toString()
        {
            if (this.filename != null)
            {
                return !this.jsonKeys.isEmpty() ? this.filename + " " + this.getJsonKeys() : this.filename;
            }
            else
            {
                return !this.jsonKeys.isEmpty() ? "(Unknown file) " + this.getJsonKeys() : "(Unknown file)";
            }
        }
    }
}
