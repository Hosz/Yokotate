package com.kyofoundation.yokotate.modules.identity.mapper;

import com.kyofoundation.yokotate.modules.identity.dto.request.RegisterRequest;
import com.kyofoundation.yokotate.modules.identity.dto.request.UpdateUserProfileRequest;
import com.kyofoundation.yokotate.modules.identity.dto.response.UserProfileResponse;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.entity.UserOAuthIdentity;
import com.kyofoundation.yokotate.modules.identity.enums.CycleMode;
import com.kyofoundation.yokotate.modules.identity.enums.OAuthProvider;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Mapper dedicado entre entidades de identidade e records DTO.
 */
@Component
public class UserMapper {

    public User toNewLocalUser(
            RegisterRequest request,
            String normalizedEmail,
            String passwordHash,
            String baseCurrency,
            String timezone
    ) {
        return User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordHash)
                .displayName(request.displayName().trim())
                .baseCurrency(baseCurrency)
                .preferredCycleMode(CycleMode.CALENDAR_MONTH)
                .expectedMonthlyIncomeCents(0L)
                .autoApproveEnabled(false)
                .timezone(timezone)
                .build();
    }

    public User toNewOAuthUser(String normalizedEmail, String displayName) {
        String resolvedName = (displayName == null || displayName.isBlank())
                ? normalizedEmail.substring(0, normalizedEmail.indexOf('@'))
                : displayName.trim();
        if (resolvedName.length() > 120) {
            resolvedName = resolvedName.substring(0, 120);
        }

        return User.builder()
                .email(normalizedEmail)
                .passwordHash(null)
                .displayName(resolvedName)
                .baseCurrency("BRL")
                .preferredCycleMode(CycleMode.CALENDAR_MONTH)
                .expectedMonthlyIncomeCents(0L)
                .autoApproveEnabled(false)
                .timezone("America/Sao_Paulo")
                .build();
    }

    public UserOAuthIdentity toOAuthIdentity(
            User user,
            OAuthProvider provider,
            String providerSubjectId,
            String providerEmail
    ) {
        return UserOAuthIdentity.builder()
                .user(user)
                .provider(provider)
                .providerSubjectId(providerSubjectId)
                .providerEmail(providerEmail)
                .build();
    }

    public void applyProfileUpdate(User user, UpdateUserProfileRequest request) {
        if (request.displayName() != null) {
            user.setDisplayName(request.displayName().trim());
        }
        if (request.baseCurrency() != null) {
            user.setBaseCurrency(request.baseCurrency().trim().toUpperCase(Locale.ROOT));
        }
        if (request.preferredCycleMode() != null) {
            user.setPreferredCycleMode(request.preferredCycleMode());
        }
        if (request.expectedMonthlyIncomeCents() != null) {
            user.setExpectedMonthlyIncomeCents(request.expectedMonthlyIncomeCents());
        }
        if (request.autoApproveEnabled() != null) {
            user.setAutoApproveEnabled(request.autoApproveEnabled());
        }
        if (request.timezone() != null) {
            user.setTimezone(request.timezone().trim());
        }
    }

    public UserProfileResponse toProfileResponse(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getBaseCurrency(),
                user.getPreferredCycleMode(),
                user.getExpectedMonthlyIncomeCents(),
                user.isAutoApproveEnabled(),
                user.getTimezone(),
                user.getCreatedAt()
        );
    }
}
