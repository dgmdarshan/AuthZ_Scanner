package org.example.rules;

import org.example.model.AuthorizationResult;
import org.example.model.Vulnerability;

import java.util.Optional;
import java.util.regex.Pattern;

public final class IDORDetectionRule {
    private static final Pattern OBJECT_IDENTIFIER= Pattern.compile(
            "\\{(?:accountId|userId|customerId|"
                    +"paymentId|orderId|documentId|"
                     + "resourceId|ownerId)\\}",Pattern.CASE_INSENSITIVE
    );
    private IDORDetectionRule(){}

    public static Optional<Vulnerability> evaluate(AuthorizationResult auth){
        String endpoint= auth.endpointPath();

        if(!OBJECT_IDENTIFIER.matcher(endpoint).find()){
            return Optional.empty();
        }
        if(!"REVIEW_REQURIED".equals(auth.authorizationStatus())){
            return Optional.empty();
        }
        return  Optional.of(new
                        Vulnerability(
                                "Potential IDOR -Ownership Check Requried",
                "CWE-639",
                "INFO",
                "LOW",
                auth.httpMethod(),
                endpoint,
                auth.controllerName(),
                "Object identifier detected in URL:"
                +endpoint
                +". Authorization remains unverified.",
                "The endpoint accepts an object identifier."
                +"The scanner as not established wether"
                +"the requesting principal is authorized"
                +"to access the referenced object.",
                "Trace the identifier into the service and "
                        +"repository layers. Verifiy object-level"
                        +"authorization using the authenticated"
                        +"principal and applicable tenant boundaries."

                )
                );
    }
}
