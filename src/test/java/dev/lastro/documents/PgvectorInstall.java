package dev.lastro.documents;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class PgvectorInstall {

    private static final String WINDOWS_ZIP_URL =
            "https://github.com/andreiramani/pgvector_pgsql_windows/releases/download/0.8.7/vector.v0.8.7-pg14.zip";
    private static final String PGVECTOR_SRC_URL =
            "https://github.com/pgvector/pgvector/archive/refs/tags/v0.8.0.tar.gz";
    private static final String PG14_LINUX_URL =
            "https://github.com/theseus-rs/postgresql-binaries/releases/download/14.15.0/postgresql-14.15.0-x86_64-unknown-linux-gnu.tar.gz";

    private PgvectorInstall() {
    }

    static void intoEmbeddedPostgres() throws IOException {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            windowsZip();
            return;
        }
        if (os.contains("linux")) {
            linuxBuild();
            return;
        }
        throw new IOException("pgvector de teste ainda não cobre " + os);
    }

    private static void windowsZip() throws IOException {
        Path zip = Path.of(System.getProperty("java.io.tmpdir"), "vector.v0.8.7-pg14.zip");
        download(WINDOWS_ZIP_URL, zip);
        for (Path home : postgresHomes()) {
            extractWindowsZip(zip, home);
        }
    }

    private static void linuxBuild() throws IOException {
        Path cache = Path.of(System.getProperty("java.io.tmpdir"), "lastro-pgvector-linux");
        Path vectorSo = cache.resolve("vector.so");
        Path control = cache.resolve("vector.control");
        Path sqlDir = cache.resolve("sql");
        if (!Files.isRegularFile(vectorSo) || !Files.isRegularFile(control) || !Files.isDirectory(sqlDir)) {
            buildLinuxArtifacts(cache);
        }
        for (Path home : postgresHomes()) {
            Path lib = home.resolve("lib").resolve("postgresql").resolve("vector.so");
            Path extension = home.resolve("share").resolve("postgresql").resolve("extension");
            Files.createDirectories(lib.getParent());
            Files.createDirectories(extension);
            Files.copy(vectorSo, lib, StandardCopyOption.REPLACE_EXISTING);
            Files.copy(control, extension.resolve("vector.control"), StandardCopyOption.REPLACE_EXISTING);
            try (Stream<Path> files = Files.list(sqlDir)) {
                for (Path sql : files.filter(path -> path.getFileName().toString().startsWith("vector")).toList()) {
                    Files.copy(sql, extension.resolve(sql.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static void buildLinuxArtifacts(Path cache) throws IOException {
        Files.createDirectories(cache);
        Path pgTar = cache.resolve("postgresql-14.15.0-linux.tar.gz");
        Path pgvectorTar = cache.resolve("pgvector-0.8.0.tar.gz");
        download(PG14_LINUX_URL, pgTar);
        download(PGVECTOR_SRC_URL, pgvectorTar);

        Path work = cache.resolve("work");
        deleteRecursively(work);
        Files.createDirectories(work);
        untar(pgTar, work);
        untar(pgvectorTar, work);

        Path pgConfig = firstMatch(work, "pg_config");
        Path pgvectorSrc = firstDirectory(work, "pgvector-");
        if (pgConfig == null || pgvectorSrc == null) {
            throw new IOException("Não achei pg_config ou o fonte do pgvector.");
        }

        run(pgvectorSrc, "make", "OPTFLAGS=", "PG_CONFIG=" + pgConfig);
        Path builtSo = pgvectorSrc.resolve("vector.so");
        Path builtControl = pgvectorSrc.resolve("vector.control");
        Path builtSql = pgvectorSrc.resolve("sql");
        Files.copy(builtSo, cache.resolve("vector.so"), StandardCopyOption.REPLACE_EXISTING);
        Files.copy(builtControl, cache.resolve("vector.control"), StandardCopyOption.REPLACE_EXISTING);
        Path sqlCache = cache.resolve("sql");
        deleteRecursively(sqlCache);
        Files.createDirectories(sqlCache);
        try (Stream<Path> files = Files.list(builtSql)) {
            for (Path sql : files.filter(path -> path.getFileName().toString().startsWith("vector")).toList()) {
                Files.copy(sql, sqlCache.resolve(sql.getFileName()), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static void extractWindowsZip(Path zip, Path postgresHome) throws IOException {
        try (ZipInputStream archive = new ZipInputStream(Files.newInputStream(zip))) {
            ZipEntry entry;
            while ((entry = archive.getNextEntry()) != null) {
                String name = entry.getName().replace('\\', '/');
                Path target = windowsTarget(postgresHome, name);
                if (target == null || entry.isDirectory()) {
                    continue;
                }
                Files.createDirectories(target.getParent());
                Files.copy(archive, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static Path windowsTarget(Path postgresHome, String name) {
        if (name.equals("lib/vector.dll")) {
            return postgresHome.resolve("lib").resolve("vector.dll");
        }
        if (name.startsWith("share/extension/")) {
            return postgresHome.resolve(name);
        }
        return null;
    }

    private static void download(String url, Path target) throws IOException {
        if (Files.exists(target) && Files.size(target) > 1000) {
            return;
        }
        try (InputStream input = URI.create(url).toURL().openStream()) {
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void untar(Path archive, Path destination) throws IOException {
        run(destination, "tar", "-xzf", archive.toString(), "-C", destination.toString());
    }

    private static void run(Path directory, String... command) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(directory.toFile());
        builder.redirectErrorStream(true);
        Process process;
        try {
            process = builder.start();
        } catch (IOException exception) {
            throw new IOException("Falha ao iniciar " + String.join(" ", command), exception);
        }
        String output;
        try (InputStream input = process.getInputStream()) {
            output = new String(input.readAllBytes());
        }
        try {
            if (!process.waitFor(5, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new IOException("Comando passou de 5 minutos: " + String.join(" ", command));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Comando interrompido: " + String.join(" ", command), exception);
        }
        if (process.exitValue() != 0) {
            throw new IOException("Comando falhou (" + process.exitValue() + "): " + String.join(" ", command) + "\n" + output);
        }
    }

    private static java.util.List<Path> postgresHomes() throws IOException {
        Path homes = Path.of(System.getProperty("java.io.tmpdir"), "embedded-pg");
        if (!Files.isDirectory(homes)) {
            return java.util.List.of();
        }
        try (Stream<Path> directories = Files.list(homes)) {
            return directories.filter(path -> path.getFileName().toString().startsWith("PG-")).toList();
        }
    }

    private static Path firstMatch(Path root, String fileName) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().equals(fileName))
                    .findFirst()
                    .orElse(null);
        }
    }

    private static Path firstDirectory(Path root, String prefix) throws IOException {
        try (Stream<Path> files = Files.list(root)) {
            return files.filter(Files::isDirectory)
                    .filter(path -> path.getFileName().toString().startsWith(prefix))
                    .findFirst()
                    .orElse(null);
        }
    }

    private static void deleteRecursively(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> files = Files.walk(root)) {
            for (Path path : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}
