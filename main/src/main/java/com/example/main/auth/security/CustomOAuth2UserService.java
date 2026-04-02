package com.example.main.auth.security;

import com.example.main.auth.entity.User;
import com.example.main.auth.enums.AuthProvider;
import com.example.main.auth.enums.RoleType;
import com.example.main.auth.enums.UserLevel;
import com.example.main.auth.enums.UserStatus;
import com.example.main.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final UserRepository userRepository;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauthUser = new DefaultOAuth2UserService().loadUser(userRequest);
        Map<String, Object> attributes = oauthUser.getAttributes();
        String email = (String) attributes.get("email");
        String givenName = (String) attributes.getOrDefault("given_name", "OAuth2");
        String familyName = (String) attributes.getOrDefault("family_name", "User");
        String providerId = (String) attributes.getOrDefault("sub", oauthUser.getName());

        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException("Email topilmadi");
        }

        AuthProvider authProvider = resolveProvider(userRequest.getClientRegistration().getRegistrationId());
        User user = userRepository.findByEmailIgnoreCase(email)
                .map(existing -> updateExistingUser(existing, authProvider, providerId, givenName, familyName))
                .orElseGet(() -> userRepository.save(User.builder()
                        .firstName(givenName)
                        .lastName(familyName)
                        .email(email.toLowerCase())
                        .password("OAUTH2_USER")
                        .verified(true)
                        .level(UserLevel.A1)
                        .authProvider(authProvider)
                        .providerId(providerId)
                        .status(UserStatus.ACTIVE)
                        .roles(new HashSet<>(Set.of(RoleType.USER)))
                        .build()));

        return AuthenticatedUser.fromUser(user, attributes);
    }

    private User updateExistingUser(User user, AuthProvider authProvider, String providerId, String firstName, String lastName) {
        user.setAuthProvider(authProvider);
        user.setProviderId(providerId);
        user.setVerified(true);
        if (user.getStatus() != UserStatus.BLOCKED) {
            user.setStatus(UserStatus.ACTIVE);
        }
        if (user.getFirstName() == null || user.getFirstName().isBlank()) {
            user.setFirstName(firstName);
        }
        if (user.getLastName() == null || user.getLastName().isBlank()) {
            user.setLastName(lastName);
        }
        return userRepository.save(user);
    }

    private AuthProvider resolveProvider(String registrationId) {
        try {
            return AuthProvider.valueOf(registrationId.toUpperCase());
        } catch (IllegalArgumentException exception) {
            return AuthProvider.LOCAL;
        }
    }
}