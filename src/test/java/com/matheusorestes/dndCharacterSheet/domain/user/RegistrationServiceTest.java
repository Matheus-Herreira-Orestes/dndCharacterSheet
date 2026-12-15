package com.matheusorestes.dndCharacterSheet.domain.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {
    @Mock UserRepository repository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks RegistrationService service;

    @Test
    void registersOnlyRegularUsersWithEncodedPasswords() {
        when(passwordEncoder.encode("long-password")).thenReturn("encoded-password");
        service.register(new RegisterDTO("adventurer", "long-password"));

        var captor = ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getRole()).isEqualTo(UserRole.USER);
        assertThat(captor.getValue().getPassword()).isEqualTo("encoded-password");
        assertThat(captor.getValue().getLogin()).isEqualTo("adventurer");
    }

    @Test
    void rejectsDuplicateLoginBeforeEncodingOrSaving() {
        when(repository.existsByLogin("adventurer")).thenReturn(true);
        assertThatThrownBy(() -> service.register(new RegisterDTO("adventurer", "long-password")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verifyNoInteractions(passwordEncoder);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void preservesDatabaseConflictWhenAnotherRegistrationWinsTheRace() {
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-password");
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate login"));
        assertThatThrownBy(() -> service.register(new RegisterDTO("adventurer", "long-password")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
