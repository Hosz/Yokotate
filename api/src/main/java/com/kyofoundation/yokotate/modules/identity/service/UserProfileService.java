package com.kyofoundation.yokotate.modules.identity.service;

import com.kyofoundation.yokotate.common.security.TenantContext;
import com.kyofoundation.yokotate.modules.identity.dto.request.UpdateUserProfileRequest;
import com.kyofoundation.yokotate.modules.identity.dto.response.UserProfileResponse;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.finder.UserFinder;
import com.kyofoundation.yokotate.modules.identity.mapper.UserMapper;
import com.kyofoundation.yokotate.modules.identity.repository.UserRepository;
import com.kyofoundation.yokotate.modules.identity.validator.UserProfileValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Serviço de consulta e atualização controlada do perfil do usuário autenticado (RF02).
 */
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final TenantContext tenantContext;
    private final UserFinder userFinder;
    private final UserProfileValidator userProfileValidator;
    private final UserMapper userMapper;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentProfile() {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        userProfileValidator.validateActiveUser(user);
        return userMapper.toProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateCurrentProfile(UpdateUserProfileRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        User user = userFinder.findById(tenantId);
        userProfileValidator.validateActiveUser(user);
        userProfileValidator.validateUpdateRequest(request);

        userMapper.applyProfileUpdate(user, request);
        User updated = userRepository.save(user);
        return userMapper.toProfileResponse(updated);
    }
}
