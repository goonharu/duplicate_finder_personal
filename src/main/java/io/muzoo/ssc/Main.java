package io.muzoo.ssc;
import io.muzoo.ssc.assignment.tracker.SscAssignment;
import java.io.IOException;
import java.nio.file.*;
import org.apache.commons.cli.*;
import java.util.*;
import java.util.logging.Logger;
import java.util.logging.Level;


public class Main extends SscAssignment {

    private static final Logger logger = Logger.getLogger(Main.class.getName());

  public static void main(String[] args) {
      Options options = new Options();
      options.addOption("c", "count-duplicates", false, "Print the total count of duplicate files");
      options.addOption("p", "print", false, "Print relative paths of all duplicates grouped together");
      options.addOption(Option.builder("a")
              .longOpt("algorithm")
              .hasArg(true)
              .argName("algorithm")
              .desc("Specify the algorithm to use: bbb, md5, sha256")
              .build());
      options.addOption(Option.builder("f")
              .hasArg(true)
              .required(true)
              .desc("Specifies the path to the target folder (required).")
              .build());

      CommandLineParser parser = new DefaultParser();
      HelpFormatter formatter = new HelpFormatter();
      CommandLine cmd;

      // Command Parser
      try {
          cmd = parser.parse(options, args);
      } catch (MissingOptionException | MissingArgumentException e) {
          logger.log(Level.SEVERE, "Error reading arguments: " + e.getMessage(), e);
          formatter.printHelp("java -jar *.jar [options]", options);
          return;
      } catch (ParseException e) {
          logger.log(Level.SEVERE, "Error parsing command line: " + e.getMessage(), e);
          formatter.printHelp("java -jar *.jar [options]", options);
          return;
      }

      String folderArg = cmd.getOptionValue("f");
      Path folderPath = Paths.get(folderArg);

      // Invalid File || Folder
      if (!Files.exists(folderPath) || !Files.isDirectory(folderPath)) {
          logger.severe("Provided path does not exist or is not a directory: " + folderPath);
          return;
      }

        // Compute & print stats
        StatsVisitor statsVisitor = new StatsVisitor(folderPath);
        try {
            Files.walkFileTree(folderPath, statsVisitor);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Error walking folder for stats", e);
            return;
        }

        // Print stats
        System.out.println("Total Files: " + String.format("%,d", statsVisitor.getFileCount()));
        System.out.println("Total Folders: " + String.format("%,d", statsVisitor.getFolderCount()));
        System.out.println("Total size (bytes): " + String.format("%,d", statsVisitor.getTotalSize()));

      // Check if -c and -p and -a is called
      if (!(cmd.hasOption("c") && !cmd.hasOption("p")) && !cmd.hasOption("a")) {
          return;
      }

      // Check if -c or -p is used, but no -a provided
      if ((cmd.hasOption("c") || cmd.hasOption("p")) && !cmd.hasOption("a")) {
          logger.severe("You must specify an algorithm with -a when using -c or -p.");
          formatter.printHelp("java -jar *.jar [options]", options);
          return;
      }

      // Determine algorithm
      String alg = cmd.getOptionValue("a").toLowerCase();
      if (!alg.equals("bbb") && !alg.equals("md5") && !alg.equals("sha256")) {
          logger.severe("Unsupported algorithm: " + alg + ". Supported: bbb, md5, sha256");
          return;
      }

      // Case for extra arguments
      String[] leftover = cmd.getArgs();
      if (leftover.length > 0) {
          logger.severe("Unexpected argument(s): " + String.join(" ", leftover));
          formatter.printHelp("java -jar *.jar [options]", options);
          return;
      }

      // Walk the FileTree using the specified algorithm
      ListFiles visitor = new ListFiles(alg, folderPath);
      try {
         Files.walkFileTree(folderPath, visitor);
      } catch (IOException e) {
          logger.log(Level.SEVERE, "Error walking folder", e);
          return;
      }

      Map<String, List<Path>> duplicates = visitor.getDuplicates();

      if (cmd.hasOption("c")) {
          // Count the Duplicate Groups
//          int DuplicateFileCount = duplicates.values().stream().mapToInt(List::size).sum();
          System.out.println("Duplicate Groups: " + duplicates.size());
//          System.out.println("Total Files involved in duplicates: " + DuplicateFileCount);
      }

      // Print out the Duplicate Groups
      if (cmd.hasOption("p")) {
          int label = 1;
          for (List<Path> files: duplicates.values()) {
            System.out.println("Duplicate group " + label);
            files.forEach(System.out::println);
            label++;
          }
      }
    }
}