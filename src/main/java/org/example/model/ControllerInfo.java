package org.example.model;

import java.nio.file.Path;

public record ControllerInfo(
        String className,
        String pacakgeName,
        String controllerType,
        String basePath,
        Path sourceFile
) {
}
