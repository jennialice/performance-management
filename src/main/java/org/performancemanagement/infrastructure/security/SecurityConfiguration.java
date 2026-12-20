package org.performancemanagement.infrastructure.security;

import org.performancemanagement.application.service.EmployeeService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, EmployeeService people,
                                    ClientRegistrationRepository clients) throws Exception {
        var provider = new OidcUserService();
        var logout = new OidcClientInitiatedLogoutSuccessHandler(clients);
        logout.setPostLogoutRedirectUri("{baseUrl}/signed-out.html");

        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/signed-out.html", "/journal.css", "/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, error) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        response.setStatus(401);
                    } else {
                        response.sendRedirect("/oauth2/authorization/keycloak");
                    }
                }))
                .oauth2Login(login -> login
                        .userInfoEndpoint(endpoint -> endpoint.oidcUserService(request -> {
                            var user = provider.loadUser(request);
                            if (user.getEmail() == null || user.getEmail().isBlank()
                                    || user.getFullName() == null || user.getFullName().isBlank()) {
                                throw new OAuth2AuthenticationException(new OAuth2Error("missing_profile"));
                            }
                            people.onLogin(KeycloakCurrentUser.identify(user), user.getFullName(), user.getEmail());
                            return user;
                        }))
                        .defaultSuccessUrl("/", true))
                .logout(config -> config.logoutSuccessHandler(logout))
                .headers(headers -> headers.contentSecurityPolicy(policy -> policy.policyDirectives(
                        "default-src 'self'; base-uri 'none'; frame-ancestors 'none'; object-src 'none'")))
                .build();
    }
}
