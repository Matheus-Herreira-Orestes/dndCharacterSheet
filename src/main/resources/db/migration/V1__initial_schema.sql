-- Initial schema matching the existing JPA mappings.
-- For an existing database, review the documented baseline procedure first.

create table armor (
    armor_class integer not null,
    ispublic boolean not null,
    max_bonus integer not null,
    stealth_disadvantage boolean not null,
    strength_requirement integer not null,
    armor_type varchar(255) check (armor_type in ('LIGHT','MEDIUM','HEAVY','SHIELD')),
    cost varchar(255),
    id varchar(255) not null,
    modifier varchar(255) check (modifier in ('STRENGTH','DEXTERITY','CONSTITUTION','INTELLIGENCE','WISDOM','CHARISMA')),
    weight varchar(255),
    primary key (id)
);

create table character (
    armor_class integer not null,
    copper_pieces float(53) not null,
    current_hit_points integer not null,
    electrum_pieces float(53) not null,
    gold_pieces float(53) not null,
    hit_points integer not null,
    initiative integer not null,
    level integer not null,
    platinum_pieces float(53) not null,
    profeciency_bonus integer not null,
    silver_pieces float(53) not null,
    speed integer not null,
    spell_attack_bonus integer not null,
    spell_savedc integer not null,
    temporary_hit_points integer not null,
    character_photo_key varchar(512),
    alignment varchar(255),
    background varchar(255),
    backstory varchar(255),
    bonds varchar(255),
    character_class varchar(255),
    created_by_user_id varchar(255),
    flaws varchar(255),
    id varchar(255) not null,
    ideals varchar(255),
    key_ability varchar(255) check (key_ability in ('STRENGTH','DEXTERITY','CONSTITUTION','INTELLIGENCE','WISDOM','CHARISMA')),
    name varchar(255),
    personality_traits varchar(255),
    race varchar(255),
    primary key (id)
);

create table character_ability_scores (
    score integer not null,
    ability varchar(255) not null check (ability in ('STRENGTH','DEXTERITY','CONSTITUTION','INTELLIGENCE','WISDOM','CHARISMA')),
    character_id varchar(255) not null,
    primary key (ability, character_id)
);

create table character_allies_and_enemies (
    character_id varchar(255) not null,
    description varchar(255) not null,
    name varchar(255) not null,
    primary key (character_id, name)
);

create table character_class (
    ispublic boolean not null,
    quantity integer,
    created_by_user_id varchar(255),
    damage_type varchar(255) check (damage_type in ('ACID','BLUDGEONING','COLD','FIRE','FORCE','LIGHTNING','NECROTIC','PIERCING','POISON','PSYCHIC','RADIANT','SLASHING','THUNDER')),
    dice_type varchar(255) check (dice_type in ('D4','D6','D8','D10','D12','D20','D100')),
    external_index varchar(255) unique,
    hit_points_at_first_level varchar(255),
    hit_points_at_higher_levels varchar(255),
    id varchar(255) not null,
    name varchar(255) not null,
    source varchar(255) not null check (source in ('OFFICIAL','HOMEBREW')),
    spellcasting_ability varchar(255),
    primary key (id)
);

create table character_death_saves (
    death_saves boolean,
    character_id varchar(255) not null
);

create table character_equipment (
    character_id varchar(255) not null,
    equipment_item varchar(255) not null
);

create table character_features_and_traits (
    character_id varchar(255) not null,
    feature_description varchar(255) not null,
    feature_name varchar(255) not null,
    primary key (character_id, feature_name)
);

create table character_hit_dice (
    available integer not null,
    maximum integer not null,
    character_id varchar(255) not null,
    dice_type varchar(255) not null check (dice_type in ('D4','D6','D8','D10','D12','D20','D100'))
);

create table character_languages (
    character_id varchar(255) not null,
    language varchar(255) not null
);

create table character_other_proficiencies (
    character_id varchar(255) not null,
    proficiency varchar(255) not null
);

create table character_other_traits_and_abilities (
    character_id varchar(255) not null,
    trait_description varchar(255) not null,
    trait_name varchar(255) not null,
    primary key (character_id, trait_name)
);

create table character_saving_throw_proficiencies (
    ability varchar(255) not null check (ability in ('STRENGTH','DEXTERITY','CONSTITUTION','INTELLIGENCE','WISDOM','CHARISMA')),
    character_id varchar(255) not null,
    primary key (ability, character_id)
);

create table character_skill_proficiencies (
    character_id varchar(255) not null,
    skill varchar(255) not null check (skill in ('ACROBATICS','ANIMAL_HANDLING','ARCANA','ATHLETICS','DECEPTION','HISTORY','INSIGHT','INTIMIDATION','INVESTIGATION','MEDICINE','NATURE','PERCEPTION','PERFORMANCE','PERSUASION','RELIGION','SLEIGHT_OF_HAND','STEALTH','SURVIVAL')),
    primary key (character_id, skill)
);

create table character_treasure (
    character_id varchar(255) not null,
    treasure_item varchar(255) not null
);

create table character_weapon (
    equipped boolean not null,
    quantity integer not null,
    character_id varchar(255) not null,
    id varchar(255) not null,
    weapon_id varchar(255) not null,
    primary key (id)
);

create table class_armor_proficiencies (
    armor_proficiency varchar(255) not null check (armor_proficiency in ('LIGHT_ARMOR','MEDIUM_ARMOR','HEAVY_ARMOR','SHIELDS')),
    class_id varchar(255) not null
);

create table class_level (
    level integer not null,
    proficiency_bonus integer not null,
    character_class_id varchar(255) not null,
    id varchar(255) not null,
    primary key (id),
    constraint uk_class_level unique (character_class_id, level)
);

create table class_level_feature (
    feature_order integer not null,
    class_level_id varchar(255) not null,
    feature_name varchar(255) not null,
    primary key (feature_order, class_level_id)
);

create table class_level_stat_definition (
    display_order integer not null,
    character_class_id varchar(255) not null,
    data_type varchar(255) not null check (data_type in ('INTEGER','TEXT','BOOLEAN','JSON')),
    display_name varchar(255) not null,
    id varchar(255) not null,
    stat_key varchar(255) not null,
    primary key (id),
    constraint uk_class_level_stat_key unique (character_class_id, stat_key)
);

create table class_level_stat_value (
    class_level_id varchar(255) not null,
    id varchar(255) not null,
    stat_definition_id varchar(255) not null,
    stat_value TEXT not null,
    primary key (id),
    constraint uk_level_stat unique (class_level_id, stat_definition_id)
);

create table class_saving_throw_proficiencies (
    saving_throw_proficiency smallint check (saving_throw_proficiency between 0 and 5),
    class_id varchar(255) not null
);

create table class_skill_proficiencies (
    skill_proficiency smallint check (skill_proficiency between 0 and 17),
    class_id varchar(255) not null
);

create table class_starting_equipment (
    class_id varchar(255) not null,
    starting_equipment varchar(255)
);

create table class_tool_proficiencies (
    class_id varchar(255) not null,
    tool_proficiency varchar(255) not null check (tool_proficiency in ('ALCHEMISTS_SUPPLIES','BREWERS_SUPPLIES','CALLIGRAPHERS_SUPPLIES','CARPENTERS_TOOLS','CARTOGRAPHERS_TOOLS','COBBLERS_TOOLS','COOKS_UTENSILS','DISGUISE_KIT','FORGERY_KIT','GAMING_SET','GLASSBLOWERS_TOOLS','HERBALISM_KIT','JEWELERS_TOOLS','LAND_VEHICLES','LEATHERWORKERS_TOOLS','MASONS_TOOLS','MUSICAL_INSTRUMENT','NAVIGATORS_TOOLS','PAINTERS_SUPPLIES','POISONERS_KIT','POTTERS_TOOLS','SMITHS_TOOLS','THIEVES_TOOLS','TINKERS_TOOLS','WEAVERS_TOOLS','WOODCARVERS_TOOLS','WATER_VEHICLES'))
);

create table class_weapon_proficiencies (
    class_id varchar(255) not null,
    weapon_proficiency varchar(255) not null check (weapon_proficiency in ('SIMPLE_WEAPONS','MARTIAL_WEAPONS','AMMUNITION'))
);

create table other_notes (
    character_id varchar(255) not null,
    note varchar(255) not null
);

create table spell (
    concentration boolean not null,
    ispublic boolean not null,
    level integer not null,
    ritual boolean not null,
    casting_time varchar(255),
    created_by_user_id varchar(255),
    description TEXT,
    duration varchar(255),
    external_index varchar(255) unique,
    id varchar(255) not null,
    magic_school varchar(255) check (magic_school in ('ABJURATION','CONJURATION','DIVINATION','ENCHANTMENT','EVOCATION','ILLUSION','NECROMANCY','TRANSMUTATION')),
    material varchar(255),
    name varchar(255) not null,
    source varchar(255) not null check (source in ('OFFICIAL','HOMEBREW')),
    spell_range varchar(255),
    primary key (id)
);

create table spell_components (
    component varchar(255),
    spell_id varchar(255) not null
);

create table spell_damage (
    quantity integer,
    damage_type varchar(255) check (damage_type in ('ACID','BLUDGEONING','COLD','FIRE','FORCE','LIGHTNING','NECROTIC','PIERCING','POISON','PSYCHIC','RADIANT','SLASHING','THUNDER')),
    dice_type varchar(255) check (dice_type in ('D4','D6','D8','D10','D12','D20','D100')),
    spell_id varchar(255) not null
);

create table subclass (
    ispublic boolean not null,
    character_class_id varchar(255) not null,
    created_by_user_id varchar(255),
    description TEXT,
    external_index varchar(255) unique,
    flavor varchar(255),
    id varchar(255) not null,
    name varchar(255) not null,
    source varchar(255) not null check (source in ('OFFICIAL','HOMEBREW')),
    primary key (id)
);

create table users (
    id varchar(255) not null,
    login varchar(255) not null,
    password varchar(255),
    role varchar(255) check (role in ('ADMIN','USER')),
    primary key (id),
    constraint uk_users_login unique (login)
);

create table weapon (
    ispublic boolean not null,
    cost varchar(255),
    created_by_user_id varchar(255),
    external_index varchar(255) unique,
    id varchar(255) not null,
    name varchar(255) not null,
    source varchar(255) not null check (source in ('OFFICIAL','HOMEBREW')),
    weight varchar(255),
    primary key (id)
);

create table weapon_damage (
    quantity integer,
    damage_type varchar(255) check (damage_type in ('ACID','BLUDGEONING','COLD','FIRE','FORCE','LIGHTNING','NECROTIC','PIERCING','POISON','PSYCHIC','RADIANT','SLASHING','THUNDER')),
    dice_type varchar(255) check (dice_type in ('D4','D6','D8','D10','D12','D20','D100')),
    weapon_id varchar(255) not null
);

create table weapon_proficiencies (
    weapon_id varchar(255) not null,
    weapon_proficiency varchar(255) not null check (weapon_proficiency in ('SIMPLE_WEAPONS','MARTIAL_WEAPONS','AMMUNITION'))
);

create table weapon_properties (
    weapon_id varchar(255) not null,
    weapon_property varchar(255) not null check (weapon_property in ('AMMUNITION','FINESSE','HEAVY','LIGHT','LOADING','RANGE','REACH','SPECIAL','THROWN','TWO_HANDED','VERSATILE'))
);

alter table character 
   add constraint fk_character_created_by_user_id 
   foreign key (created_by_user_id) 
   references users;

alter table character_ability_scores 
   add constraint fk_character_ability_scores_character_id 
   foreign key (character_id) 
   references character;

alter table character_allies_and_enemies 
   add constraint fk_character_allies_and_enemies_character_id 
   foreign key (character_id) 
   references character;

alter table character_class 
   add constraint fk_character_class_created_by_user_id 
   foreign key (created_by_user_id) 
   references users;

alter table character_death_saves 
   add constraint fk_character_death_saves_character_id 
   foreign key (character_id) 
   references character;

alter table character_equipment 
   add constraint fk_character_equipment_character_id 
   foreign key (character_id) 
   references character;

alter table character_features_and_traits 
   add constraint fk_character_features_and_traits_character_id 
   foreign key (character_id) 
   references character;

alter table character_hit_dice 
   add constraint fk_character_hit_dice_character_id 
   foreign key (character_id) 
   references character;

alter table character_languages 
   add constraint fk_character_languages_character_id 
   foreign key (character_id) 
   references character;

alter table character_other_proficiencies 
   add constraint fk_character_other_proficiencies_character_id 
   foreign key (character_id) 
   references character;

alter table character_other_traits_and_abilities 
   add constraint fk_character_other_traits_and_abilities_character_id 
   foreign key (character_id) 
   references character;

alter table character_saving_throw_proficiencies 
   add constraint fk_character_saving_throw_proficiencies_character_id 
   foreign key (character_id) 
   references character;

alter table character_skill_proficiencies 
   add constraint fk_character_skill_proficiencies_character_id 
   foreign key (character_id) 
   references character;

alter table character_treasure 
   add constraint fk_character_treasure_character_id 
   foreign key (character_id) 
   references character;

alter table character_weapon 
   add constraint fk_character_weapon_character_id 
   foreign key (character_id) 
   references character;

alter table character_weapon 
   add constraint fk_character_weapon_weapon_id 
   foreign key (weapon_id) 
   references weapon;

alter table class_armor_proficiencies 
   add constraint fk_class_armor_proficiencies_class_id 
   foreign key (class_id) 
   references character_class;

alter table class_level 
   add constraint fk_class_level_character_class_id 
   foreign key (character_class_id) 
   references character_class;

alter table class_level_feature 
   add constraint fk_class_level_feature_class_level_id 
   foreign key (class_level_id) 
   references class_level;

alter table class_level_stat_definition 
   add constraint fk_class_level_stat_definition_character_class_id 
   foreign key (character_class_id) 
   references character_class;

alter table class_level_stat_value 
   add constraint fk_class_level_stat_value_class_level_id 
   foreign key (class_level_id) 
   references class_level;

alter table class_level_stat_value 
   add constraint fk_class_level_stat_value_stat_definition_id 
   foreign key (stat_definition_id) 
   references class_level_stat_definition;

alter table class_saving_throw_proficiencies 
   add constraint fk_class_saving_throw_proficiencies_class_id 
   foreign key (class_id) 
   references character_class;

alter table class_skill_proficiencies 
   add constraint fk_class_skill_proficiencies_class_id 
   foreign key (class_id) 
   references character_class;

alter table class_starting_equipment 
   add constraint fk_class_starting_equipment_class_id 
   foreign key (class_id) 
   references character_class;

alter table class_tool_proficiencies 
   add constraint fk_class_tool_proficiencies_class_id 
   foreign key (class_id) 
   references character_class;

alter table class_weapon_proficiencies 
   add constraint fk_class_weapon_proficiencies_class_id 
   foreign key (class_id) 
   references character_class;

alter table other_notes 
   add constraint fk_other_notes_character_id 
   foreign key (character_id) 
   references character;

alter table spell 
   add constraint fk_spell_created_by_user_id 
   foreign key (created_by_user_id) 
   references users;

alter table spell_components 
   add constraint fk_spell_components_spell_id 
   foreign key (spell_id) 
   references spell;

alter table spell_damage 
   add constraint fk_spell_damage_spell_id 
   foreign key (spell_id) 
   references spell;

alter table subclass 
   add constraint fk_subclass_character_class_id 
   foreign key (character_class_id) 
   references character_class;

alter table subclass 
   add constraint fk_subclass_created_by_user_id 
   foreign key (created_by_user_id) 
   references users;

alter table weapon 
   add constraint fk_weapon_created_by_user_id 
   foreign key (created_by_user_id) 
   references users;

alter table weapon_damage 
   add constraint fk_weapon_damage_weapon_id 
   foreign key (weapon_id) 
   references weapon;

alter table weapon_proficiencies 
   add constraint fk_weapon_proficiencies_weapon_id 
   foreign key (weapon_id) 
   references weapon;

alter table weapon_properties 
   add constraint fk_weapon_properties_weapon_id 
   foreign key (weapon_id) 
   references weapon;
