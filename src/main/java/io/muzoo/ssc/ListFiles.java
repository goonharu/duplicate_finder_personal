package io.muzoo.ssc;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.util.*;
import java.util.logging.Logger;
import java.util.logging.Level;

public class ListFiles extends SimpleFileVisitor<Path> {

    private static final Logger logger = Logger.getLogger(ListFiles.class.getName());

    private Path startPath;

    private Map<String, List<Path>> hashToFileList = new HashMap<>();
    private final List<Path> allfiles = new ArrayList<>();
    private final Map<Long, List<Path>> sizeMap = new HashMap<>();

    private static int fileCount = 0;
    private static int folderCount = 0;
    private static int totalSize = 0;

    public ListFiles(Path startPath) {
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
            if (!Files.isHidden(file)) {
                fileCount++;
                totalSize += attrs.size();
                allfiles.add(file);
                sizeMap.computeIfAbsent(attrs.size(), k -> new ArrayList<>()).add(file);
            }
        } catch (Exception e) {
            logger.log(Level.WARNING, "Could not access file: " + file, e);
        }
        return FileVisitResult.CONTINUE;
    }

    // Stats getter
    public static int getFileCount() {
        return fileCount;
    }

    public static int getFolderCount() {
        return folderCount;
    }

    public static long getTotalSize() {
        return totalSize;
    }

    // Compute duplicates given algorithm
    public Map<String, List<Path>> getDuplicates(String algorithm) {
        if ("bbb".equalsIgnoreCase(algorithm)) {
            return getDuplicatesBBB();
        } else {
            return getDuplicatesHash(algorithm);
        }
    }

    private Map<String, List<Path>> getDuplicatesHash(String algorithm) {
        Map<String, List<Path>> duplicates = new HashMap<>();
        try {
            String mdName = "md5".equalsIgnoreCase(algorithm) ? "MD5" : "SHA-256";
            MessageDigest md = MessageDigest.getInstance(mdName);
            for (Path file : allfiles) {
                try {
                    byte[] bytes = Files.readAllBytes(file);
                    byte[] digest = md.digest(bytes);

                    // Convert digest to hex string
                    StringBuilder sb = new StringBuilder();
                    for (byte b : digest) sb.append(String.format("%02x", b));
                    duplicates.computeIfAbsent(sb.toString(), k -> new ArrayList<>()).add(file);
                } catch (IOException e) {
                    logger.log(Level.WARNING, "Could not read file for hashing: " + file, e);
                }
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error initializing MessageDigest", e);
        }

        // Remove non-duplicates
        duplicates.entrySet().removeIf(entry -> entry.getValue().size() < 2);
        return duplicates;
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

    // BBB Algorithm
    public Map<String, List<Path>> getDuplicatesBBB() {
        Map<String, List<Path>> duplicates = new HashMap<>();

        for (List<Path> sameSizeFiles: sizeMap.values()) {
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
                        logger.log(Level.WARNING, "Could not compare files: " + sameSizeFiles.get(i) + "and" + sameSizeFiles.get(j), e);
                    }
                }

                if (group.size() > 1) {
                    duplicates.put(group.get(0).toString(), group);
                }
            }
        }
        return duplicates;
    }

}
