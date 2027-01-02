/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.space.features;

import de.datenente.cyberente.features.Switch;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** What a server admin can switch on and off, in {@code config.json} or with {@code /space features}. */
public enum Feature implements Switch<Feature> {
    /** All vehicles; which kinds there are is up to the next ones. */
    VEHICLE("feature.vehicles", null),
    CARS("feature.cars", VEHICLE),
    /** The car with weapons; it is bought and driven as long as this and the cars are on. */
    ARMORED_CAR("feature.armored-car", CARS),
    /** The battle car as an own entity for Bedrock players; needs the Geyser extension, else nothing changes. */
    BEDROCK_CARS("feature.bedrock-cars", CARS),
    BOATS("feature.boats", VEHICLE),
    /** Races against others and the clock, in a world of their own. */
    RACES("feature.car-races", CARS),
    UFO("feature.ufo", VEHICLE),
    /** Scout, rescue ship, freighter and fighter. */
    SHIPS("feature.ships", VEHICLE),
    /** They fly in every world, but not from one to another. */
    PLANES("feature.planes", VEHICLE),
    /** Rescue ship and freighter pull in players and animals from below like the UFO. */
    TRACTOR_BEAM("feature.tractor-beam", VEHICLE),
    /** The second weapon of the fighter and the armoured car; everybody can be hit, see {@code HitRules}. */
    ROCKETS("feature.armed-vehicles", VEHICLE),
    MOON("feature.moon", null),
    /** New stations; a finished one stays in the world. */
    STATION("feature.station", MOON),
    /** Where the protected zones of stations and landing pads end: a line on the ground and a message on the way in and out. */
    ZONE_BORDER("feature.zone-wall", null),
    /** On moon and Mars only rooms with an air generator have air; finished stations get one. */
    AIR_GENERATOR("feature.air-generator", null),
    /** Wings for the main stations, side bases and broken bases on moon and Mars; what is built stays. */
    BASES("feature.larger-bases", null),
    /** Nobody but monsters is hurt in the protected zones on moon and Mars. */
    SAFE_ZONES("feature.safe-zones", null),
    /** Protected zones on moon and Mars: guards shoot the monsters, and no new ones appear. */
    GUARDS("feature.guards", null),
    COWS("feature.cows", MOON),
    METEOROIDS("feature.meteoroids", MOON),
    /** Meteoroids fall more often and hit harder, now and then as an announced shower. */
    METEOR_SHOWERS("feature.meteor-showers", METEOROIDS),
    /** The usual monsters only on the night side of the moon, few at a time, and rarely a small squad of raiders far out. */
    MOON_MONSTERS("feature.night-side-monsters", MOON),
    LASERS("feature.lasers", MOON),
    /** The leader in the station and the missions; crystals can always be mined. */
    MISSIONS("feature.mission", MOON),
    /** Heavy objects and the laser that moves them; for now only missions have something to carry. */
    GRAVITY_LASER("feature.gravity-laser", MISSIONS),
    /** The laser gun; and the gravity laser, if it is on, also takes monsters. */
    GUNS("feature.weapons", null),
    /** Energy blade, energy shield, space ration and med kit; while it is off shop and missions have the normal things. */
    COMBAT_GEAR("feature.combat-gear", null),
    /** Drill and mining laser; while it is off they mine nothing. */
    MINING_TOOLS("feature.mining-tools", null),
    MARS("feature.mars", null),
    /** Raiders and other hostile mobs outside of the protected zones. */
    MARS_MONSTERS("feature.mars-monsters", MARS),
    /** The peaceful animals of Mars; those that are there stay. */
    MARS_ANIMALS("feature.mars-animals", MARS),
    /** The world {@code earth} with its station; it is made once and stays. The old main world has nothing to do with it. */
    EARTH("feature.earth", null),
    /** The town of the ducks near the station of the earth; it is built once and stays. */
    DUCK_TOWN("feature.duck-town", EARTH),
    /** The world {@code nether}; only a portal on the new earth leads there. */
    NETHER("feature.nether", EARTH),
    /** The world {@code end}. */
    END("feature.end", null),
    /** The world {@code verdania} with its station, its leader and its own raw material; it is made once and stays. */
    VERDANIA("feature.verdania", null),
    /** The peaceful animals of Verdania; those that are there stay. Missions bring their own. */
    VERDANIA_ANIMALS("feature.verdania-animals", VERDANIA),
    /** New worlds with the Space Station, in the code still the lobby, and the protection of the existing ones. */
    SPACE_STATION("feature.space-station", null),
    /** The station takes the place of the main world: joins, deaths and {@code /spawn} lead there. */
    SPACE_STATION_HOME("feature.space-station-home", SPACE_STATION),
    /** The leaders show new players the station; who has played before finds it with {@code /tutorial}. */
    TUTORIAL("feature.tutorial", SPACE_STATION),
    /** The minigame on floating islands with Lucky Blocks; what keeps its items there holds also while it is off. */
    LUCKY_ISLANDS("feature.lucky-block", null),
    /** Rounds with a stake in the games that have them, see {@code rounds}. */
    ROUNDS("feature.rounds", null),
    /** Crafting space suits; finished ones keep their effect. */
    SUIT("feature.suit", null),
    /** Suits of other armor, modules for them and the suit bench. What is built in stays in the suits while it is off. */
    SUIT_MODULES("feature.suit-modules", SUIT),
    /**
     * Suits of six materials with another look and a color, which get better at the bench. What is built in or paid stays in
     * the suits while it is off.
     */
    COMBAT_SUIT("feature.combat-suit", SUIT_MODULES),
    /** Levels for weapons, mining tools, gravity laser and tractor beams at the suit bench; bought ones stay saved while it is off. */
    UPGRADES("feature.value-upgrades", SUIT_MODULES),
    /** Weapons, mining tools and jetpack have a battery and wear; both stay saved in them while it is off. The bench repairs. */
    BATTERY("feature.battery", SUIT_MODULES),
    /** Planting chickens on farmland. */
    CHICKEN("feature.chicken", null),
    CHICKEN_REWARD("feature.chicken-reward", CHICKEN),
    /** Worlds with random recipes. */
    RECIPES("feature.random-recipes", null),
    /** Crafting breads and cola; those that are there stay. */
    SNACKS("feature.snacks", null),
    /** {@code /flag} and the flags in the world; while they are off the placed ones are hidden. */
    FLAGS("feature.flags", null),
    /** Every world has a wind that slowly changes its direction; flags on free-standing masts turn with it. */
    FLAG_WIND("feature.flag-wind", FLAGS),
    /** Iris sells flags in the main station; needs the money of Core. */
    FLAG_SHOP("feature.flag-shop-station", FLAGS),
    /** {@code /worlds}; CyberEnte loads the worlds in any case. */
    WORLDS("feature.worlds", null),
    /** The sidebar with server, world, coordinates and money. */
    SCOREBOARD("feature.scoreboard", null),
    /** What the sidebar shows to everybody who has not chosen for himself. */
    SIDEBAR_SERVER("feature.sidebar-server", SCOREBOARD),
    SIDEBAR_WORLD("feature.sidebar-world", SCOREBOARD),
    SIDEBAR_MONEY("feature.sidebar-money", SCOREBOARD),
    SIDEBAR_MISSION("feature.sidebar-mission", SCOREBOARD),
    /** Every line says what it is; else only the values are there. */
    SIDEBAR_NAMES("feature.sidebar-names", SCOREBOARD),
    /** {@code /shop} and the shopkeeper in the stations. */
    SHOP("feature.shop", null),
    /** Vega buys what players bring her, up to a limit a day. */
    SELLING("feature.selling", SHOP),
    /** Every station has its own goods, and they are only sold there. */
    STATION_SHOPS("feature.station-shops", SHOP),
    /** The leaders tell where to buy the tools for a mission instead of lending them. */
    OWN_GEAR("feature.own-gear", SHOP),
    /** The chests of the stations open a storage of their own for every player. */
    STORAGE("feature.storage", null),
    /** The trapped chests of the stations are one for all players. */
    STATION_CHEST("feature.station-chest", STORAGE),
    /** Players sell items to each other; what is sold or comes back lands in the storage of a station. */
    AUCTION("feature.auction", STORAGE),
    /** Loading crates that others bring to a station with a freighter, for money. */
    PICKUP_ORDERS("feature.pickup-orders", STORAGE),
    /** Boxes with a content of their own that ships carry, instead of loading crates and loose items in the hold. */
    CARGO_BOXES("feature.cargo-boxes", STORAGE),
    /** A warp to every world, by its name. */
    WORLD_WARPS("feature.world-warps", null),
    /** In creative mode what the server sells costs no coins, see {@link CreativeFree}. */
    FREE_COINS("feature.free-coins", null),
    /** In creative mode building, upgrading and repairing needs no material. */
    FREE_ITEMS("feature.free-items", null),
    /** In creative mode a mission that wants items goes on without them. */
    FREE_MISSIONS("feature.free-missions", null),
    /** In every main station and in the space station stands one. */
    TRASH_CANS("feature.trash-cans", null),
    /** An item players put up, with a text of their own. */
    FLOATING_TEXT("feature.floating-text", null);

    private final String id;

    private final String messageKey;

    /** Without this feature the other one does nothing, whatever its own switch says. */
    private final @Nullable Feature parent;

    Feature(String messageKey, @Nullable Feature parent) {
        this.id = camelCase(name());
        this.messageKey = messageKey;
        this.parent = parent;
    }

    /** The name in commands and logs, for example {@code armoredCar}; its place in the file is in {@link ConfigLayout}. */
    @Override
    public String id() {
        return this.id;
    }

    static String camelCase(String constant) {
        StringBuilder id = new StringBuilder();
        for (String word : constant.toLowerCase(Locale.ROOT).split("_")) {
            id.append(id.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1));
        }
        return id.toString();
    }

    @Override
    public String messageKey() {
        return this.messageKey;
    }

    /** In the window of the switches; the name of the economy is in the core. */
    @Override
    public Optional<String> groupKey() {
        return Optional.of(
                switch (this) {
                    case VEHICLE,
                            CARS,
                            ARMORED_CAR,
                            BEDROCK_CARS,
                            BOATS,
                            RACES,
                            UFO,
                            SHIPS,
                            PLANES,
                            TRACTOR_BEAM,
                            ROCKETS -> "features.group.vehicles";
                    case MOON,
                            MARS,
                            EARTH,
                            DUCK_TOWN,
                            NETHER,
                            END,
                            VERDANIA,
                            VERDANIA_ANIMALS,
                            STATION,
                            ZONE_BORDER,
                            AIR_GENERATOR,
                            BASES,
                            SAFE_ZONES,
                            GUARDS,
                            COWS,
                            METEOROIDS,
                            METEOR_SHOWERS,
                            MOON_MONSTERS,
                            MARS_MONSTERS,
                            MARS_ANIMALS,
                            LASERS -> "features.group.planets";
                    case MISSIONS, GRAVITY_LASER, GUNS, COMBAT_GEAR, PICKUP_ORDERS, CARGO_BOXES ->
                        "features.group.missions";
                    case SUIT,
                            SUIT_MODULES,
                            COMBAT_SUIT,
                            UPGRADES,
                            BATTERY,
                            MINING_TOOLS,
                            CHICKEN,
                            CHICKEN_REWARD,
                            RECIPES,
                            SNACKS,
                            FLOATING_TEXT,
                            FLAGS,
                            FLAG_WIND -> "features.group.items";
                    case FLAG_SHOP,
                            SHOP,
                            SELLING,
                            STATION_SHOPS,
                            OWN_GEAR,
                            STORAGE,
                            STATION_CHEST,
                            AUCTION,
                            FREE_COINS,
                            FREE_ITEMS,
                            FREE_MISSIONS -> "features.group.economy";
                    case TRASH_CANS,
                            SPACE_STATION,
                            SPACE_STATION_HOME,
                            TUTORIAL,
                            LUCKY_ISLANDS,
                            ROUNDS,
                            WORLDS,
                            WORLD_WARPS,
                            SCOREBOARD,
                            SIDEBAR_SERVER,
                            SIDEBAR_WORLD,
                            SIDEBAR_MONEY,
                            SIDEBAR_MISSION,
                            SIDEBAR_NAMES -> "features.group.worlds-and-station";
                });
    }

    /** Whether it is on in a file that does not know it yet: the sidebar had all its lines before they had a switch. */
    boolean isOnIfMissing() {
        return this.parent == SCOREBOARD;
    }

    @Override
    public Optional<Feature> parent() {
        return Optional.ofNullable(this.parent);
    }
}
