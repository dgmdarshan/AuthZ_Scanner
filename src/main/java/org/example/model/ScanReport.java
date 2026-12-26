package org.example.model;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ScanReport(
        String scanner,
        String scannerversion,
        String projectName,
        String scannedAt,
        ScanSummary scanSummary,
        List<EndpointInfo> endpoints,
        List<AuthorizationResult> authorizationResults,
        List<Vulnerability> findings
) {

    public ScanReport{
        Objects.requireNonNull(scanner,"Scanner cannot ne null");

        Objects.requireNonNull(scannerversion,"Scanner version cannot be null");

        Objects.requireNonNull(projectName,"Project name cannot be null");

        Objects.requireNonNull(scanSummary,"Scan summary cannot be null");

        Objects.requireNonNull(scannedAt,"Scan timestamp cannot be null");

      endpoints =List.copyOf(Objects.requireNonNull(endpoints));

      authorizationResults=List.copyOf(Objects.requireNonNull(authorizationResults));

      findings=List.copyOf(Objects.requireNonNull(findings));

    }

    public record ScanSummary(
            int javaFileScanned,
            int controllersDetected,
            int endpointsDetected,
            int totalFindings,
            Map<String , Long> findingsByCwe,
            Map<String , Long> findingsBySeverity
    ){

        public  ScanSummary{
            if(javaFileScanned<0
            || controllersDetected<0
            ||endpointsDetected<0
            ||totalFindings<0){
                throw new IllegalArgumentException("Scan counts cannot be negative");
            }
            findingsByCwe=Map.copyOf(Objects.requireNonNull(findingsByCwe));
            findingsBySeverity=Map.copyOf(Objects.requireNonNull(findingsBySeverity));

        }

    }


}
