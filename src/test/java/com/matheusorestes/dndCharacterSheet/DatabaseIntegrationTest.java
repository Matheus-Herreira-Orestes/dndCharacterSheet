package com.matheusorestes.dndCharacterSheet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.matheusorestes.dndCharacterSheet.domain.user.*;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Opt in with a disposable PostgreSQL database; no external catalog calls are made. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "TEST_DATABASE_URL", matches = ".+")
@Transactional
class DatabaseIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository repository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired Flyway flyway;
    @Autowired JdbcTemplate jdbc;

    @Test
    void registersAsUserEvenWhenClientRequestsAdminAndCanLoginWithTheSavedHash() throws Exception {
        String login = "hero-" + UUID.randomUUID();
        String password = "long-password";
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("Login", login, "Password", password, "Role", "ADMIN"))))
                .andExpect(status().isCreated());

        User saved = (User) repository.findByLogin(login);
        assertThat(saved.getRole()).isEqualTo(UserRole.USER);
        assertThat(saved.getPassword()).isNotEqualTo(password);
        assertThat(passwordEncoder.matches(password, saved.getPassword())).isTrue();

        String response = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("Login", login, "Password", password))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(response).get("token").asText();
        mvc.perform(get("/weapon").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/weapon/all").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void rejectsRepeatedRegistrationWithConflict() throws Exception {
        String login = "duplicate-" + UUID.randomUUID();
        String body = objectMapper.writeValueAsString(Map.of("Login", login, "Password", "long-password"));
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void rejectsInvalidPasswordWithoutWritingAUser() throws Exception {
        String login = "invalid-" + UUID.randomUUID();
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("Login", login, "Password", "short"))))
                .andExpect(status().isBadRequest());
        assertThat(repository.existsByLogin(login)).isFalse();
    }

    @Test
    void returnsUnauthorizedForUnknownUsersAndIncorrectPasswords() throws Exception {
        String login = "auth-" + UUID.randomUUID();
        repository.saveAndFlush(new User(login, passwordEncoder.encode("correct-password"), UserRole.USER));
        for (String attemptedLogin : new String[] {login, "unknown-" + UUID.randomUUID()}) {
            mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("Login", attemptedLogin, "Password", "wrong-password"))))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value("Invalid credentials."));
        }
    }

    @Test
    void databaseUniqueConstraintProtectsDuplicateLogins() {
        String login = "unique-" + UUID.randomUUID();
        repository.saveAndFlush(new User(login, "encoded-password", UserRole.USER));
        assertThatThrownBy(() -> repository.saveAndFlush(new User(login, "encoded-password", UserRole.USER)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void migrationIsVersionedAndRerunningItPreservesData() {
        String login = "migration-" + UUID.randomUUID();
        repository.saveAndFlush(new User(login, "encoded-password", UserRole.USER));
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");
        assertThat(flyway.getConfiguration().isBaselineOnMigrate()).isFalse();
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(repository.existsByLogin(login)).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history where success = true", Integer.class))
                .isEqualTo(1);
    }
}
