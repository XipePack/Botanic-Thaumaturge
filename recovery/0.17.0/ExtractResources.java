import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.security.*;
class ExtractResources {
    public static void main(String[] args) throws Exception {
        Path jar = Path.of(args[0]);
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(jar)));
        if (!hash.equals("a4b4474d7f5b5ef44eac363a13de5bf410c0baf1901b788268af15d029940e67"))
            throw new IllegalArgumentException("Expected the original 0.17.0 JAR");
        Path root = Files.createDirectory(Path.of(args[1]).toAbsolutePath().normalize());
        int count = 0;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (var entry : Collections.list(zip.entries())) {
                String name = entry.getName();
                if (entry.isDirectory() || name.endsWith(".class") || name.equals("META-INF/MANIFEST.MF")) continue;
                Path out = root.resolve(name).normalize();
                if (!out.startsWith(root)) throw new IllegalArgumentException(name);
                Files.createDirectories(out.getParent());
                try (var in = zip.getInputStream(entry)) { Files.copy(in, out); }
                count++;
            }
        }
        System.out.println("Extracted " + count + " files to " + root);
    }
}
