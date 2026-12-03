package com.kyofoundation.yokotate.modules.identity.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.identity.entity.User;
import com.kyofoundation.yokotate.modules.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Finder dedicado para consultas de usuários.
 */
@Component
@RequiredArgsConstructor
public class UserFinder {

    private final UserRepository userRepository;

    public User findById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
    }

    public Optional<User> findOptionalByEmail(String normalizedEmail) {
        return userRepository.findByEmail(normalizedEmail);
    }

    public boolean existsByEmail(String normalizedEmail) {
        return userRepository.existsByEmail(normalizedEmail);
    }
}
