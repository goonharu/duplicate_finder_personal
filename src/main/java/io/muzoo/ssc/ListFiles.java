package io.muzoo.ssc;

import java.io.IOException;
import java.io.InputStream;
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
                    // Group by file size
                    String sizeKey = Long.toString(attrs.size());
                    hashToFileList.computeIfAbsent(sizeKey, k -> new ArrayList<>()).add(file);
                } else {
                    String mdName = "md5".equalsIgnoreCase(algorithm) ? "MD5" : "SHA-256";
                    MessageDigest md = MessageDigest.getInstance(mdName);
                    byte[] digest = md.digest(bytes);

                    // Convert digest to hex string
                    StringBuilder sb = new StringBuilder();
                    for (byte b : digest) sb.append(String.format("%02x", b));
                    hash = sb.toString();
                    hashToFileList.computeIfAbsent(hash, k -> new ArrayList<>()).add(file);
                }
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

    // Compare two files byte-by-byte
    private boolean filesAreEqual(Path f1, Path f2) throws IOException {
        try (InputStream is1 = Files.newInputStream(f1);
             InputStream is2 = Files.newInputStream(f2)) {

            int b1, b2;
            while ((b1 = is1.read()) != -1) {
                b2 = is2.read();
                if (b1 != b2) return false;
            }
            return is2.read() == -1;
        }
    }

    public Map<String, List<Path>> getDuplicatesBBB() {
        Map<String, List<Path>> duplicates = new HashMap<>();

        for (List<Path> sameSizeFiles: hashToFileList.values()) {
            if (sameSizeFiles.size() < 2) continue;

            boolean[] visited = new boolean[sameSizeFiles.size()];

            for (int i = 0; i < sameSizeFiles.size(); i++) {
                if (visited[i]) continue;

                List<Path> group = new ArrayList<>();
                group.add(sameSizeFiles.get(i));

                for (int j = i + 1; j < sameSizeFiles.size(); j++) {
                    if (visited[j]) continue;
                    try {
                        if (filesAreEqual(sameSizeFiles.get(i), sameSizeFiles.get(j))) {
                            group.add(sameSizeFiles.get(j));
                            visited[j] = true;
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }

                if (group.size() > 1) {
                    duplicates.put(group.get(0).toString(), group);
                }
            }
        }
        return duplicates;
    }

    // Get duplicates
    public Map<String, List<Path>> getDuplicates() {
        if ("bbb".equalsIgnoreCase(algorithm)) {
            return getDuplicatesBBB();
        }
        Map<String, List<Path>> duplicates = new HashMap<>();
        for (Map.Entry<String, List<Path>> entry: hashToFileList.entrySet()) {
            if (entry.getValue().size() > 1) {
                duplicates.put(entry.getKey(), entry.getValue());
            }
        }
        return duplicates;
    }


}
