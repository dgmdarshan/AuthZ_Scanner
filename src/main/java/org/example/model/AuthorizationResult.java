package org.example.model;

import java.util.List;

public record AuthorizationResult(
        String controllerName,
        String javaMethodName,
        String httpMethod,
        String endpointPath,
        String authorizationStatus,
        List<String> evidence,
        String description
) {
}
