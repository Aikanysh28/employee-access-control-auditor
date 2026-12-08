package com.company.accessauditor.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.accessauditor.security.dto.LoginRequest;
import com.company.accessauditor.security.dto.TokenResponse;
import com.company.accessauditor.security.jwt.JwtTokenService;
import com.company.accessauditor.user.entity.User;
import com.company.accessauditor.user.service.UserService;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "auditor@company.com";
    private static final String PASSWORD = "Correct-Password-1";
    private static final String HASH = "stored-hash";

    @Mock
    private UserService userService;

    @Mock
    private AccountStateService accountStateService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenService jwtTokenService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("dummy-hash");
        authService = new AuthService(userService, accountStateService, passwordEncoder, jwtTokenService);
    }

    @Test
    void should_IssueToken_When_CredentialsValidAndAccountActive() {
        User user = new User(EMAIL, HASH, Set.of());
        when(userService.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
        when(accountStateService.isAllowedToAccess(user)).thenReturn(true);
        when(jwtTokenService.issue(user.getId())).thenReturn(new JwtTokenService.IssuedToken("jwt", 3600));

        TokenResponse response = authService.login(new LoginRequest(EMAIL, PASSWORD));

        assertThat(response.accessToken()).isEqualTo("jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600);
    }

    @Test
    void should_RejectAndStillCheckPassword_When_EmailIsUnknown() {
        when(userService.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(BadCredentialsException.class);
        verify(passwordEncoder).matches(PASSWORD, "dummy-hash");
        verify(jwtTokenService, never()).issue(any());
    }

    @Test
    void should_Reject_When_PasswordIsWrong() {
        User user = new User(EMAIL, HASH, Set.of());
        when(userService.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage(AuthService.INVALID_CREDENTIALS_MESSAGE);
    }

    @Test
    void should_RejectWithSameMessage_When_AccountIsNotActive() {
        User user = new User(EMAIL, HASH, Set.of());
        when(userService.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
        when(accountStateService.isAllowedToAccess(user)).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage(AuthService.INVALID_CREDENTIALS_MESSAGE);
        verify(jwtTokenService, never()).issue(any());
    }
}
