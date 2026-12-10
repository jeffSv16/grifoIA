package dev.lastro.documents;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class PgvectorInstall {

    private static final String ZIP_URL =
            "https://github.com/andreiramani/pgvector_pgsql_windows/releases/download/0.8.7/vector.v0.8.7-pg14.zip";

    private PgvectorInstall() {
    }

    static void intoEmbeddedPostgres() throws IOException {
        Path zip = Path.of(System.getProperty("java.io.tmpdir"), "vector.v0.8.7-pg14.zip");
        if (!Files.exists(zip) || Files.size(zip) < 1000) {
            try (InputStream input = URI.create(ZIP_URL).toURL().openStream()) {
                Files.copy(input, zip, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Path homes = Path.of(System.getProperty("java.io.tmpdir"), "embedded-pg");
        try (var directories = Files.list(homes)) {
            for (Path home : directories.filter(path -> path.getFileName().toString().startsWith("PG-")).toList()) {
                extract(zip, home);
            }
        }
    }

    private static void extract(Path zip, Path postgresHome) throws IOException {
        try (ZipInputStream archive = new ZipInputStream(Files.newInputStream(zip))) {
            ZipEntry entry;
            while ((entry = archive.getNextEntry()) != null) {
                String name = entry.getName().replace('\\', '/');
                Path target = target(postgresHome, name);
                if (target == null || entry.isDirectory()) {
                    continue;
                }
                Files.createDirectories(target.getParent());
                Files.copy(archive, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static Path target(Path postgresHome, String name) {
        if (name.equals("lib/vector.dll")) {
            return postgresHome.resolve("lib").resolve("vector.dll");
        }
        if (name.startsWith("share/extension/")) {
            return postgresHome.resolve(name);
        }
        return null;
    }
}
