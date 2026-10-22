package com.skincareai.auth;

import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.skincareai.auth.dto.AuthDtos.AuthResponse;
import com.skincareai.auth.dto.AuthDtos.LoginRequest;
import com.skincareai.auth.dto.AuthDtos.RegisterRequest;
import com.skincareai.common.exception.ApiException;
import com.skincareai.security.JwtService;
import com.skincareai.security.UserPrincipal;
import com.skincareai.user.AuthProvider;
import com.skincareai.user.Role;
import com.skincareai.user.User;
import com.skincareai.user.UserRepository;
import com.skincareai.user.dto.UserResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.setRole(Role.USER);
        user.setProvider(AuthProvider.LOCAL);
        return toAuthResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()));
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        return toAuthResponse(user);
    }

    /**
     * Finds the account linked to the Google subject, links an existing account with the same verified email, or
     * creates a new one. Returns a JWT for the resulting user.
     */
    @Transactional
    public String loginWithGoogle(String googleId, String email, String name, String picture, boolean emailVerified) {
        if (googleId == null || email == null) {
            throw ApiException.badRequest("Google account did not provide an email address");
        }
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByGoogleId(googleId)
                .or(() -> userRepository.findByEmailIgnoreCase(normalizedEmail).map(existing -> {
                    if (!emailVerified) {
                        throw ApiException.forbidden("Google email is not verified");
                    }
                    existing.setGoogleId(googleId);
                    return existing;
                }))
                .orElseGet(() -> {
                    User created = new User();
                    created.setEmail(normalizedEmail);
                    created.setGoogleId(googleId);
                    created.setDisplayName(name != null && !name.isBlank() ? name : normalizedEmail);
                    created.setRole(Role.USER);
                    created.setProvider(AuthProvider.GOOGLE);
                    return created;
                });

        if (!user.isEnabled()) {
            throw ApiException.forbidden("Account is disabled");
        }
        if (user.getAvatarUrl() == null && picture != null) {
            user.setAvatarUrl(picture);
        }
        return jwtService.generateToken(userRepository.save(user));
    }

    private AuthResponse toAuthResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", jwtService.expiresInSeconds(),
                UserResponse.from(user));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
