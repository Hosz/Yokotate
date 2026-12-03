package com.kyofoundation.yokotate.modules.identity.controller;

import com.kyofoundation.yokotate.modules.identity.dto.request.UpdateUserProfileRequest;
import com.kyofoundation.yokotate.modules.identity.dto.response.UserProfileResponse;
import com.kyofoundation.yokotate.modules.identity.service.UserProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller enxuto para leitura e atualização do perfil do próprio tenant autenticado.
 */
@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping
    public ResponseEntity<UserProfileResponse> getProfile() {
        return ResponseEntity.ok(userProfileService.getCurrentProfile());
    }

    @PatchMapping
    public ResponseEntity<UserProfileResponse> updateProfile(@Valid @RequestBody UpdateUserProfileRequest request) {
        return ResponseEntity.ok(userProfileService.updateCurrentProfile(request));
    }
}
