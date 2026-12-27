package org.example.rules;

import org.example.model.AuthorizationResult;
import org.example.model.Vulnerability;

import java.util.Optional;

public final class MissingAuthorizationRule {
    private MissingAuthorizationRule(){

    }
    public  static Optional<Vulnerability> evaluate(AuthorizationResult auth){
        if(!"REVIEW_REQURIED".equals(auth.authorizationStatus())){
            return Optional.empty();
        }
        return  Optional.of(
                new Vulnerability(
                        "Potential Missing Authorization",
                        "CWE-862",
                        "INFO",
                        "LOW",
                        auth.httpMethod(),
                        auth.endpointPath(),
                        auth.controllerName(),
                        String.join(";", auth.evidence()),
                        "The scanner could not establish"
                        +"authorization enforcement for this endpoint.",
                        "Review SecurityFilterChain rules,"
                        +"method-level security , service-layer"
                        +"authorization and applicable gateway policies."
                )

        );
    }
}
