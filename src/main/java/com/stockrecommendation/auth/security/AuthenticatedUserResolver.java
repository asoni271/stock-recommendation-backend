package com.stockrecommendation.auth.security;

import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.exception.SRPException;
import com.stockrecommendation.user.entity.User;
import com.stockrecommendation.user.enumeration.UserStatus;
import com.stockrecommendation.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Resolves the currently authenticated {@link User} entity from the Spring Security context.
 */
@Component
@RequiredArgsConstructor
public class AuthenticatedUserResolver {

    private final UserRepository userRepository;

    public User resolveActiveUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new SRPException(ErrorCode.UNAUTHORIZED, ResponseMessages.UNAUTHORIZED);
        }

        Object principal = authentication.getPrincipal();
        User user;
        if (principal instanceof AuthenticatedUser authenticatedUser) {
            user = userRepository.findById(authenticatedUser.getUserId())
                    .orElseThrow(() -> new SRPException(ErrorCode.UNAUTHORIZED, "Authenticated user not found"));
        } else if (principal instanceof UserDetails userDetails) {
            user = userRepository.findByUsernameIgnoreCase(userDetails.getUsername())
                    .orElseThrow(() -> new SRPException(ErrorCode.UNAUTHORIZED, "Authenticated user not found"));
        } else {
            throw new SRPException(ErrorCode.UNAUTHORIZED, ResponseMessages.UNAUTHORIZED);
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new SRPException(ErrorCode.ACCOUNT_DISABLED, ErrorCode.ACCOUNT_DISABLED.getDefaultMessage());
        }
        return user;
    }
}
