package com.matheusorestes.dndCharacterSheet.domain.user;

import com.matheusorestes.dndCharacterSheet.domain.infra.validation.Utf8Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthenticationDTO(
    @NotBlank @Size(max = 255) String Login,
    @NotBlank @Utf8Size(max = 72) String Password
) {}
