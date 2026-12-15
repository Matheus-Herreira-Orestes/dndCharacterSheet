package com.matheusorestes.dndCharacterSheet.domain.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegisterDTO dto) {
        if (repository.existsByLogin(dto.Login())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Login is already registered.");
        }
        // The unique database constraint also protects concurrent registrations.
        repository.saveAndFlush(new User(dto.Login(), passwordEncoder.encode(dto.Password()), UserRole.USER));
    }
}
