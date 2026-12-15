package com.matheusorestes.dndCharacterSheet.domain.user;

import com.matheusorestes.dndCharacterSheet.domain.infra.validation.Utf8Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterDTO(
    @NotBlank @Size(max = 100)
    @Pattern(regexp = "\\S+", message = "must not contain whitespace") String Login,
    @NotBlank @Size(min = 8, message = "must contain at least 8 characters") @Utf8Size(max = 72) String Password
) {}
