package com.company.accessauditor.security.service;

import com.company.accessauditor.common.exception.BusinessRuleException;
import com.company.accessauditor.common.security.AuthenticatedUser;
import com.company.accessauditor.security.dto.CurrentUserResponse;
import com.company.accessauditor.security.dto.LoginRequest;
import com.company.accessauditor.security.dto.TokenResponse;
import com.company.accessauditor.security.jwt.JwtTokenService;
import com.company.accessauditor.user.entity.User;
import com.company.accessauditor.user.service.UserService;
import java.util.Optional;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login and password change. Application logins never touch employee data such as
 * {@code Employee.lastLoginAt}.
 */
@Service
public class AuthService {

    static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password";

    private final UserService userService;
    private final AccountStateService accountStateService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    /**
     * Compared against when the email is unknown, so that response time does not reveal
     * whether an account exists.
     */
    private final String dummyPasswordHash;

    public AuthService(UserService userService,
                       AccountStateService accountStateService,
                       PasswordEncoder passwordEncoder,
                       JwtTokenService jwtTokenService) {
        this.userService = userService;
        this.accountStateService = accountStateService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.dummyPasswordHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    /**
     * Authenticates by email and password. Unknown emails, wrong passwords and inactive accounts all
     * fail with the same error.
     *
     * @throws BadCredentialsException when the credentials are invalid or the account is not active
     */
    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        Optional<User> user = userService.findByEmail(request.email());
        String passwordHash = user.map(User::getPasswordHash).orElse(dummyPasswordHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), passwordHash);
        if (user.isEmpty() || !passwordMatches || !accountStateService.isAllowedToAccess(user.get())) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }
        JwtTokenService.IssuedToken token = jwtTokenService.issue(user.get().getId());
        return new TokenResponse(token.value(), TokenResponse.BEARER, token.expiresInSeconds());
    }

    @Transactional
    public void changePassword(AuthenticatedUser currentUser, String currentPassword, String newPassword) {
        User user = userService.findWithSystemRoles(currentUser.id())
                .orElseThrow(() -> new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("The current password is incorrect");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("The new password must differ from the current password");
        }
        userService.changePassword(user.getId(), newPassword);
    }

    public CurrentUserResponse describe(AuthenticatedUser currentUser) {
        return new CurrentUserResponse(currentUser.id(), currentUser.email(), currentUser.systemRoles());
    }
}
