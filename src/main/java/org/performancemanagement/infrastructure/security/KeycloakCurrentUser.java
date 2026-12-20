package org.performancemanagement.infrastructure.security;

import org.performancemanagement.application.port.CurrentUser;
import org.performancemanagement.application.service.EmployeeService;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

@Component
public class KeycloakCurrentUser implements CurrentUser {
    private OidcUser current() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof OidcUser user)) {
            throw new EmployeeService.Forbidden();
        }
        return user;
    }

    static Identity identify(OidcUser user) {
        var token = user.getIdToken();
        return new Identity(token.getIssuer().toString(), token.getSubject());
    }

    @Override
    public Identity identity() {
        return identify(current());
    }

    @Override
    public boolean admin() {
        var roles = current().getIdToken().getClaimAsStringList("journal_roles");
        return roles != null && roles.contains("journal-admin");
    }
}
