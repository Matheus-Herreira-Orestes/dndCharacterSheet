package com.matheusorestes.dndCharacterSheet;

import com.matheusorestes.dndCharacterSheet.domain.infra.error.ApiExceptionHandler;
import com.matheusorestes.dndCharacterSheet.domain.infra.security.*;
import com.matheusorestes.dndCharacterSheet.domain.user.*;
import com.matheusorestes.dndCharacterSheet.domain.weapon.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AuthenticationController.class, WeaponController.class})
@Import({SecurityConfigurations.class, SecurityProblemHandler.class, ApiExceptionHandler.class})
class ApiContractTest {
    @Autowired MockMvc mvc;
    @MockitoBean RegistrationService registrationService;
    @MockitoBean AuthenticationManager authenticationManager;
    @MockitoBean TokenService tokenService;
    @MockitoBean AuthorizationService authorizationService;
    @MockitoBean WeaponService weaponService;

    @Test
    void acceptsLegacyFieldNamesAndDiscardsClientRole() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"Login":"adventurer","Password":"long-password","Role":"ADMIN"}
                    """))
                .andExpect(status().isCreated()).andExpect(content().string(""));
        verify(registrationService).register(new RegisterDTO("adventurer", "long-password"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{\"Login\":\" \",\"Password\":\"long-password\"}",
        "{\"Login\":\"two words\",\"Password\":\"long-password\"}",
        "{\"Login\":\"adventurer\",\"Password\":\"short\"}",
        "{\"Login\":\"adventurer\",\"Password\":null}"
    })
    void rejectsInvalidRegistrationWithoutCallingService(String body) throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/auth/register"))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0].rejectedValue").doesNotExist());
        verifyNoInteractions(registrationService);
    }

    @Test
    void limitsPasswordsByUtf8BytesWithoutRejectingUnicodeWithinTheLimit() throws Exception {
        String oversized = "é".repeat(37);
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"Login\":\"adventurer\",\"Password\":\"" + oversized + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString(oversized))));
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"Login\":\"adventurer\",\"Password\":\"" + "é".repeat(36) + "\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void returnsBadRequestForMalformedJson() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/auth/login"));
    }

    @Test
    void preservesMethodNotAllowedStatusAndAllowHeader() throws Exception {
        mvc.perform(put("/auth/register").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("hero")))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void returnsUnsupportedMediaTypeForNonJsonRequests() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.TEXT_PLAIN).content("invalid body"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void validatesLoginBeforeAuthentication() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isArray());
        verifyNoInteractions(authenticationManager);
    }

    @Test
    void returnsUnauthorizedForWrongCredentials() throws Exception {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("internal message"));
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"Login\":\"adventurer\",\"Password\":\"long-password\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value("Invalid credentials."));
    }

    @Test
    void returnsUnauthorizedForMissingOrInvalidToken() throws Exception {
        mvc.perform(get("/weapon")).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
        when(tokenService.validateToken("invalid")).thenReturn("");
        mvc.perform(get("/weapon").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void returnsUnauthorizedWhenTokenUserWasDeleted() throws Exception {
        when(tokenService.validateToken("old-token")).thenReturn("deleted-user");
        when(authorizationService.loadUserByUsername("deleted-user"))
                .thenThrow(new UsernameNotFoundException("internal message"));
        mvc.perform(get("/weapon").header("Authorization", "Bearer old-token"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(roles = "USER")
    void forbidsAdminEndpointsForRegularUsers() throws Exception {
        mvc.perform(get("/weapon/all")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(weaponService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void permitsAdminEndpointsForAdmins() throws Exception {
        mvc.perform(get("/weapon/all")).andExpect(status().isOk());
        verify(weaponService).findAll();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"name\":\"Sword\",\"weaponDamage\":[null]}",
        "{\"name\":\"Sword\",\"weaponDamage\":[{\"quantity\":0,\"diceType\":\"D8\",\"damageType\":\"SLASHING\"}]}",
        "{\"name\":\"Sword\",\"weaponDamage\":[]}",
        "{\"name\":\"Sword\",\"properties\":[null],\"weaponDamage\":[{\"quantity\":1,\"diceType\":\"D8\",\"damageType\":\"SLASHING\"}]}"
    })
    @WithMockUser
    void validatesNestedWeaponData(String body) throws Exception {
        mvc.perform(post("/weapon").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isArray());
        verifyNoInteractions(weaponService);
    }

    @Test
    void returnsConflictForConcurrentDuplicateRegistrationWithoutLeakingSql() throws Exception {
        doThrow(new DataIntegrityViolationException("secret SQL details"))
                .when(registrationService).register(any());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"Login\":\"adventurer\",\"Password\":\"long-password\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409))
                .andExpect(content().string(not(containsString("secret SQL details"))));
    }

    @Test
    @WithMockUser
    void preservesNotFoundErrorsFromServices() throws Exception {
        when(weaponService.findAvailableById(eq("missing"), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Weapon not found."));
        mvc.perform(get("/weapon/missing")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Weapon not found."));
    }

    @Test
    void hidesUnexpectedExceptionDetails() throws Exception {
        doThrow(new IllegalStateException("secret internal details")).when(registrationService).register(any());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"Login\":\"adventurer\",\"Password\":\"long-password\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
                .andExpect(content().string(not(containsString("secret internal details"))));
    }
}
