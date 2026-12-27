package org.example.report;

import org.example.model.AuthorizationResult;
import org.example.model.EndpointInfo;
import org.example.model.ScanReport;
import org.example.model.Vulnerability;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class ScanReportBuilder {
    private ScanReportBuilder() {
    }

    public static ScanReport build(
            String projectName,
            int javaFileCount,
            int controllerCount,
            List<EndpointInfo> endpoints,
            List<AuthorizationResult> authorizationResults,
            List<Vulnerability> vulnerabilities
    ) {

        Map<String, Long> findingsByCwe =
                vulnerabilities.stream()
                        .collect(Collectors.groupingBy(
                                Vulnerability::cweId,
                                Collectors.counting()
                        ));

        Map<String, Long> findingsBySeverity =
                vulnerabilities.stream()
                        .collect(Collectors.groupingBy(
                                Vulnerability::severity,
                                Collectors.counting()
                        ));

        ScanReport.ScanSummary summary =
                new ScanReport.ScanSummary(
                        javaFileCount,
                        controllerCount,
                        endpoints.size(),
                        vulnerabilities.size(),
                        findingsByCwe,
                        findingsBySeverity
                );

        return new ScanReport(
                "AuthZ Guard",
                "1.0.0",
                projectName,
                Instant.now().toString(),
                summary,
                endpoints,
                authorizationResults,
                vulnerabilities
        );
    }
}