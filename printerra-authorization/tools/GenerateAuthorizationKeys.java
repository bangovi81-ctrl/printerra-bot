import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.util.Base64;

public class GenerateAuthorizationKeys {
    public static void main(String[] args) throws Exception {
        Path directory = Path.of(args.length > 0 ? args[0] : "secrets");
        Files.createDirectories(directory);
        Path privatePath = directory.resolve("authorization-private.pem");
        Path publicPath = directory.resolve("authorization-public.pem");
        if (Files.exists(privatePath) || Files.exists(publicPath)) {
            throw new IllegalStateException("Key files already exist; refusing to overwrite them");
        }
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(3072);
        var pair = generator.generateKeyPair();
        writePem(privatePath, "PRIVATE KEY", pair.getPrivate().getEncoded());
        writePem(publicPath, "PUBLIC KEY", pair.getPublic().getEncoded());
        System.out.println("RSA key files generated. Keep the private key secret: " + directory.toAbsolutePath());
    }

    private static void writePem(Path path, String label, byte[] bytes) throws Exception {
        String body = Base64.getMimeEncoder(64, new byte[]{10}).encodeToString(bytes);
        String pem = "-----BEGIN " + label + "-----\n" + body
                + "\n-----END " + label + "-----\n";
        if ("PRIVATE KEY".equals(label) && Files.getFileStore(path.getParent()).supportsFileAttributeView("posix")) {
            Files.createFile(path, PosixFilePermissions.asFileAttribute(
                    PosixFilePermissions.fromString("rw-------")));
            Files.writeString(path, pem, StandardCharsets.US_ASCII, StandardOpenOption.WRITE);
        } else {
            Files.writeString(path, pem, StandardCharsets.US_ASCII,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        }
    }
}
