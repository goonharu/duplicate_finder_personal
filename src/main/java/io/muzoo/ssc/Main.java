package io.muzoo.ssc;
import io.muzoo.ssc.assignment.tracker.SscAssignment;
import java.io.IOException;
import java.nio.file.*;
import org.apache.commons.cli.*;
import java.util.*;


public class Main extends SscAssignment {

  public static void main(String[] args) {
//      System.out.println("Hello World");
//      Path startPath = Paths.get("/Users/h.goon/Desktop/Muic/Second_Year/T2/SSC/test_env/DuplicateFinderTest");
//      ListFiles visitor = new ListFiles();
//
//      // Walking the file tree, and counting + checking file path
//      try {
//          Files.walkFileTree(startPath, visitor);
//          System.out.println("Total Files " + visitor.getFileCount());
//      } catch (IOException e) {
//          e.printStackTrace();
//      }
//

      Options options = new Options();
      options.addOption("c", "count", false, "Count the number of files");
      options.addOption("d", "count-duplicates", false, "Count the number of duplicated files");

      CommandLineParser parser = new DefaultParser();
      HelpFormatter formatter = new HelpFormatter();
      CommandLine cmd = null;

      try {
          cmd = parser.parse(options, args);
      } catch (ParseException e) {
          System.out.println(e.getMessage());
          formatter.printHelp("Duplicate Finder", options);
      }

      String[] remainingArgs = cmd.getArgs();
      if (remainingArgs.length == 0) {
          System.out.println("Please provide a folder path.");
          formatter.printHelp("Duplicate Finder", options);
          return;
      }

      Path folderPath = Paths.get(remainingArgs[0]);

      if (cmd.hasOption("c")) {
          ListFiles visitor = new ListFiles();
          try {
              Files.walkFileTree(folderPath, visitor);
              System.out.println("Total Files: " + visitor.getFileCount());
          } catch (Exception e) {
              e.printStackTrace();
          }
      }

      if (cmd.hasOption("d")) {
          ListFiles visitor = new ListFiles();
          try {
              Files.walkFileTree(folderPath, visitor);
              Map<String, List<Path>> duplicates = visitor.getDuplicates();
              System.out.println("Duplicate sets: " + duplicates.size());
              for (List<Path> files: duplicates.values()) {
                  System.out.println("Duplicate group");
                  files.forEach(System.out::println);
              }
          } catch (Exception e) {
              e.printStackTrace();
          }
      }
    }
}