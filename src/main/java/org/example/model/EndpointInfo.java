package org.example.model;

import java.util.List;

public record EndpointInfo(
        String controllerName,
        String javaMethodName,
        String httpMethod,
        String endpointPath,
        List<String> authorizationAnnotations,
        String sourceFile
) {
    public EndpointInfo{
        authorizationAnnotations=
                List.copyOf(authorizationAnnotations);
    }
}
