package org.example.ui;

import org.example.analyzer.SecurityConfigAnalyzer;
import org.example.model.AuthorizationResult;
import org.example.model.ControllerInfo;
import org.example.model.EndpointInfo;
import org.example.model.Vulnerability;

import java.util.List;

public record ScanResult(
        int entryCount,
        long totalBytes,
        List<String> javaFiles,
        List<ControllerInfo> controllers,
        List<EndpointInfo>  endpoints,
        List<AuthorizationResult> authorizationResults,
          SecurityConfigAnalyzer.SecurityConfigResult securityConfig,
        List<Vulnerability> vulnerabilities
) {
}
