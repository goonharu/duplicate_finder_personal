package io.muzoo.ssc;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class StatsVisitor extends SimpleFileVisitor<Path> {

    private final Path startPath;
    private final AtomicInteger fileCount = new AtomicInteger(0);
    private final AtomicInteger folderCount = new AtomicInteger(0);
    private final AtomicLong totalSize = new AtomicLong(0L);

    public StatsVisitor(Path startPath) {
        this.startPath = startPath;
    }

    @Override
    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
        // Exclude the root directory from count
        if (!dir.equals(startPath)) {
            folderCount.incrementAndGet();
        }
        return FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
        try {
            if (!Files.isHidden(file)) {  // skip hidden files
                fileCount.incrementAndGet();
                totalSize.addAndGet(attrs.size());
            }
        } catch (IOException e) {
            System.err.println("Warning: could not access " + file + " - " + e.getMessage());
        }
        return FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult visitFileFailed(Path file, IOException exc) {
        System.err.println("Warning: failed to visit " + file + " - " + exc.getMessage());
        return FileVisitResult.CONTINUE;
    }

    public int getFileCount() {
        return fileCount.get();
    }

    public int getFolderCount() {
        return folderCount.get();
    }

    public long getTotalSize() {
        return totalSize.get();
    }
}
