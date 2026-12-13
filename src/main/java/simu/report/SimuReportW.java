package simu.report;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

public class SimuReportW {
    private final Path outputDirectory;

    public SimuReportW(Path outputDirectory) {
        this.outputDirectory = outputDirectory;
    }

    public Path write(String reportText) throws IOException {
        Files.createDirectories(outputDirectory);
        Path reportFile = outputDirectory.resolve("simulation_report.txt");

        try (BufferedWriter writer = Files.newBufferedWriter(reportFile, StandardCharsets.UTF_8)) {
            writer.write(reportText);
        }
        return reportFile;
    }

}
