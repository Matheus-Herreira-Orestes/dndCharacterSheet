package com.matheusorestes.dndCharacterSheet.domain.weapon;

import java.util.List;

import com.matheusorestes.dndCharacterSheet.domain.dice.DiceTermDTO;
import com.matheusorestes.dndCharacterSheet.domain.rules.WeaponProficiency;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * CreateWeaponDTO
 */
public record CreateWeaponDTO(
    @NotBlank @Size(max = 255) String name,
    boolean isPublic,
    @Size(max = 255) String weight,
    @Size(max = 255) String cost,
    List<@NotNull WeaponProperty> properties,
    List<@NotNull WeaponProficiency> proficiencies,
    @NotNull @Size(min = 1) List<@NotNull @Valid DiceTermDTO> weaponDamage
) {}
