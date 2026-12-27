package org.example.rules;

import org.example.model.AuthorizationResult;
import org.example.model.Vulnerability;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class PrivilageEscalationRule {

    private static final Set<String> WRITE_METHODS= Set.of("POST",
            "PUT",
            "PATCH",
            "DELETE"
            );
    private PrivilageEscalationRule(){}

    public  static Optional<Vulnerability> evaluate(AuthorizationResult auth){
        String httpMethod=
                auth.httpMethod().toUpperCase(Locale.ROOT);
        String endpoint=auth.endpointPath().toLowerCase(Locale.ROOT);

        boolean sensitivePath= endpoint.matches(".*(?:|/)(admin|roles|permissions|"
        +"privilages|users|accounts)(?:/|$).*");

        boolean sensitiveOperation= WRITE_METHODS.contains(httpMethod) && sensitivePath;
        if(!sensitiveOperation){
            return Optional.empty();
        }
        if(!"REVIEW_REQURIED".equals(auth.authorizationStatus())){
            return  Optional.empty();
        }
        return Optional.of(new Vulnerability(
                "Sensitive Operation Requries authorization Review",
                "CWE-269",
                "INFO",
                "LOW",
                auth.httpMethod(),
                auth.endpointPath(),
                auth.controllerName(),
                "Sensitive write operation identified."
                +"Authorization ramins unverified .",
                "This endpoint performs an operation that "
                +"may requrie elevated privilages."
                +"The Scanner has not established"
                +"whether appropiate authorization"
                +"is enforced.",
                "Verify role and permission checks"
                +"object ownership , tenant isolation,"
                +"and authorization at the service layer."

        ));

    }

}
