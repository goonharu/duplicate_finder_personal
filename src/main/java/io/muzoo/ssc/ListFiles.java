package io.muzoo.ssc;

import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.util.*;

public class ListFiles extends SimpleFileVisitor<Path> {

    private Path startPath;
    private final String algorithm;
    private Map<String, List<Path>> hashToFileList = new HashMap<>();
    private int fileCount = 0;
    private int folderCount = 0;
    private int totalSize = 0;

    public ListFiles(String algorithm, Path startPath) {
        this.algorithm = algorithm == null ? "md5" : algorithm.toLowerCase();
        this.startPath = startPath;
    }

    @Override
    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
        if (!dir.equals(startPath)) {
            folderCount++;
        }
        return FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
        try {
            // to ignore files like .DS_Store
            if (!Files.isHidden(file)) {
                fileCount++;
                totalSize += attrs.size(); // file size in byte

                byte[] bytes = Files.readAllBytes(file);

                String hash;
                if ("bbb".equalsIgnoreCase(algorithm)) {
                    // sum byte modulo
                    long sum = 0;
                    for (byte b : bytes) {
                        sum += (b & 0xFF);
                    }
                    hash = Long.toString(sum % 1_000_000L);
                } else {
                    String mdName = "md5".equalsIgnoreCase(algorithm) ? "MD5" : "SHA-256";
                    MessageDigest md = MessageDigest.getInstance(mdName);
                    byte[] digest = md.digest(bytes);

                    // Convert digest to hex string
                    StringBuilder sb = new StringBuilder();
                    for (byte b : digest) sb.append(String.format("%02x", b));
                    hash = sb.toString();
                }
                // Store in map
                hashToFileList.computeIfAbsent(hash, k -> new ArrayList<>()).add(file);
            }
        } catch (Exception e){
            e.printStackTrace();
        }
        return FileVisitResult.CONTINUE;
    }

    public int getFileCount() {
        return fileCount;
    }

    public int getFolderCount() {
        return folderCount;
    }

    public long getTotalSize() {
        return totalSize;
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
