package org.example.analyzer;

import org.example.model.AuthorizationResult;
import org.example.model.EndpointInfo;

import java.util.ArrayList;
import java.util.List;

public final  class AuthorizationAnalyzer {
    private AuthorizationAnalyzer(){}

    public static  List<AuthorizationResult> analyze(List<EndpointInfo> endpoints, SecurityConfigAnalyzer.SecurityConfigResult securityConfig){
List<AuthorizationResult> results=new ArrayList<>();

for (EndpointInfo endpoint :endpoints){
    List<String> evidence=new ArrayList<>(endpoint.authorizationAnnotations());
    String status;
    String description;

    boolean hasDenyAll= containsAnnotation(evidence,"DenyAll");
    boolean hasAuthorizationAnnotation=containsAnyAnnotation(evidence,"PreAuthorize",
            "PostAuthorize",
            "Secured",
            "RolesAllowed");

    boolean hasPermitAll= containsAnnotation(evidence,"PermitAll");
    if(hasDenyAll){
        status="METHOD_SECURITY_PRESENT";
        description="Authorization-related annotations were detecte."
                +"Their enforcement and semantics requrie verification.";
    } else if (hasPermitAll) {
        status="PUBLIC_ACCESS_DECLARED";
        description="A public-access annotation was detected."
                +"Effective access may depend on other security controls.";

    } else if (securityConfig.configurationFound()) {
        status="SECURITY_CONFIGURATION_PRESENT";
        evidence.addAll(securityConfig.evidence());
        description="Spring Security configuration was detected,"
                +"but endpoint-specific authorization"
                +"has not been resolved.";

    }
    else {
        status="REVIEW_REQURIED";
        evidence.add("No direct authorization annotation or "
        +"recognized security configuration detected");

        description="Authorization enforcement could not be established"
                +"from the analyzed evidence.";

    }
    results.add(new AuthorizationResult(
            endpoint.controllerName(),
            endpoint.javaMethodName(),
            endpoint.httpMethod(),
            endpoint.endpointPath(),
            status,evidence,description
    ));
}
return  List.copyOf(results);
    }

    private static boolean containsAnnotation(
            List<String> annotations,
            String name
    ){
        return annotations.stream()
                .anyMatch(annotation->annotation.matches(
                        "(?s)^\\s*@(?:[\\w$]+\\.)*"
                        +name
                        +"\\b.*"
                ));
    }
    private static boolean containsAnyAnnotation(
            List<String> annotations,
            String... names
    ){
        for(String name:names){
            if(containsAnnotation(annotations,name)){
                return  true;
            }
        }
        return  false;
    }
}
