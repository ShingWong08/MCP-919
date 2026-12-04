package net.minecraft.util;

import java.io.UnsupportedEncodingException;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.EncodedKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CryptManager
{
    private static final Logger LOGGER = LogManager.getLogger();

    public static SecretKey createNewSharedKey()
    {
        try
        {
            KeyGenerator instance = KeyGenerator.getInstance("AES");
            instance.init(128);
            return instance.generateKey();
        }
        catch (NoSuchAlgorithmException noSuchAlgorithmException)
        {
            throw new Error(noSuchAlgorithmException);
        }
    }

    public static KeyPair generateKeyPair()
    {
        try
        {
            KeyPairGenerator instance = KeyPairGenerator.getInstance("RSA");
            instance.initialize(1024);
            return instance.generateKeyPair();
        }
        catch (NoSuchAlgorithmException noSuchAlgorithmException)
        {
            noSuchAlgorithmException.printStackTrace();
            LOGGER.error("Key pair generation failed!");
            return null;
        }
    }

    public static byte[] getServerIdHash(String serverId, PublicKey publicKey, SecretKey secretKey)
    {
        try
        {
            return digestOperation("SHA-1", serverId.getBytes("ISO_8859_1"), secretKey.getEncoded(), publicKey.getEncoded());
        }
        catch (UnsupportedEncodingException unsupportedEncodingException)
        {
            unsupportedEncodingException.printStackTrace();
            return null;
        }
    }

    private static byte[] digestOperation(String algorithm, byte[]... data)
    {
        try
        {
            MessageDigest instance = MessageDigest.getInstance(algorithm);

            for (byte[] bytes : data)
            {
                instance.update(bytes);
            }

            return instance.digest();
        }
        catch (NoSuchAlgorithmException noSuchAlgorithmException)
        {
            noSuchAlgorithmException.printStackTrace();
            return null;
        }
    }

    public static PublicKey decodePublicKey(byte[] encodedKey)
    {
        try
        {
            EncodedKeySpec encodedKeySpec = new X509EncodedKeySpec(encodedKey);
            KeyFactory instance = KeyFactory.getInstance("RSA");
            return instance.generatePublic(encodedKeySpec);
        }
        catch (NoSuchAlgorithmException noSuchAlgorithmException)
        {
        }
        catch (InvalidKeySpecException invalidKeySpecException)
        {
        }

        LOGGER.error("Public key reconstitute failed!");
        return null;
    }

    public static SecretKey decryptSharedKey(PrivateKey key, byte[] secretKeyEncrypted)
    {
        return new SecretKeySpec(decryptData(key, secretKeyEncrypted), "AES");
    }

    public static byte[] encryptData(Key key, byte[] data)
    {
        return cipherOperation(1, key, data);
    }

    public static byte[] decryptData(Key key, byte[] data)
    {
        return cipherOperation(2, key, data);
    }

    private static byte[] cipherOperation(int opMode, Key key, byte[] data)
    {
        try
        {
            return createTheCipherInstance(opMode, key.getAlgorithm(), key).doFinal(data);
        }
        catch (IllegalBlockSizeException illegalBlockSizeException)
        {
            illegalBlockSizeException.printStackTrace();
        }
        catch (BadPaddingException badPaddingException)
        {
            badPaddingException.printStackTrace();
        }

        LOGGER.error("Cipher data failed!");
        return null;
    }

    private static Cipher createTheCipherInstance(int opMode, String transformation, Key key)
    {
        try
        {
            Cipher instance = Cipher.getInstance(transformation);
            instance.init(opMode, key);
            return instance;
        }
        catch (InvalidKeyException invalidKeyException)
        {
            invalidKeyException.printStackTrace();
        }
        catch (NoSuchAlgorithmException noSuchAlgorithmException)
        {
            noSuchAlgorithmException.printStackTrace();
        }
        catch (NoSuchPaddingException noSuchPaddingException)
        {
            noSuchPaddingException.printStackTrace();
        }

        LOGGER.error("Cipher creation failed!");
        return null;
    }

    public static Cipher createNetCipherInstance(int opMode, Key key)
    {
        try
        {
            Cipher instance = Cipher.getInstance("AES/CFB8/NoPadding");
            instance.init(opMode, key, new IvParameterSpec(key.getEncoded()));
            return instance;
        }
        catch (GeneralSecurityException generalSecurityException)
        {
            throw new RuntimeException(generalSecurityException);
        }
    }
}
