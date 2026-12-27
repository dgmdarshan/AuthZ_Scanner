package org.example.analyzer;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class SecurityConfigAnalyzer {
    private static  final Set<String> SECURITY_METHODS= Set.of(
            "requestMatchers",
            "antMatchers",
            "anyRequest",
            "authenticated",
            "hasRole",
            "hasAnyRole",
            "hasAuthority",
            "hasAnyAuthority",
            "permitAll",
            "denyAll",
            "access"
    );

    public  static  SecurityConfigResult  analyze(List<Path> javaFiles) throws IOException{
        JavaParser parser=new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_17));


        boolean securityConfigurationFound=false;
        Set<String> securityMethods=new LinkedHashSet<>();
        List<String> evidence=new ArrayList<>();

        for(Path javaFile: javaFiles){
            ParseResult<CompilationUnit> parseResult=parser.parse(javaFile);

            if(!parseResult.isSuccessful()||parseResult.getResult().isEmpty()){
                throw new IOException("Unable to parse security source:"+javaFile);
            }

            CompilationUnit compilationUnit=parseResult.getResult().orElseThrow();
            boolean containsSecurityFilterChain=compilationUnit.findAll(MethodDeclaration.class).stream().anyMatch(
                    method->method.getTypeAsString().contains("SecurityFilterChains")
            );

            boolean conatinsLegacySecurityConfiguration= compilationUnit.findAll(com.github.javaparser.ast.body.ClassOrInterfaceDeclaration.class)
                    .stream().anyMatch(declaration->declaration.getExtendedTypes()
                            .stream().anyMatch(type->type.getNameAsString().equals("WebSecurityConfigurerAdapter")));

            if(containsSecurityFilterChain || conatinsLegacySecurityConfiguration){
                securityConfigurationFound=true;
                evidence.add("Security configuration candidate: "+javaFile.getFileName());
                for(MethodCallExpr call: compilationUnit.findAll(MethodCallExpr.class)){
                    String methodName=call.getNameAsString();
                    if (SECURITY_METHODS.contains(methodName)){
                        securityMethods.add(methodName);
                    }
                }

            }

        }
        return  new SecurityConfigResult(
                securityConfigurationFound,
                List.copyOf(securityMethods),
                List.copyOf(evidence)
        );

    }
    public  record SecurityConfigResult( boolean configurationFound,
                                         List<String> securityMethods,
                                         List<String> evidence
    ){

    }


}
