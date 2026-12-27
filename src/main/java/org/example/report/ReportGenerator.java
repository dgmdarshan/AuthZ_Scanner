package org.example.report;

import org.example.model.ScanReport;

import java.io.IOException;
import java.nio.file.Path;

public interface ReportGenerator {
    void generate(
            ScanReport report,
            Path outputPath
    )throws IOException;
}
