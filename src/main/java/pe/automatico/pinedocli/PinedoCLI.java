/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Project/Maven2/JavaApp/src/main/java/${packagePath}/${mainClassName}.java to edit this template
 */

package pe.automatico.pinedocli; 

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.text.SimpleDateFormat;

public class PinedoCLI {
    public static void main(String[] args) throws IOException {
        if (args.length < 4) {
            System.out.println("Uso: java -jar fileorganizer.jar --path <ruta> --mode <extension|date>");
            return;
        }

        String path = null;
        String mode = null;

        for (int i = 0; i < args.length; i++) {
            if ("--path".equals(args[i])) {
                path = args[++i];
            } else if ("--mode".equals(args[i])) {
                mode = args[++i];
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
            default:
                System.out.println("Modo no soportado: " + mode);
        }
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
}
