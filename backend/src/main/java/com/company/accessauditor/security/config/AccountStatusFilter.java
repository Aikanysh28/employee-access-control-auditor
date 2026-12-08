package com.company.accessauditor.security.config;

import com.company.accessauditor.common.security.AuthenticatedUser;
import com.company.accessauditor.security.service.AccountStateService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Runs after JWT validation. Replaces the token-based authentication with the current state of the
 * account from the database: rejects inactive users and users linked to inactive employees, and
 * applies the system roles the user has now rather than when the token was issued.
 */
public class AccountStatusFilter extends OncePerRequestFilter {

    private static final String ROLE_PREFIX = "ROLE_";

    private final AccountStateService accountStateService;
    private final AuthenticationEntryPoint authenticationEntryPoint;
    private final SecurityContextHolderStrategy contextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();

    public AccountStatusFilter(AccountStateService accountStateService,
                               AuthenticationEntryPoint authenticationEntryPoint) {
        this.accountStateService = accountStateService;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = contextHolderStrategy.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            chain.doFilter(request, response);
            return;
        }
        Optional<AuthenticatedUser> account = parseUserId(jwtAuthentication.getName())
                .flatMap(accountStateService::loadActiveAccount);
        if (account.isEmpty()) {
            contextHolderStrategy.clearContext();
            authenticationEntryPoint.commence(request, response,
                    new DisabledException("Account is not active"));
            return;
        }
        SecurityContext context = contextHolderStrategy.createEmptyContext();
        context.setAuthentication(toAuthentication(account.get()));
        contextHolderStrategy.setContext(context);
        chain.doFilter(request, response);
    }

    private static Authentication toAuthentication(AuthenticatedUser user) {
        List<SimpleGrantedAuthority> authorities = user.systemRoles().stream()
                .map(role -> new SimpleGrantedAuthority(ROLE_PREFIX + role))
                .toList();
        return UsernamePasswordAuthenticationToken.authenticated(user, null, authorities);
    }

    private static Optional<UUID> parseUserId(String subject) {
        try {
            return Optional.of(UUID.fromString(subject));
        } catch (IllegalArgumentException invalidSubject) {
            return Optional.empty();
        }
    }
}
