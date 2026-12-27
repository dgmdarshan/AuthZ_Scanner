package org.example.parser;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.expr.*;
import org.example.model.ControllerInfo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ControllerParser {
    private ControllerParser() {
    }

    public static List<ControllerInfo> parse(
            List<Path> javaFiles
    ) throws IOException {

        List<ControllerInfo> controllers =
                new ArrayList<>();

        JavaParser parser = new JavaParser(
                new ParserConfiguration()
                        .setLanguageLevel(
                                ParserConfiguration.LanguageLevel.JAVA_17
                        )
        );

        for (Path javaFile : javaFiles) {

            ParseResult<CompilationUnit> result =
                    parser.parse(javaFile);

            if (!result.isSuccessful()
                    || result.getResult().isEmpty()) {

                throw new IOException(
                        "Unable to parse Java source: "
                                + javaFile
                                + " Problems: "
                                + result.getProblems()
                );
            }

            CompilationUnit compilationUnit =
                    result.getResult().orElseThrow();

            String packageName =
                    compilationUnit.getPackageDeclaration()
                            .map(pkg -> pkg.getNameAsString())
                            .orElse("");

            List<ClassOrInterfaceDeclaration> classes =
                    compilationUnit.findAll(
                            ClassOrInterfaceDeclaration.class
                    );

            for (ClassOrInterfaceDeclaration classDeclaration
                    : classes) {

                if (classDeclaration.isInterface()) {
                    continue;
                }

                String controllerType =
                        detectControllerType(classDeclaration);

                if (controllerType == null) {
                    continue;
                }

                String basePath =
                        extractBasePath(classDeclaration);

                controllers.add(
                        new ControllerInfo(
                                classDeclaration.getNameAsString(),
                                packageName,
                                controllerType,
                                basePath,
                                javaFile
                        )
                );
            }
        }

        return List.copyOf(controllers);
    }

    private static String detectControllerType(
            ClassOrInterfaceDeclaration declaration
    ) {

        for (AnnotationExpr annotation :
                declaration.getAnnotations()) {

            String annotationName =
                    simpleName(annotation.getNameAsString());

            if ("RestController".equals(annotationName)) {
                return "REST_CONTROLLER";
            }

            if ("Controller".equals(annotationName)) {
                return "CONTROLLER";
            }
        }

        return null;
    }

    private static String extractBasePath(
            ClassOrInterfaceDeclaration declaration
    ) {

        for (AnnotationExpr annotation :
                declaration.getAnnotations()) {

            if (!"RequestMapping".equals(
                    simpleName(annotation.getNameAsString())
            )) {
                continue;
            }

            if (annotation instanceof SingleMemberAnnotationExpr single) {
                return extractStringValue(single.getMemberValue());
            }

            if (annotation instanceof NormalAnnotationExpr normal) {

                for (MemberValuePair pair : normal.getPairs()) {

                    if (pair.getNameAsString().equals("value")
                            || pair.getNameAsString().equals("path")) {

                        return extractStringValue(pair.getValue());
                    }
                }
            }
        }

        return "";
    }

    private static String extractStringValue(
            Expression expression
    ) {

        if (expression instanceof StringLiteralExpr literal) {
            return literal.asString();
        }

        if (expression instanceof ArrayInitializerExpr array) {

            Optional<String> firstValue =
                    array.getValues()
                            .stream()
                            .filter(StringLiteralExpr.class::isInstance)
                            .map(StringLiteralExpr.class::cast)
                            .map(StringLiteralExpr::asString)
                            .findFirst();

            return firstValue.orElse("");
        }

        return "";
    }

    private static String simpleName(String name) {

        int lastDot = name.lastIndexOf('.');

        return lastDot >= 0
                ? name.substring(lastDot + 1)
                : name;
    }
}