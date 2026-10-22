package com.skincareai.security.oauth2;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import com.skincareai.auth.AuthService;
import com.skincareai.common.exception.ApiException;
import com.skincareai.config.AppProperties;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

/**
 * Finishes the Google login: creates or links the local account, then redirects to the SPA with our own JWT in
 * the URL fragment (fragments are never sent to servers, so the token stays out of access logs). The HTTP session
 * used during the OAuth2 handshake is discarded because the API is stateless.
 */
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;
    private final AppProperties appProperties;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
        String target;
        try {
            String token = authService.loginWithGoogle(
                    oauthUser.getAttribute("sub"),
                    oauthUser.getAttribute("email"),
                    oauthUser.getAttribute("name"),
                    oauthUser.getAttribute("picture"),
                    Boolean.TRUE.equals(oauthUser.getAttribute("email_verified")));
            target = callbackUrl().fragment("token=" + token).build().toUriString();
        } catch (ApiException ex) {
            target = callbackUrl().queryParam("error", ex.getMessage()).encode().build().toUriString();
        }

        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        response.sendRedirect(target);
    }

    private UriComponentsBuilder callbackUrl() {
        return UriComponentsBuilder.fromUriString(appProperties.frontendUrl()).path("/oauth2/callback");
    }
}
