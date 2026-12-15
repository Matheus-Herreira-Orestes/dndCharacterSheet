package com.matheusorestes.dndCharacterSheet.domain.infra.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.matheusorestes.dndCharacterSheet.domain.user.User;
import com.matheusorestes.dndCharacterSheet.domain.user.UserRole;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class TokenServiceTest {
    private static final String SECRET = "test-only-signing-secret";
    private final TokenService service = new TokenService(SECRET);

    @Test
    void createsSignedTokensWithTwoHoursOfValidity() {
        Instant before = Instant.now();
        String token = service.generateToken(new User("hero", "encoded-password", UserRole.USER));
        var decoded = JWT.require(Algorithm.HMAC256(SECRET)).withIssuer("dnd_api").build().verify(token);
        assertThat(decoded.getSubject()).isEqualTo("hero");
        assertThat(service.validateToken(token)).isEqualTo("hero");
        assertThat(decoded.getExpiresAtAsInstant()).isBetween(
                before.plus(2, ChronoUnit.HOURS).minusSeconds(1), Instant.now().plus(2, ChronoUnit.HOURS));
    }

    @Test
    void rejectsExpiredTokens() {
        String token = JWT.create().withIssuer("dnd_api").withSubject("hero")
                .withExpiresAt(Instant.now().minusSeconds(60)).sign(Algorithm.HMAC256(SECRET));
        assertThat(service.validateToken(token)).isEmpty();
    }

    @Test
    void rejectsTokensWithWrongSignatureOrIssuerAndMalformedTokens() {
        assertThat(service.validateToken("not-a-jwt")).isEmpty();
        assertThat(service.validateToken(JWT.create().withIssuer("dnd_api").withSubject("hero")
                .sign(Algorithm.HMAC256("another-secret")))).isEmpty();
        assertThat(service.validateToken(JWT.create().withIssuer("another-api").withSubject("hero")
                .sign(Algorithm.HMAC256(SECRET)))).isEmpty();
    }

    @Test
    void refusesBlankSigningSecrets() {
        assertThatThrownBy(() -> new TokenService(" ")).isInstanceOf(IllegalArgumentException.class);
    }
}
