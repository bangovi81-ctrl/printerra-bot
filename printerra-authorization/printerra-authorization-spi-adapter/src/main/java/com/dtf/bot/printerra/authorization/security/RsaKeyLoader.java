package com.dtf.bot.printerra.authorization.security;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class RsaKeyLoader {
    public record Keys(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
        @Override
        public String toString() { return "Keys[REDACTED]"; }
    }

    private RsaKeyLoader() {}

    public static Keys load(Path privateKeyPath, Path publicKeyPath) {
        try {
            KeyFactory factory = KeyFactory.getInstance("RSA");
            RSAPrivateKey privateKey = (RSAPrivateKey) factory.generatePrivate(
                    new PKCS8EncodedKeySpec(readPem(privateKeyPath, "PRIVATE KEY")));
            RSAPublicKey publicKey = (RSAPublicKey) factory.generatePublic(
                    new X509EncodedKeySpec(readPem(publicKeyPath, "PUBLIC KEY")));
            if (publicKey.getModulus().bitLength() < 2048
                    || !publicKey.getModulus().equals(privateKey.getModulus())) {
                throw new IllegalArgumentException("Expected matching RSA keys of at least 2048 bits");
            }
            Signature signature = Signature.getInstance("SHA256withRSA");
            byte[] probe = "Printerra key validation".getBytes(StandardCharsets.UTF_8);
            signature.initSign(privateKey);
            signature.update(probe);
            byte[] proof = signature.sign();
            signature.initVerify(publicKey);
            signature.update(probe);
            if (!signature.verify(proof)) throw new IllegalArgumentException("RSA key mismatch");
            return new Keys(publicKey, privateKey);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to load matching RSA PKCS#8 private and X.509 public PEM keys", ex);
        }
    }

    private static byte[] readPem(Path path, String label) throws Exception {
        if (Files.size(path) > 16384) throw new IllegalArgumentException("PEM too large");
        String pem = Files.readString(path, StandardCharsets.US_ASCII).strip();
        String begin = "-----BEGIN " + label + "-----";
        String end = "-----END " + label + "-----";
        if (!pem.startsWith(begin) || !pem.endsWith(end)) {
            throw new IllegalArgumentException("Unexpected PEM format");
        }
        String base64 = pem.substring(begin.length(), pem.length() - end.length()).replaceAll("\\s+", "");
        return Base64.getDecoder().decode(base64);
    }
}
