package org.example.ui;

import java.util.List;

public record ScanResult(
        int entryCount,
        long totalBytes,
        List<String> javaFiles,
        List<ControllerInfo> controllers,
        List<EndpointInfo>  endpoints,
        List<AuthorizationResult> authorizationResults,
        SecurityConfigurationAnalyzer.SecurityConfigResult securityConfig,
        List<Vulnerability> vulnerabilities
) {
}
