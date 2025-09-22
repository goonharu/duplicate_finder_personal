package io.muzoo.ssc;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.util.*;

public class ListFiles extends SimpleFileVisitor<Path> {

    private Map<String, List<Path>> hashToFileList = new HashMap<>();
    private int fileCount = 0;

    @Override
    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
        fileCount++;
        try {
            byte[] bytes = Files.readAllBytes(file);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b: digest) sb.append(String.format("%02x", b));
            String hash = sb.toString();

            // Store in map
            hashToFileList.computeIfAbsent(hash, k -> new ArrayList<>()).add(file);
        } catch (Exception e){
            e.printStackTrace();
        }
        System.out.println("File: " + file);
        return FileVisitResult.CONTINUE;
    }

    public int getFileCount() {
        return fileCount;
    }

    // Get duplicates
    public Map<String, List<Path>> getDuplicates() {
        Map<String, List<Path>> duplicates = new HashMap<>();
        for (Map.Entry<String, List<Path>> entry: hashToFileList.entrySet()) {
            if (entry.getValue().size() > 1) {
                duplicates.put(entry.getKey(), entry.getValue());
            }
        }
        return duplicates;
    }
}
