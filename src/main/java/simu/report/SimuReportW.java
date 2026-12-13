package simu.report;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

/**
 * Writes the simulation's text report to a file in the given output directory.
 */
public class SimuReportW {
    private final Path outputDirectory;

    /**
     * Creates a report writer targeting the given output folder.
     *
     * @param outputDirectory directory where {@code simulation_report.txt} will be written
     */
    public SimuReportW(Path outputDirectory) {
        this.outputDirectory = outputDirectory;
    }

    /**
     * Writes the report text to {@code simulation_report.txt}, creating the directory if needed.
     *
     * @param reportText formatted simulation report text
     * @return path to the written report file
     * @throws IOException if the directory or file cannot be written
     */
    public Path write(String reportText) throws IOException {
        Files.createDirectories(outputDirectory);
        Path reportFile = outputDirectory.resolve("simulation_report.txt");

        try (BufferedWriter writer = Files.newBufferedWriter(reportFile, StandardCharsets.UTF_8)) {
            writer.write(reportText);
        }
        return reportFile;
    }

}
