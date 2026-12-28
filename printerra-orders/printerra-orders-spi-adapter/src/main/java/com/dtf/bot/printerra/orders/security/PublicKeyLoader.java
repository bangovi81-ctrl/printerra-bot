package com.dtf.bot.printerra.orders.security;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
public final class PublicKeyLoader {
    private PublicKeyLoader(){}
    public static RSAPublicKey load(Path path){
        try {
            if(Files.size(path)>16384) throw new IllegalArgumentException("PEM too large");
            String pem=Files.readString(path,StandardCharsets.US_ASCII).strip();
            String begin="-----BEGIN PUBLIC KEY-----",end="-----END PUBLIC KEY-----";
            if(!pem.startsWith(begin)||!pem.endsWith(end))throw new IllegalArgumentException("Expected X.509 public PEM");
            byte[] bytes=Base64.getDecoder().decode(pem.substring(begin.length(),pem.length()-end.length()).replaceAll("\\s+",""));
            var key=(RSAPublicKey)KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(bytes));
            if(key.getModulus().bitLength()<2048)throw new IllegalArgumentException("RSA key too small");
            return key;
        }catch(Exception ex){throw new IllegalArgumentException("Не удалось загрузить публичный RSA-ключ",ex);}
    }
}
