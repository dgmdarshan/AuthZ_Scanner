package org.example.report;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.example.model.ScanReport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class JsonReportGenerator implements ReportGenerator{
    private final ObjectMapper objectMapper;

    public JsonReportGenerator() {

        objectMapper = new ObjectMapper();

        objectMapper.enable(
                SerializationFeature.INDENT_OUTPUT
        );
    }

    @Override
    public void generate(
            ScanReport report,
            Path outputPath
    ) throws IOException {

        if (report == null || outputPath == null) {

            throw new IllegalArgumentException(
                    "Report and output path must not be null."
            );
        }

        Path normalized =
                outputPath.toAbsolutePath().normalize();

        Path parent = normalized.getParent();

        if (parent == null
                || !Files.isDirectory(parent)) {

            throw new IOException(
                    "Invalid report output directory."
            );
        }

        if (!normalized.getFileName()
                .toString()
                .toLowerCase(java.util.Locale.ROOT)
                .endsWith(".json")) {

            throw new IOException(
                    "Report filename must end with .json"
            );
        }

        if (Files.exists(
                normalized,
                LinkOption.NOFOLLOW_LINKS
        )) {

            throw new IOException(
                    "Report already exists. Choose another filename."
            );
        }

        Path temporaryFile =
                Files.createTempFile(
                        parent,
                        "authzscanner-report-",
                        ".tmp"
                );

        try {

            objectMapper.writeValue(
                    temporaryFile.toFile(),
                    report
            );

            Files.move(
                    temporaryFile,
                    normalized,
                    StandardCopyOption.ATOMIC_MOVE
            );

        } catch (IOException exception) {

            Files.deleteIfExists(temporaryFile);

            throw exception;
        }
    }
}