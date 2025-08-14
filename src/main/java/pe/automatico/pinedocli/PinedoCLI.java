/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Project/Maven2/JavaApp/src/main/java/${packagePath}/${mainClassName}.java to edit this template
 */
package pe.automatico.pinedocli;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PinedoCLI {

    public static void main(String[] args) throws IOException {
        long startTime = System.nanoTime(); // inicio

        if (args.length > 0 && "--help".equals(args[0])) {
            showHelp();
            return;
        }

        if (args.length < 4) {
            System.out.println("Uso: java -jar fileorganizer.jar --path <ruta> --mode <extension|date|first-letter|hash (--remove-duplicates)|analyze>");
            return;
        }

        String path = null;
        String mode = null;
        boolean removeDuplicates = false;

        for (int i = 0; i < args.length; i++) {
            if ("--path".equals(args[i])) {
                path = args[++i];
            } else if ("--mode".equals(args[i])) {
                mode = args[++i];
            } else if ("--remove-duplicates".equals(args[i])) {
                removeDuplicates = true;
            }
        }

        if (path == null || mode == null) {
            System.out.println("Parámetros inválidos.");
            return;
        }

        File dir = new File(path);
        if (!dir.exists() || !dir.isDirectory()) {
            System.out.println("Ruta no válida: " + path);
            return;
        }

        switch (mode) {
            case "extension":
                organizeByExtension(dir);
                break;
            case "date":
                organizeByDate(dir);
                break;
            case "first-letter":
                organizeByFirstLetter(dir);
                break;
            case "hash":
                findDuplicates(dir, removeDuplicates);
                break;
            case "analyze":
                analyzeFilesVisual(dir);
                break;
            default:
                System.out.println("Modo no soportado: " + mode);
        }

        long endTime = System.nanoTime(); // fin
        long durationMs = (endTime - startTime) / 1_000_000; // milisegundos
        System.out.println("⏱ Tiempo de ejecución: " + durationMs + " ms");
    }

    private static void showHelp() {
        System.out.println("=== FileOrganizer CLI ===");
        System.out.println("Organiza y analiza archivos desde la línea de comandos.\n");
        System.out.println("Uso:");
        System.out.println("FileOrganizer <ruta> <modo> [opciones]");
        System.out.println("\nModos disponibles:");
        System.out.printf("  %-15s %s%n", "analyze", "Analiza mostrando barras gráficas ASCII.");
        System.out.printf("  %-15s %s%n", "size", "Organiza archivos por rangos de tamaño.");
        System.out.printf("  %-15s %s%n", "extension", "Organiza archivos por extensión.");
        System.out.printf("  %-15s %s%n", "date", "Organiza archivos por fecha de modificación.");
        System.out.printf("  %-15s %s%n", "first-letter", "Organiza por la primera letra del nombre.");
        System.out.printf("  %-15s %s%n", "hash", "Agrupa archivos por hash para detectar duplicados.");
        System.out.printf("  %-15s %s%n", "hash --remove-duplicates", "Elimina duplicados detectados por hash.");
        System.out.printf("  %-15s %s%n", "--help", "Muestra esta ayuda.");
        System.out.println("\nEjemplo:");
        System.out.println("fileorganizer --path 'C:\\Users\\Cesar\\Downloads' --mode analyze");
    }

    private static void organizeByExtension(File dir) throws IOException {
        Files.list(dir.toPath()).forEach(file -> {
            if (Files.isRegularFile(file)) {
                String ext = getExtension(file.getFileName().toString());
                Path targetDir = dir.toPath().resolve(ext.toUpperCase());
                moveFile(file, targetDir);
            }
        });
    }

    private static void organizeByDate(File dir) throws IOException {
        Files.list(dir.toPath()).forEach(file -> {
            if (Files.isRegularFile(file)) {
                try {
                    BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
                    String dateFolder = new SimpleDateFormat("yyyy-MM").format(attrs.creationTime().toMillis());
                    Path targetDir = dir.toPath().resolve(dateFolder);
                    moveFile(file, targetDir);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private static void moveFile(Path file, Path targetDir) {
        try {
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }
            Files.move(file, targetDir.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Movido: " + file + " → " + targetDir);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String getExtension(String name) {
        int lastDot = name.lastIndexOf('.');
        return lastDot == -1 ? "SIN_EXTENSION" : name.substring(lastDot + 1);
    }

    private static void findDuplicates(File dir, boolean removeDuplicates) throws IOException {
        Map<String, List<Path>> hashMap = new HashMap<>();
        Path reportFile = dir.toPath().resolve("duplicates_report.txt");

        try ( BufferedWriter writer = Files.newBufferedWriter(reportFile)) {
            Files.list(dir.toPath()).forEach(file -> {
                if (Files.isRegularFile(file)) {
                    try {
                        String hash = getFileHash(file);
                        hashMap.computeIfAbsent(hash, k -> new ArrayList<>()).add(file);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });

            int duplicatesFound = 0;

            for (Map.Entry<String, List<Path>> entry : hashMap.entrySet()) {
                List<Path> files = entry.getValue();
                if (files.size() > 1) {
                    writer.write("Duplicados detectados (hash: " + entry.getKey() + "):\n");
                    for (Path f : files) {
                        writer.write("  " + f.toString() + "\n");
                    }
                    writer.write("\n");

                    if (removeDuplicates) {
                        for (int i = 1; i < files.size(); i++) {
                            try {
                                Files.deleteIfExists(files.get(i));
                                duplicatesFound++;
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }
            }

            if (removeDuplicates) {
                writer.write("Duplicados eliminados: " + duplicatesFound + "\n");
                System.out.println("Duplicados eliminados: " + duplicatesFound);
            }
        }

        System.out.println("Reporte de duplicados generado en: " + reportFile.toAbsolutePath());
    }

    private static void organizeByFirstLetter(File dir) throws IOException {
        Files.list(dir.toPath()).forEach(file -> {
            if (Files.isRegularFile(file)) {
                String name = file.getFileName().toString();
                String firstLetter = name.substring(0, 1).toUpperCase();
                Path targetDir = dir.toPath().resolve(firstLetter);
                moveFile(file, targetDir);
            }
        });
    }

    private static String getFileHash(Path file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("MD5");
        try ( InputStream fis = Files.newInputStream(file);  DigestInputStream dis = new DigestInputStream(fis, digest)) {
            byte[] buffer = new byte[8192]; // 8 KB por bloque
            while (dis.read(buffer) != -1) {
                // Lee en bloques para no saturar memoria
            }
        }
        byte[] hashBytes = digest.digest();

        StringBuilder sb = new StringBuilder();
        for (byte b : hashBytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static void analyzeFilesVisual(File dir) throws IOException {
        List<Path> files = new ArrayList<Path>();
        List<Long> sizes = new ArrayList<Long>();
        long totalSize = 0;

        DirectoryStream<Path> stream = Files.newDirectoryStream(dir.toPath());
        for (Path file : stream) {
            if (Files.isRegularFile(file)) {
                long size = Files.size(file);
                files.add(file);
                sizes.add(size);
                totalSize += size;
            }
        }
        stream.close();

        if (files.isEmpty()) {
            System.out.println("No hay archivos en esta carpeta.");
            return;
        }

        long maxSize = Collections.max(sizes);
        int maxBarLength = 50; // ancho máximo de barra

        System.out.println("\n📂 Análisis visual de " + dir.getAbsolutePath() + "\n");
        System.out.printf("%-40s %-50s %10s%n", "Nombre", "Barra", "Tamaño");
        System.out.println(new String(new char[85]).replace("\0", "─"));

        for (int i = 0; i < files.size(); i++) {
            Path f = files.get(i);
            long size = sizes.get(i);

            int barLength = (int) ((size * maxBarLength) / maxSize);
            StringBuilder bar = new StringBuilder();
            for (int j = 0; j < barLength; j++) {
                bar.append("█");
            }
            for (int j = barLength; j < maxBarLength; j++) {
                bar.append(" ");
            }

            System.out.printf("%-40s %-50s %10s%n",
                    f.getFileName().toString(),
                    bar.toString(),
                    humanReadableSize(size));
        }

        System.out.println("\nTotal archivos: " + files.size());
        System.out.println("Peso total: " + humanReadableSize(totalSize));
    }

    private static String humanReadableSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.2f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
