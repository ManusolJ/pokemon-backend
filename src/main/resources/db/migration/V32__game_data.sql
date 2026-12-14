-- =============================================================================
-- V32__game_data.sql
-- Data that differs between games, so a format can follow its game.
--
-- species_game and game_learnset are filled by the PokeAPI import:
--   * Champions availability comes from PokeAPI's "champions" Pokedex.
--   * Learnsets come from the moves PokeAPI lists under the "champions" game, and
--     under "scarlet-violet", "the-teal-mask" and "the-indigo-disk" for SV.
--   * A species is available in SV when one of its forms has an SV learnset.
-- pokemon_move is left as it is and keeps serving Free build teams.
--
-- game_move_change and game_ability_change hold the moves and abilities
-- Champions rebalanced, which PokeAPI doesn't have. They are keyed by PokeAPI
-- name, not id: this migration runs before the first import on a new database,
-- when the move and ability tables are still empty. An empty field means
-- "same as Scarlet/Violet". The rows below were generated once from Pokemon
-- Showdown's Champions data (@pkmn/mods 0.11.2) and are edited by hand from
-- here on. Left out: Clangorous Soul (becomes "never misses", which a number
-- can't express) and Nihil Light (not in the catalog). Champions also caps
-- every move at 20 PP; that rule lives in code, not in these rows.
-- =============================================================================

CREATE TABLE species_game (
    species_id  INTEGER     NOT NULL REFERENCES pokemon_species(id) ON DELETE CASCADE,
    game        VARCHAR(16) NOT NULL CHECK (game IN ('SV', 'CHAMPIONS')),
    PRIMARY KEY (species_id, game)
);

CREATE INDEX idx_species_game_game ON species_game(game);

CREATE TABLE game_learnset (
    game        VARCHAR(16) NOT NULL CHECK (game IN ('SV', 'CHAMPIONS')),
    pokemon_id  INTEGER     NOT NULL REFERENCES pokemon(id) ON DELETE CASCADE,
    move_id     INTEGER     NOT NULL REFERENCES move(id) ON DELETE CASCADE,
    PRIMARY KEY (game, pokemon_id, move_id)
);

CREATE INDEX idx_game_learnset_move ON game_learnset(game, move_id);

CREATE TABLE game_move_change (
    game           VARCHAR(16) NOT NULL CHECK (game IN ('SV', 'CHAMPIONS')),
    move_name      VARCHAR(50) NOT NULL,
    power          INTEGER CHECK (power >= 0),
    accuracy       INTEGER CHECK (accuracy BETWEEN 1 AND 100),
    pp             INTEGER CHECK (pp BETWEEN 1 AND 64),
    effect_chance  INTEGER CHECK (effect_chance BETWEEN 1 AND 100),
    type_name      VARCHAR(20),
    short_effect   TEXT,
    PRIMARY KEY (game, move_name)
);

CREATE TABLE game_ability_change (
    game          VARCHAR(16) NOT NULL CHECK (game IN ('SV', 'CHAMPIONS')),
    ability_name  VARCHAR(50) NOT NULL,
    short_effect  TEXT        NOT NULL,
    PRIMARY KEY (game, ability_name)
);

INSERT INTO game_move_change (game, move_name, power, accuracy, pp, effect_chance, type_name, short_effect) VALUES
    ('CHAMPIONS', 'anchor-shot', 90, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'apple-acid', 90, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'astral-barrage', 110, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'baneful-bunker', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'beak-blast', 120, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'belch', NULL, NULL, NULL, NULL, NULL, 'Fails unless the user has eaten a Berry.'),
    ('CHAMPIONS', 'blood-moon', 130, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'bolt-beak', 80, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'bone-rush', 30, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'covet', NULL, NULL, NULL, NULL, NULL, 'If this attack was successful and the user is not holding an item, it steals the target''s held item. A target with the Sticky Hold Ability does not lose its held item if it has not fainted. The target''s item is not stolen if it is a Mega Stone and either the user or the target is the species that can Mega Evolve with it. Items lost to this move cannot be regained with Recycle or the Harvest Ability.'),
    ('CHAMPIONS', 'crabhammer', NULL, 95, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'dire-claw', NULL, NULL, NULL, 30, NULL, '30% chance to sleep, poison, or paralyze target.'),
    ('CHAMPIONS', 'dragon-hammer', 100, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'fake-out', NULL, NULL, NULL, NULL, NULL, 'Has a 100% chance to make the target flinch. This move cannot be selected unless it is the user''s first turn on the field.'),
    ('CHAMPIONS', 'fire-lash', 90, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'first-impression', 100, NULL, NULL, NULL, NULL, 'This move cannot be selected unless it is the user''s first turn on the field.'),
    ('CHAMPIONS', 'fishious-rend', 80, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'freeze-dry', NULL, NULL, NULL, NULL, NULL, 'Super effective on Water.'),
    ('CHAMPIONS', 'frost-breath', NULL, 100, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'gear-grind', 60, 90, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'grav-apple', 90, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'growth', NULL, NULL, NULL, NULL, 'grass', NULL),
    ('CHAMPIONS', 'hyper-drill', 120, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'infernal-parade', 65, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'iron-head', NULL, NULL, NULL, 20, NULL, '20% chance to make the target flinch.'),
    ('CHAMPIONS', 'kings-shield', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'knock-off', NULL, NULL, NULL, NULL, NULL, 'This move''s power is multiplied by 1.5 if the target is holding an item, and the target loses its held item. A target with the Sticky Hold Ability does not lose its held item if it has not fainted. This move does not increase in power or remove the target''s item if it is a Mega Stone held by the species that can Mega Evolve with it. Items lost to this move cannot be regained with Recycle or the Harvest Ability.'),
    ('CHAMPIONS', 'make-it-rain', NULL, 95, NULL, NULL, NULL, 'Lowers the user''s Sp. Atk by 2. Hits foe(s).'),
    ('CHAMPIONS', 'metal-sound', NULL, 100, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'meteor-assault', 170, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'moonblast', NULL, NULL, NULL, 10, NULL, '10% chance to lower the target''s Sp. Atk by 1.'),
    ('CHAMPIONS', 'mountain-gale', 120, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'night-daze', 90, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'night-slash', NULL, NULL, 20, NULL, NULL, NULL),
    ('CHAMPIONS', 'obstruct', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'order-up', NULL, NULL, NULL, NULL, NULL, 'If an ally Tatsugiri has activated its Commander Ability, this move raises the user''s Attack by 1 stage if the Tatsugiri is Curly Form, Defense by 1 stage if Droopy Form, or Speed by 1 stage if Stretchy Form. The effect does not happen if the Tatsugiri that activated the effect has since fainted.'),
    ('CHAMPIONS', 'protect', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'psyshield-bash', 90, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'purify', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'rage-fist', NULL, NULL, NULL, NULL, NULL, '+50 BP/hit on user. Max 6 hits. Resets on switch-out.'),
    ('CHAMPIONS', 'revelation-dance', 100, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'rock-slide', NULL, 95, NULL, 20, NULL, '20% chance to make the foe(s) flinch.'),
    ('CHAMPIONS', 'salt-cure', NULL, NULL, NULL, NULL, NULL, 'Deals 1/16 max HP each turn; 1/8 on Steel, Water.'),
    ('CHAMPIONS', 'sandstorm', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'screech', NULL, 100, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'shell-trap', NULL, NULL, 10, NULL, NULL, NULL),
    ('CHAMPIONS', 'slash', 80, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'snap-trap', NULL, NULL, NULL, NULL, 'steel', NULL),
    ('CHAMPIONS', 'snipe-shot', 85, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'snowscape', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'spiky-shield', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'spin-out', NULL, NULL, 10, NULL, NULL, NULL),
    ('CHAMPIONS', 'spirit-shackle', 90, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'steel-wing', NULL, 100, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'strength-sap', NULL, NULL, 5, NULL, NULL, NULL),
    ('CHAMPIONS', 'stuff-cheeks', NULL, NULL, NULL, NULL, NULL, 'Fails unless a Berry is held. User eats Berry, Def +2.'),
    ('CHAMPIONS', 'switcheroo', NULL, NULL, NULL, NULL, NULL, 'The user swaps its held item with the target''s held item. Fails if both the user and the target have no held item, or if the user is trying to give or take a Mega Stone to or from the species that can Mega Evolve with it. The target is immune to this move if it has the Sticky Hold Ability.'),
    ('CHAMPIONS', 'syrup-bomb', NULL, 90, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'thief', NULL, NULL, NULL, NULL, NULL, 'If this attack was successful and the user is not holding an item, it steals the target''s held item. A target with the Sticky Hold Ability does not lose its held item if it has not fainted. The target''s item is not stolen if it is a Mega Stone and either the user or the target is the species that can Mega Evolve with it. Items lost to this move cannot be regained with Recycle or the Harvest Ability.'),
    ('CHAMPIONS', 'toxic-thread', NULL, NULL, NULL, NULL, NULL, 'Lowers the target''s Speed by 2 and poisons it.'),
    ('CHAMPIONS', 'trick', NULL, NULL, NULL, NULL, NULL, 'The user swaps its held item with the target''s held item. Fails if both the user and the target have no held item, or if the user is trying to give or take a Mega Stone to or from the species that can Mega Evolve with it. The target is immune to this move if it has the Sticky Hold Ability.'),
    ('CHAMPIONS', 'triple-dive', 35, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'trop-kick', 85, NULL, NULL, NULL, NULL, NULL),
    ('CHAMPIONS', 'wish', NULL, NULL, 5, NULL, NULL, NULL);

INSERT INTO game_ability_change (game, ability_name, short_effect) VALUES
    ('CHAMPIONS', 'commander', 'If this Pokemon is a Tatsugiri and a Dondozo is an active ally, this Pokemon goes into the Dondozo''s mouth. The Dondozo has its Attack, Special Attack, Speed, Defense, and Special Defense raised by 2 stages. During the effect, the Dondozo cannot be switched out, this Pokemon cannot select an action, and attacks targeted at this Pokemon will be redirected to the Dondozo, but it will still take indirect damage. If this Pokemon faints during the effect, a Pokemon can be switched in as a replacement but the Dondozo remains unable to be switched out. If the Dondozo faints during the effect, this Pokemon regains the ability to select an action.'),
    ('CHAMPIONS', 'healer', '50% chance this Pokemon''s ally has its status cured at the end of each turn.'),
    ('CHAMPIONS', 'stalwart', 'This Pokemon''s moves ignore substitutes and cannot be redirected by any effect.'),
    ('CHAMPIONS', 'toxic-boost', 'While this Pokemon is poisoned, its physical attacks have 2× power.'),
    ('CHAMPIONS', 'unseen-fist', 'This Pokemon''s contact moves ignore a target''s protection and deal 1/4 the usual damage.');
