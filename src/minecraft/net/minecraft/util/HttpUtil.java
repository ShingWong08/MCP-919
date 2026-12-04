package net.minecraft.util;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListeningExecutorService;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.ServerSocket;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.MinecraftServer;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HttpUtil
{
    public static final ListeningExecutorService DOWNLOADER_EXECUTOR = MoreExecutors.listeningDecorator(
            Executors.newCachedThreadPool(new ThreadFactoryBuilder().setDaemon(true).setNameFormat("Downloader %d").build())
        );
    private static final AtomicInteger downloadThreadsStarted = new AtomicInteger(0);
    private static final Logger logger = LogManager.getLogger();

    public static String buildPostString(Map<String, Object> data)
    {
        StringBuilder stringBuilder = new StringBuilder();

        for (Entry<String, Object> entry : data.entrySet())
        {
            if (stringBuilder.length() > 0)
            {
                stringBuilder.append('&');
            }

            try
            {
                stringBuilder.append(URLEncoder.encode(entry.getKey(), "UTF-8"));
            }
            catch (UnsupportedEncodingException unsupportedEncodingException)
            {
                unsupportedEncodingException.printStackTrace();
            }

            if (entry.getValue() != null)
            {
                stringBuilder.append('=');

                try
                {
                    stringBuilder.append(URLEncoder.encode(entry.getValue().toString(), "UTF-8"));
                }
                catch (UnsupportedEncodingException valueEncodingException)
                {
                    valueEncodingException.printStackTrace();
                }
            }
        }

        return stringBuilder.toString();
    }

    public static String postMap(URL url, Map<String, Object> data, boolean skipLoggingErrors)
    {
        return post(url, buildPostString(data), skipLoggingErrors);
    }

    private static String post(URL url, String content, boolean skipLoggingErrors)
    {
        try
        {
            Proxy proxy = MinecraftServer.getServer() == null ? null : MinecraftServer.getServer().getServerProxy();

            if (proxy == null)
            {
                proxy = Proxy.NO_PROXY;
            }

            HttpURLConnection httpURLConnection = (HttpURLConnection)url.openConnection(proxy);
            httpURLConnection.setRequestMethod("POST");
            httpURLConnection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            httpURLConnection.setRequestProperty("Content-Length", "" + content.getBytes().length);
            httpURLConnection.setRequestProperty("Content-Language", "en-US");
            httpURLConnection.setUseCaches(false);
            httpURLConnection.setDoInput(true);
            httpURLConnection.setDoOutput(true);
            DataOutputStream dataOutputStream = new DataOutputStream(httpURLConnection.getOutputStream());
            dataOutputStream.writeBytes(content);
            dataOutputStream.flush();
            dataOutputStream.close();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(httpURLConnection.getInputStream()));
            StringBuffer stringBuffer = new StringBuffer();
            String string;

            while ((string = bufferedReader.readLine()) != null)
            {
                stringBuffer.append(string);
                stringBuffer.append('\r');
            }

            bufferedReader.close();
            return stringBuffer.toString();
        }
        catch (Exception exception)
        {
            if (!skipLoggingErrors)
            {
                logger.error("Could not post to " + url, exception);
            }

            return "";
        }
    }

    public static ListenableFuture<Object> downloadResourcePack(
        final File saveFile,
        final String packUrl,
        final Map<String, String> map,
        final int maxSize,
        final IProgressUpdate progressUpdate,
        final Proxy proxy
    )
    {
        return (ListenableFuture<Object>)DOWNLOADER_EXECUTOR.submit(new Runnable()
        {
            @Override
            public void run()
            {
                HttpURLConnection httpURLConnection = null;
                InputStream inputStream = null;
                OutputStream outputStream = null;

                if (progressUpdate != null)
                {
                    progressUpdate.resetProgressAndMessage("Downloading Resource Pack");
                    progressUpdate.displayLoadingString("Making Request...");
                }

                try
                {
                    byte[] bytes = new byte[4096];
                    URL url = new URL(packUrl);
                    httpURLConnection = (HttpURLConnection)url.openConnection(proxy);
                    float progressAmount = 0.0F;
                    float size = map.entrySet().size();

                    for (Entry<String, String> entry : map.entrySet())
                    {
                        httpURLConnection.setRequestProperty(entry.getKey(), entry.getValue());

                        if (progressUpdate != null)
                        {
                            progressUpdate.setLoadingProgress((int)(++progressAmount / size * 100.0F));
                        }
                    }

                    inputStream = httpURLConnection.getInputStream();
                    size = httpURLConnection.getContentLength();
                    int contentLength = httpURLConnection.getContentLength();

                    if (progressUpdate != null)
                    {
                        progressUpdate.displayLoadingString(String.format("Downloading file (%.2f MB)...", size / 1000.0F / 1000.0F));
                    }

                    if (saveFile.exists())
                    {
                        long existingFileSize = saveFile.length();

                        if (existingFileSize == contentLength)
                        {
                            if (progressUpdate != null)
                            {
                                progressUpdate.setDoneWorking();
                            }

                            return;
                        }

                        HttpUtil.logger.warn("Deleting " + saveFile + " as it does not match what we currently have (" + contentLength + " vs our " + existingFileSize + ").");
                        FileUtils.deleteQuietly(saveFile);
                    }
                    else if (saveFile.getParentFile() != null)
                    {
                        saveFile.getParentFile().mkdirs();
                    }

                    outputStream = new DataOutputStream(new FileOutputStream(saveFile));

                    if (maxSize > 0 && size > maxSize)
                    {
                        if (progressUpdate != null)
                        {
                            progressUpdate.setDoneWorking();
                        }

                        throw new IOException("Filesize is bigger than maximum allowed (file is " + progressAmount + ", limit is " + maxSize + ")");
                    }

                    int bytesRead = 0;

                    while (true)
                    {
                        if ((bytesRead = inputStream.read(bytes)) < 0)
                        {
                            if (progressUpdate != null)
                            {
                                progressUpdate.setDoneWorking();
                            }

                            return;
                        }

                        progressAmount += bytesRead;

                        if (progressUpdate != null)
                        {
                            progressUpdate.setLoadingProgress((int)(progressAmount / size * 100.0F));
                        }

                        if (maxSize > 0 && progressAmount > maxSize)
                        {
                            if (progressUpdate != null)
                            {
                                progressUpdate.setDoneWorking();
                            }

                            throw new IOException("Filesize was bigger than maximum allowed (got >= " + progressAmount + ", limit was " + maxSize + ")");
                        }

                        if (Thread.interrupted())
                        {
                            HttpUtil.logger.error("INTERRUPTED");

                            if (progressUpdate != null)
                            {
                                progressUpdate.setDoneWorking();
                            }

                            break;
                        }

                        outputStream.write(bytes, 0, bytesRead);
                    }
                }
                catch (Throwable throwable)
                {
                    throwable.printStackTrace();

                    if (httpURLConnection != null)
                    {
                        InputStream errorStream = httpURLConnection.getErrorStream();

                        try
                        {
                            HttpUtil.logger.error(IOUtils.toString(errorStream));
                        }
                        catch (IOException ioException)
                        {
                            ioException.printStackTrace();
                        }
                    }

                    if (progressUpdate != null)
                    {
                        progressUpdate.setDoneWorking();
                    }

                    return;
                }
                finally
                {
                    IOUtils.closeQuietly(inputStream);
                    IOUtils.closeQuietly(outputStream);
                }
            }
        });
    }

    public static int getSuitableLanPort() throws IOException
    {
        ServerSocket serverSocket = null;
        int port = -1;

        try
        {
            serverSocket = new ServerSocket(0);
            port = serverSocket.getLocalPort();
        }
        finally
        {
            try
            {
                if (serverSocket != null)
                {
                    serverSocket.close();
                }
            }
            catch (IOException ioException)
            {
            }
        }

        return port;
    }

    public static String get(URL url) throws IOException
    {
        HttpURLConnection httpURLConnection = (HttpURLConnection)url.openConnection();
        httpURLConnection.setRequestMethod("GET");
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(httpURLConnection.getInputStream()));
        StringBuilder stringBuilder = new StringBuilder();
        String string;

        while ((string = bufferedReader.readLine()) != null)
        {
            stringBuilder.append(string);
            stringBuilder.append('\r');
        }

        bufferedReader.close();
        return stringBuilder.toString();
    }
}
