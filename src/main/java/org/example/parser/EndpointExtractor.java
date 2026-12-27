package org.example.parser;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.*;
import org.example.model.ControllerInfo;
import org.example.model.EndpointInfo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class EndpointExtractor {
    private static final Set<String> AUTH_ANNOTATIONS =
            Set.of(
                    "PreAuthorize",
                    "PostAuthorize",
                    "Secured",
                    "RolesAllowed",
                    "PermitAll",
                    "DenyAll"
            );

    private EndpointExtractor() {
    }

    public static List<EndpointInfo> extract(
            List<ControllerInfo> controllers
    ) throws IOException {

        List<EndpointInfo> endpoints =
                new ArrayList<>();

        JavaParser parser = new JavaParser(
                new ParserConfiguration()
                        .setLanguageLevel(
                                ParserConfiguration.LanguageLevel.JAVA_17
                        )
        );

        for (ControllerInfo controller : controllers) {

            Path sourceFile = controller.sourceFile();

            ParseResult<CompilationUnit> result =
                    parser.parse(sourceFile);

            if (!result.isSuccessful()
                    || result.getResult().isEmpty()) {

                throw new IOException(
                        "Failed to parse controller: "
                                + sourceFile
                );
            }

            CompilationUnit compilationUnit =
                    result.getResult().orElseThrow();

            for (ClassOrInterfaceDeclaration declaration :
                    compilationUnit.findAll(
                            ClassOrInterfaceDeclaration.class
                    )) {

                if (!declaration.getNameAsString()
                        .equals(controller.className())) {
                    continue;
                }

                List<String> classPaths =
                        getClassPaths(declaration);

                List<String> classAuth =
                        getAuthorizationAnnotations(
                                declaration.getAnnotations()
                        );

                for (MethodDeclaration method :
                        declaration.getMethods()) {

                    List<Mapping> mappings =
                            getMethodMappings(method);

                    if (mappings.isEmpty()) {
                        continue;
                    }

                    List<String> methodAuth =
                            getAuthorizationAnnotations(
                                    method.getAnnotations()
                            );

                    List<String> allAuth =
                            new ArrayList<>(classAuth);

                    allAuth.addAll(methodAuth);

                    for (Mapping mapping : mappings) {

                        for (String classPath : classPaths) {

                            for (String methodPath :
                                    mapping.paths()) {

                                String fullPath =
                                        combinePaths(
                                                classPath,
                                                methodPath
                                        );

                                for (String httpMethod :
                                        mapping.httpMethods()) {

                                    endpoints.add(
                                            new EndpointInfo(
                                                    controller.className(),
                                                    method.getNameAsString(),
                                                    httpMethod,
                                                    fullPath,
                                                    allAuth,
                                                    sourceFile
                                                            .getFileName()
                                                            .toString()
                                            )
                                    );
                                }
                            }
                        }
                    }
                }
            }
        }

        return List.copyOf(endpoints);
    }

    private static List<String> getClassPaths(
            ClassOrInterfaceDeclaration declaration
    ) {

        for (AnnotationExpr annotation :
                declaration.getAnnotations()) {

            if (simpleName(annotation.getNameAsString())
                    .equals("RequestMapping")) {

                return getPaths(annotation);
            }
        }

        return List.of("");
    }

    private static List<Mapping> getMethodMappings(
            MethodDeclaration method
    ) {

        List<Mapping> mappings = new ArrayList<>();

        for (AnnotationExpr annotation :
                method.getAnnotations()) {

            String name =
                    simpleName(annotation.getNameAsString());

            List<String> httpMethods = switch (name) {

                case "GetMapping" ->
                        List.of("GET");

                case "PostMapping" ->
                        List.of("POST");

                case "PutMapping" ->
                        List.of("PUT");

                case "DeleteMapping" ->
                        List.of("DELETE");

                case "PatchMapping" ->
                        List.of("PATCH");

                case "RequestMapping" ->
                        getRequestMethods(annotation);

                default ->
                        List.of();
            };

            if (!httpMethods.isEmpty()) {

                mappings.add(
                        new Mapping(
                                httpMethods,
                                getPaths(annotation)
                        )
                );
            }
        }

        return mappings;
    }

    private static List<String> getRequestMethods(
            AnnotationExpr annotation
    ) {

        if (!(annotation instanceof NormalAnnotationExpr normal)) {
            return List.of("ANY");
        }

        for (MemberValuePair pair : normal.getPairs()) {

            if (!pair.getNameAsString().equals("method")) {
                continue;
            }

            List<String> methods = new ArrayList<>();

            Expression expression = pair.getValue();

            List<Expression> values =
                    expression instanceof ArrayInitializerExpr array
                            ? new ArrayList<>(array.getValues())
                            : List.of(expression);

            for (Expression value : values) {

                String text = value.toString();

                int lastDot = text.lastIndexOf('.');

                String method =
                        lastDot >= 0
                                ? text.substring(lastDot + 1)
                                : text;

                if (Set.of(
                        "GET",
                        "POST",
                        "PUT",
                        "DELETE",
                        "PATCH",
                        "HEAD",
                        "OPTIONS",
                        "TRACE"
                ).contains(method)) {

                    methods.add(method);
                }
            }

            return methods.isEmpty()
                    ? List.of("UNRESOLVED")
                    : methods;
        }

        return List.of("ANY");
    }

    private static List<String> getPaths(
            AnnotationExpr annotation
    ) {

        if (annotation instanceof SingleMemberAnnotationExpr single) {

            return extractStrings(
                    single.getMemberValue()
            );
        }

        if (annotation instanceof NormalAnnotationExpr normal) {

            for (MemberValuePair pair : normal.getPairs()) {

                if (pair.getNameAsString().equals("value")
                        || pair.getNameAsString().equals("path")) {

                    return extractStrings(
                            pair.getValue()
                    );
                }
            }
        }

        return List.of("");
    }

    private static List<String> extractStrings(
            Expression expression
    ) {

        if (expression instanceof StringLiteralExpr literal) {

            return List.of(literal.asString());
        }

        if (expression instanceof ArrayInitializerExpr array) {

            List<String> paths = new ArrayList<>();

            for (Expression value : array.getValues()) {

                if (value instanceof StringLiteralExpr literal) {
                    paths.add(literal.asString());
                } else {
                    paths.add("UNRESOLVED:" + value);
                }
            }

            return paths.isEmpty()
                    ? List.of("")
                    : paths;
        }

        return List.of("UNRESOLVED:" + expression);
    }

    private static List<String> getAuthorizationAnnotations(
            List<AnnotationExpr> annotations
    ) {

        List<String> auth = new ArrayList<>();

        for (AnnotationExpr annotation : annotations) {

            String name =
                    simpleName(annotation.getNameAsString());

            if (AUTH_ANNOTATIONS.contains(name)) {

                auth.add(annotation.toString());
            }
        }

        return auth;
    }




    private static String combinePaths(
            String classPath,
            String methodPath
    ) {

        String combined =
                "/" + classPath + "/" + methodPath;

        combined = combined.replaceAll("/+", "/");

        if (combined.length() > 1
                && combined.endsWith("/")) {

            combined =
                    combined.substring(
                            0,
                            combined.length() - 1
                    );
        }

        return combined;
    }

    private static String simpleName(String name) {

        int lastDot = name.lastIndexOf('.');

        return lastDot >= 0
                ? name.substring(lastDot + 1)
                : name;
    }

    private record Mapping(
            List<String> httpMethods,
            List<String> paths
    ) {
    }
}