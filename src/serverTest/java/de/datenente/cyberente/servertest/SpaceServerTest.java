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
package de.datenente.cyberente.servertest;

import com.destroystokyo.paper.entity.ai.GoalKey;
import de.datenente.cyberente.CyberEnte;
import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.items.ExtraItems;
import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.places.MainSpawn;
import de.datenente.cyberente.places.SafePlace;
import de.datenente.cyberente.scheduler.PaperFoliaTaskScheduler;
import de.datenente.cyberente.space.CyberEnteSpace;
import de.datenente.cyberente.space.features.Feature;
import de.datenente.cyberente.space.lobby.LobbyGenerator;
import de.datenente.cyberente.space.missions.gear.Gear;
import de.datenente.cyberente.space.missions.gear.GearSweep;
import de.datenente.cyberente.space.missions.site.Site;
import de.datenente.cyberente.space.missions.site.SiteBlocks;
import de.datenente.cyberente.space.ores.OreItem;
import de.datenente.cyberente.space.ores.PlanetOre;
import de.datenente.cyberente.space.race.world.RaceGenerator;
import de.datenente.cyberente.space.suit.SuitConfig;
import de.datenente.cyberente.space.suit.SuitItems;
import de.datenente.cyberente.warps.Warps;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BundleContents;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemContainerContents;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Sign;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Marker;
import org.bukkit.entity.Pig;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

/** Space with CyberEnte and the core, as after its automatic installation: everything is off. */
public final class SpaceServerTest extends ServerTestPlugin {

    /** East and south of a station: further away than its pad and its wings, not yet at a side base. */
    private static final int SITES_DISTANCE = 176;

    /** Ticks in a second. */
    private static final float USUAL_RATE = 20;

    private static final float BUILDING_RATE = 200;

    private static final String WORLD = "zwei";
    private static final String LOBBY = "lobby";
    private static final String NEW_LOBBY = "lobby_new";
    private static final String BUILT_LOBBY = "lobby_built";
    private static final NamespacedKey FRAMES_REMOVED = new NamespacedKey("cyberente", "lobby_frames_removed");
    private static final NamespacedKey LOBBY_BIOME = new NamespacedKey("cyberente", "lobby");
    private static final String GROUP = "andere";
    static final boolean FOLIA = ServerBuildInfo.buildInfo().isBrandCompatible(Key.key("papermc", "folia"));
    private static final NamespacedKey UFO = new NamespacedKey("cyberente", "ufo");

    private static final NamespacedKey SHIP = new NamespacedKey("cyberente", "ship");
    private static final NamespacedKey BOXES = new NamespacedKey("cyberente", "ship_boxes");
    private static final NamespacedKey HOLD = new NamespacedKey("cyberente", "ship_hold");

    /** The pilot and three passengers. */
    private static final int UFO_SEATS = 4;

    private static final NamespacedKey CAR_MODEL = new NamespacedKey("cyberente", "car_model");

    /** A world for races, which the plugin only makes itself. */
    static final String RACES = "test_races";

    /** For the worlds that Folia makes at its start, see build.gradle. */
    @Override
    public ChunkGenerator getDefaultWorldGenerator(String world, String id) {
        return new RaceGenerator();
    }

    @Override
    protected void checks() {
        if (StationServerChecks.CHOSEN) {
            new StationServerChecks(this).run();
            return;
        }
        check("the core runs", () -> isEnabled("CyberEnte-Core"));
        check("CyberEnte runs", () -> isEnabled("CyberEnte"));
        check("Space runs", () -> isEnabled("CyberEnte-Space"));
        for (String command : List.of(
                "space",
                "vehicle",
                "mission",
                "mis",
                "miss",
                "game",
                "race",
                "recipes",
                "worlds",
                "sidebar",
                "return",
                "build",
                "shop",
                "bases",
                "suit",
                "auction",
                "town",
                "tutorial")) {
            check(
                    "/" + command + " exists",
                    () -> isTrue(
                            onServer(() -> getServer().getCommandMap().getCommand(command)) != null,
                            "command is missing"));
        }
        check("the missions are written and read", () -> {
            Path folder = getPlugin(CyberEnteSpace.class).getDataFolder().toPath();
            isTrue(Files.exists(folder.resolve("missions.json")), "missions.json is missing");
            String log = Files.readString(Path.of("logs/latest.log"));
            isTrue(!log.contains("Skipping a mission"), "a bundled mission has a mistake");
        });
        check("the hotbar of drivers can show pictures", () -> {
            String log = Files.readString(Path.of("logs/latest.log"));
            isTrue(!log.contains("No pictures in the hotbar"), "the packet for a slot is missing, see PacketBar");
        });
        check("a driver never sees the real items flash up", () -> new HotbarChecks(this).keepsThePictures());
        // Except for the lines of the sidebar, which is off itself
        check("everything is off", () -> {
            String config = config().replaceFirst("\"sidebar\": \\{[^}]*}", "");
            isTrue(!config.contains("true"), config);
        });
        check("the moon can be switched on", () -> {
            onServer(() -> getServer().dispatchCommand(getServer().getConsoleSender(), "space features enable moon"));
            eventually(() -> config().contains("\"moon\": true"), "the moon is still off");
        });
        group("border", this::checkZoneBorder);
        group("sidebar", this::checkSidebar);
        group("suit", () -> {
            checkSuit();
            new SuitChecks(this).switched();
        });
        group("flags", () -> {
            new FlagChecks(this).run();
            new FlagShopChecks(this).switched();
        });
        group("air", () -> new AirChecks(this).devices());
        checkWorlds();
        group("cars", this::cars);
        group("turret", () -> new TurretChecks(this).run());
        group("ufos", this::ufos);
        group("ufo-flights", () -> new UfoFlightChecks(this).run());
        group("ships", this::ships);
        group("parking", () -> new PlaceChecks(this, new BaseChecks(this)).parking());
        group("parking-help", () -> new ParkingHelpChecks(this).run(world(LOBBY)));
        group("owners", () -> new OwnerChecks(this).run());
        group("backups", () -> {
            if (DATABASE) new BackupChecks(this).run();
        });
        RaceChecks races = new RaceChecks(this);
        group("races", () -> races.switched(LOBBY));
        group("freighter", this::freighter);
        group("shop", () -> new ShopChecks(this).placed());
        group("storage", () -> new StorageChecks(this).switched());
        AuctionChecks auction = new AuctionChecks(this);
        group("auction", auction::switched);
        group("trade", () -> {
            if (DATABASE) checkTrade(auction, races);
        });
        group("gravity", () -> new GravityChecks(this).run());
        group("guns", () -> new GunChecks(this).run());
        group("mining", () -> {
            new MiningChecks(this).run();
            new ToolRecipeChecks(this).run();
        });
        group("motion", () -> {
            HandMotionChecks motion = new HandMotionChecks(this);
            motion.run();
            motion.bedrock();
            motion.twoHands();
        });
        group("bolts", () -> new BoltChecks(this).run());
        group("guards", () -> {
            new GuardChecks(this).run();
            new GuardModelChecks(this).run();
        });
        group("rockets", () -> new RocketChecks(this).run());
        group("planes", () -> new PlaneChecks(this).run());
        group("combat", () -> new CombatChecks(this).run());
        group("upgrades", () -> new UpgradeChecks(this).run());
        group("battery", () -> {
            new BatteryChecks(this).run();
            new ChargingChecks(this).run();
        });
        group("onboard", () -> new OnboardChecks(this).run());
        group("missions", () -> new MissionChecks(this).run());
        // Far away from each other, and the people, ducks and gondolas are not those of the plugin: its switches do not
        // matter
        // to them
        PaperFoliaTaskScheduler scheduler = new PaperFoliaTaskScheduler(this);
        together(List.of(
                () -> group("inventions", () -> new InventionChecks(this).run()),
                () -> group("residents", () -> {
                    new NpcMarkerChecks(this, scheduler).run();
                    new TownResidentChecks(this, scheduler).run();
                }),
                () -> group("cable", () -> new TownCableChecks(this, scheduler).run())));
        // It ends all tasks of the checks
        scheduler.shutdown();
        group("recipes", () -> new RecipeChecks(this).run(LOBBY));
        group("snacks", () -> new SnackChecks(this).run());
        group("lucky", () -> new LuckyChecks(this).run(LOBBY));
        group("games", () -> new GameChecks(this).run(LOBBY));
        group("large-station", () -> {
            LargeStationChecks large = new LargeStationChecks(this);
            large.update(LOBBY);
            large.complete(LOBBY);
            new RoundChecks(this).boards(LOBBY);
            large.clerks(LOBBY);
            large.landing(LOBBY, getServer().getWorlds().getFirst());
        });
    }

    @Override
    protected Set<String> needs(String group) {
        return switch (group) {
            case "terrain", "planets", "lucky", "recipes", "tutorial" -> Set.of("worlds");
            case "games" -> Set.of("lucky");
            case "town", "planet-pads" -> Set.of("planets");
            case "life-verdania" -> Set.of("terrain", "planets");
            case "large-station" -> Set.of("games");
            case "races" -> Set.of("worlds", "cars");
            case "stations" -> Set.of("border", "terrain");
            case "world-change", "build-mode" -> Set.of("worlds", "terrain");
            case "life",
                    "station-air",
                    "station-missions",
                    "station-shops",
                    "station-storage",
                    "station-pads",
                    "own-bases" -> Set.of("stations");
            case "bases", "station-suit", "bedrock" -> Set.of("station-air");
            case "station-compass" -> Set.of("stations", "cars");
            case "ufos", "ships" -> Set.of("cars");
            case "ufo-flights" -> Set.of("ufos");
            case "parking", "owners", "freighter" -> Set.of("ships");
            case "parking-help" -> Set.of("worlds", "ufos", "ships");
            case "backups" -> Set.of("cars");
            default -> Set.of();
        };
    }

    private void checkTrade(AuctionChecks auction, RaceChecks races) {
        check("a trade world is made", () -> {
            TradeWorld trade = new TradeWorld(this);
            auction.database(trade);
            races.database(trade);
            new FreightChecks(this).database(trade);
            new CargoChecks(this).database(trade);
            new ShopChecks(this).database(trade);
            new StationChestChecks(this).database(trade);
        });
    }

    /** Nobody is there to see the line; its help comes and goes with the switch. */
    private void checkZoneBorder() {
        String help = "cyberente help moon";
        check("the border of the zones is off", () -> {
            isTrue(config().contains("\"zoneBorder\": false"), config());
            String answer = answer(help);
            isTrue(answer.contains("Mond") && !answer.contains("blaue Wand"), answer);
        });
        check("the border of the zones is switched on", () -> {
            space("enable " + Feature.ZONE_BORDER.word());
            eventually(() -> answer(help).contains("blaue Wand"), "no help");
        });
        check("the border of the zones is switched off", () -> {
            space("disable " + Feature.ZONE_BORDER.word());
            eventually(() -> !answer(help).contains("blaue Wand"), "the help stays");
            // For the stations that are built later
            space("enable " + Feature.ZONE_BORDER.word());
        });
    }

    /** Folia has no scoreboards: there the switch does nothing and breaks nothing. */
    private void checkSidebar() {
        check("/sidebar is off", () -> isTrue(!isUsable("sidebar"), "usable"));
        check("the sidebar is switched on", () -> {
            space("enable scoreboard");
            eventually(() -> config().contains("\"scoreboard\": true"), "still off");
            eventually(() -> isUsable("sidebar") != FOLIA, FOLIA ? "usable on Folia" : "not usable");
        });
        check("the sidebar is switched off", () -> {
            space("disable scoreboard");
            eventually(() -> !isUsable("sidebar"), "still on");
        });
    }

    // region Space suit
    private void checkSuit() {
        check("the suit is off", () -> isTrue(extraItems().create("suit_helmet").isEmpty(), "can be given"));
        check("the suit is switched on", () -> {
            space("enable suit");
            eventually(() -> extraItems().create("suit_helmet").isPresent(), "still off");
        });
        check(
                "the suit protects like netherite and mines faster",
                () -> onServer(() -> {
                    for (String piece : List.of("helmet", "chestplate", "leggings", "boots")) suitPiece(piece);
                    return true;
                }));
        check(
                "the suit is crafted from enchanted armor and keeps it",
                () -> onServer(() -> {
                    ItemStack armor = ItemStack.of(Material.NETHERITE_BOOTS);
                    armor.addEnchantment(Enchantment.PROTECTION, 4);
                    armor.setData(DataComponentTypes.DAMAGE, 7);
                    ItemStack boots = craftBoots(armor);
                    isTrue(SuitItems.isSuit(boots), "crafted " + boots);
                    Path folder = JavaPlugin.getPlugin(CyberEnteSpace.class)
                            .getDataFolder()
                            .toPath();
                    SuitItems items = new SuitItems(
                            texts(), SuitConfig.load(folder, getLogger()).rules(() -> false));
                    ItemStack kept = items.craft(boots, new ItemStack[] {null, armor});
                    isTrue(SuitItems.isSuit(kept), "no suit: " + kept);
                    isTrue(kept.getEnchantmentLevel(Enchantment.PROTECTION) == 4, "the enchantment is lost: " + kept);
                    isTrue(kept.getData(DataComponentTypes.DAMAGE) == 7, "repaired for free: " + kept);
                    isTrue(items.craft(boots, new ItemStack[] {kept}) == null, "a suit became a suit");
                    return true;
                }));
        check(
                "the look of the pack comes and goes",
                () -> onServer(() -> {
                    ItemStack plain = extraItems().create("suit_helmet").orElseThrow();
                    ItemStack helmet = plain.clone();
                    isTrue(!SuitItems.dress(helmet, false), "changed without a reason");
                    isTrue(SuitItems.dress(helmet, true), "not dressed");
                    Equippable worn = helmet.getData(DataComponentTypes.EQUIPPABLE);
                    isTrue(worn.assetId().asString().equals("cyberente:suit"), "worn as " + worn.assetId());
                    isTrue(worn.slot() == EquipmentSlot.HEAD, "worn on " + worn.slot());
                    isTrue(!SuitItems.dress(helmet, true), "dressed twice");
                    isTrue(SuitItems.dress(helmet, false) && helmet.equals(plain), "not as before: " + helmet);
                    isTrue(!SuitItems.dress(ItemStack.of(Material.NETHERITE_HELMET), true), "dressed plain netherite");
                    return true;
                }));
        check(
                "the Java mod gets the suit with the look of the pack",
                () -> onServer(() -> {
                    List<Key> looks = extraItems().allWithPack().stream()
                            .filter(SuitItems::isSuit)
                            .map(suit -> suit.getData(DataComponentTypes.ITEM_MODEL))
                            .toList();
                    isTrue(looks.size() == 4, "not four parts: " + looks);
                    isTrue(looks.stream().allMatch(look -> look.asString().startsWith("cyberente:suit_")), "" + looks);
                    return true;
                }));
        check("the suit is switched off", () -> {
            space("disable suit");
            eventually(() -> extraItems().create("suit_helmet").isEmpty(), "still on");
        });
    }

    static ExtraItems extraItems() {
        return getPlugin(CyberEnteCore.class).getExtraItems();
    }

    Messages texts() {
        Messages messages = new Messages(CyberEnteSpace.class, getLogger(), null);
        messages.load();
        return messages;
    }

    private ItemStack craftBoots(ItemStack armor) {
        ItemStack wool = ItemStack.of(Material.WHITE_WOOL);
        ItemStack slime = ItemStack.of(Material.SLIME_BALL);
        // Not from the extra items, there it needs its own feature
        ItemStack crystal = new OreItem(texts(), PlanetOre.MOON_CRYSTAL, () -> true).create(1);
        ItemStack[] grid = {wool, slime, wool, crystal, armor, crystal, wool, null, wool};
        return getServer().craftItem(grid, getServer().getWorlds().getFirst());
    }

    private static void suitPiece(String name) {
        ItemStack item = extraItems().create("suit_" + name).orElseThrow();
        Material netherite = Material.valueOf("NETHERITE_" + name.toUpperCase(Locale.ROOT));
        isTrue(item.getType() == netherite, name + " is " + item.getType());
        var modifiers = item.getItemMeta().getAttributeModifiers(netherite.getEquipmentSlot());
        var bonus = modifiers.removeAll(Attribute.BLOCK_BREAK_SPEED);
        isTrue(bonus.size() == 1 && bonus.iterator().next().getAmount() == 0.125, name + ": mining " + bonus);
        var normal = netherite.getDefaultAttributeModifiers(netherite.getEquipmentSlot());
        isTrue(
                !normal.isEmpty() && Set.copyOf(modifiers.entries()).equals(Set.copyOf(normal.entries())),
                name + ": " + modifiers + " instead of " + normal);
    }
    // endregion

    /**
     * Waits for a building. It gets its parts one after the other, a few ticks apart: meanwhile the ticks go faster. Folia has only
     * one speed.
     */
    void built(Callable<Boolean> isDone, String otherwise) throws Exception {
        if (FOLIA) {
            BaseChecks.patiently(isDone, otherwise);
            return;
        }
        tickRate(BUILDING_RATE);
        try {
            BaseChecks.patiently(isDone, otherwise);
        } finally {
            tickRate(USUAL_RATE);
        }
    }

    private void tickRate(float rate) throws Exception {
        onServer(() -> {
            getServer().getServerTickManager().setTickRate(rate);
            return null;
        });
    }

    /** Needs a world that comes or goes while the server runs; the others are there from its start on, see build.gradle. */
    void checkMaking(String name, Check check) {
        if (FOLIA) skip(name, "Folia makes and removes no worlds while it runs");
        else check(name, check);
    }

    /** On Folia the name of a world from a datapack is a longer one. */
    static World world(String name) {
        return Bukkit.getWorld(NamespacedKey.minecraft(name));
    }

    private void checkWorlds() {
        group("worlds", this::checkLobbies);
        LifeChecks life = new LifeChecks(this);
        group("terrain", () -> {
            for (String type : List.of("MOON", "MARS")) check(type + " is generated", () -> generates(type));
            check("a moon cow learns the moonwalk", this::moonwalk);
            life.withoutMars();
        });
        group("world-change", () -> new WorldChangeChecks(this).run(world(LOBBY), world("test_moon")));
        group("build-mode", () -> {
            new BuildModeChecks(this, world(LOBBY), world("test_moon")).run();
            new CommandTextChecks(this, texts()).run();
        });
        group("stations", this::checkStations);
        // Mars is on from here
        // Switches it on as well, so not before the checks without it
        group("life", () -> life.worlds("test_moon", "test_mars"));
        group("station-air", () -> new AirChecks(this).stations("test_moon", "test_mars"));
        group("station-suit", () -> new SuitChecks(this).stations("test_moon", "test_mars"));
        group("station-missions", this::checkMissionPlaces);
        group("station-shops", () -> {
            new ShopChecks(this).stations(LOBBY, "test_moon", "test_mars");
            new FlagShopChecks(this).keeper(LOBBY);
        });
        group("station-compass", () -> new CompassChecks(this).station("test_moon"));
        group("station-pads", () -> new PadChecks(this).stations(LOBBY, "test_moon", "test_mars"));
        group("station-storage", () -> {
            new StorageChecks(this).stations("test_moon", "test_mars");
            new BaseStorageChecks(this).run("test_moon");
            new StationChestChecks(this).stations("test_moon");
            new AuctionWindowChecks(this, "test_moon").run();
            new TrashChecks(this).run("test_moon", LOBBY);
            new TextChecks(this).run("test_moon", LOBBY);
        });
        group("own-bases", () -> new OwnBaseChecks(this, world("test_moon")).run());
        group("bedrock", () -> {
            new BedrockStationChecks(this, "test_moon").run();
            new BedrockMenuChecks(this).run();
            new BedrockTapChecks(this).run();
        });
        BaseChecks bases = new BaseChecks(this);
        group("bases", () -> {
            PlaceChecks places = new PlaceChecks(this, bases);
            bases.stations("test_moon", "test_mars");
            places.stations("test_moon", "test_mars");
            bases.menus("test_moon");
            BaseMenuChecks menus = new BaseMenuChecks(this);
            menus.spaceStation(LOBBY);
            menus.withoutSpaceStation();
            PadChecks pads = new PadChecks(this);
            pads.sideBases(bases, "test_moon", "test_mars");
            bases.newWorld();
            pads.newSideBases(bases, BaseChecks.NEW_WORLD);
            places.newWorld(BaseChecks.NEW_WORLD);
        });
        group("planets", () -> new PlanetChecks(this, bases).run());
        group("planet-benches", () -> new SuitChecks(this).planets());
        group("planet-pads", () -> new PadChecks(this).planets());
        // It makes some of the new worlds as well
        group("tutorial", () -> new TutorialChecks(this).run());
        group("town", () -> new TownChecks(this, bases).run());
        group("life-verdania", () -> life.verdania("test_mars"));
    }

    private void checkLobbies() {
        check("/worlds is off", () -> isTrue(!isUsable("worlds list"), "usable"));
        check("/worlds is switched on", () -> {
            answer("space features enable worlds");
            eventually(() -> isUsable("worlds list"), "still off");
        });
        checkMaking("/worlds makes, groups and deletes a world", this::managesWorlds);
        checkMaking("/worlds removes a world that is not loaded", () -> {
            Path folder = unloadedWorld();
            answer("worlds remove " + WORLD);
            eventually(() -> !worlds().contains(WORLD), "the world is still registered");
            isTrue(Files.exists(folder), "the files are gone");
            deleteFolder(folder);
        });
        checkMaking("/worlds deletes a world without files", () -> {
            deleteFolder(unloadedWorld());
            answer("worlds delete " + WORLD);
            eventually(() -> !worlds().contains(WORLD), "the world is still registered");
        });
        checkMaking("/worlds makes a lobby only while lobbies are on", this::makesLobby);
        LargeStationChecks large = new LargeStationChecks(this);
        large.build(LOBBY);
        check("commands with the old name of the station still work", this::oldNames);
        check("a lobby has a hub with light and nothing around it", this::lobbyHub);
        new SeatedTravelChecks(this).lobby(world(LOBBY));
        checkMaking("a lobby without a bay is generated", () -> {
            isTrue(!onServer(() -> hasBay(LOBBY)), "there is a bay although the lobby is not the home");
            answer("worlds generate " + BUILT_LOBBY + " normal space_station");
            Location built = new Location(onServer(() -> world(BUILT_LOBBY)), 7, 102, -19);
            at(built, () -> {
                built.getBlock().setType(Material.GOLD_BLOCK);
                return true;
            });
            oldFrame(built.getWorld());
        });
        check("the lobby becomes the home when it is switched on", this::lobbyIsHome);
        check("an old lobby gets its bay", () -> bay(LOBBY));
        check(
                "who dies in any world wakes up in the bay, also with a bed",
                () -> RespawnChecks.everywhere(this, world(LOBBY)));
        checkMaking("a new lobby gets its bay", () -> {
            answer("worlds generate " + NEW_LOBBY + " normal space_station");
            bay(NEW_LOBBY);
        });
        checkMaking("a lobby in which somebody built stays as it is", () -> {
            isTrue(!onServer(() -> hasBay(BUILT_LOBBY)), "it has a bay");
            Location wall = new Location(world(BUILT_LOBBY), 12, 101, -19);
            isTrue(at(wall, () -> wall.getBlock().getType().isAir()), "blocks of the bay");
        });
        checkMaking("the old frame on a dock is gone, other blocks stay", this::frameIsGone);
        large.spared(LOBBY);
        check("/worlds is switched off", () -> {
            answer("space features disable worlds");
            eventually(() -> !isUsable("worlds list"), "still on");
        });
        check("things of a mission go and own ones stay", () -> onServer(this::gear));
    }

    private void checkStations() {
        check("Mars gets its station with a landing pad", () -> landingPad("test_mars", "mars", "orange_bed"));
        check("Mars has its ore and the moon does not", this::marsOre);
        check("the moon gets a landing pad beside its station", () -> landingPad("test_moon", "station", null));
        check("a tunnel leads from the station to the landing pad", this::tunnel);
    }

    private void checkMissionPlaces() {
        check("a mission leader stands in both stations and in the lobby", () -> {
            space("enable missions");
            // See PadBlueprint and StationBlueprint
            leader("test_mars", "landing_pad", 4, 25, "Ares");
            leader("test_moon", "moon_station", 5, -5, "Luna");
            World lobby = Objects.requireNonNull(onServer(() -> world(LOBBY)));
            Location orion = LobbyGenerator.leaderPlace(lobby);
            standsThere(orion, "Orion");
            isTrue(at(orion, () -> orion.getBlock().isEmpty()), "in a block");
            isTrue(at(orion, () -> orion.getBlock().getRelative(BlockFace.DOWN).isSolid()), "no floor");
        });
        for (String world : List.of("test_moon", "test_mars")) {
            check("the sites of missions come and go in " + world, () -> sites(world));
        }
        for (String warp : List.of("space_station", "moon_station", "moon_pad", "mars_station")) {
            check("the warp " + warp + " leads to a free place", () -> warp(warp));
        }
        check("without the moon its warps are gone", () -> {
            space("disable moon");
            eventually(() -> warps().find("moon_station").isEmpty(), "still there");
            isTrue(warps().find("mars_station").isPresent(), "Mars is gone too");
            space("enable moon");
            eventually(() -> warps().find("moon_pad").isPresent(), "not back");
        });
    }

    /** {@code /worlds}: a world, its group and the end of both. */
    private void managesWorlds() throws Exception {
        answer("worlds generate " + WORLD + " normal none");
        eventually(() -> onServer(() -> world(WORLD)) != null, "the world is missing");
        eventually(() -> worlds().contains(WORLD), "the world is not registered");
        isTrue(answer("worlds list").contains(WORLD), "not in the list");
        space("enable " + Feature.WORLD_WARPS.word());
        eventually(() -> warps().find(WORLD).isPresent(), "no warp to the world");
        isTrue(warps().find("world").isEmpty(), "a warp to the main world");
        space("disable " + Feature.WORLD_WARPS.word());
        eventually(() -> warps().find(WORLD).isEmpty(), "the warp stays when it is switched off");
        space("enable " + Feature.WORLD_WARPS.word());
        answer("worlds groups add " + GROUP);
        answer("worlds group " + GROUP + " add " + WORLD);
        eventually(() -> answer("worlds groups").contains(GROUP + ": " + WORLD), "not in the group");
        answer("worlds group " + GROUP + " remove " + WORLD);
        answer("worlds groups remove " + GROUP);
        isTrue(!answer("worlds groups").contains(GROUP), "the group is still there");
        Path folder = onServer(() -> world(WORLD).getWorldFolder().toPath());
        answer("worlds delete " + WORLD);
        eventually(() -> onServer(() -> world(WORLD)) == null, "the world is still loaded");
        isTrue(warps().find(WORLD).isEmpty(), "a warp to a world that is gone");
        space("disable " + Feature.WORLD_WARPS.word());
        eventually(() -> Files.notExists(folder), "the files are still there");
        eventually(() -> !worlds().contains(WORLD), "the world is still registered");
    }

    /** Typed in the console or by a player; {@code dispatchCommand} itself asks no listener. */
    private void oldNames() throws Exception {
        typed("space features enable lobby");
        eventually(() -> config().contains("\"spaceStation\": true"), "the switch does not know its old name");
        checkOld("worlds generate again normal LOBBY", "worlds generate again normal space_station");
        checkOld("warp lobby", "warp space_station");
        String old = answer("cyberente help lobby");
        isTrue(old.contains("Space Station"), "no help with the old name: " + old);
    }

    private void checkOld(String command, String today) throws Exception {
        String read = onServer(() -> {
            ServerCommandEvent event = new ServerCommandEvent(getServer().getConsoleSender(), command);
            event.callEvent();
            return event.getCommand();
        });
        isTrue(read.equals(today), command + " is read as " + read);
    }

    private void typed(String command) throws Exception {
        onServer(() -> {
            ServerCommandEvent event = new ServerCommandEvent(getServer().getConsoleSender(), command);
            event.callEvent();
            return getServer().dispatchCommand(event.getSender(), event.getCommand());
        });
    }

    private void makesLobby() throws Exception {
        isTrue(config().contains("\"spaceStation\": false"), "the lobby is on");
        answer("worlds generate " + LOBBY + " normal space_station");
        isTrue(onServer(() -> world(LOBBY)) == null, "made while lobbies are off");
        answer("space features enable space_station");
        eventually(() -> config().contains("\"spaceStation\": true"), "the lobby is still off");
        answer("worlds generate " + LOBBY + " normal space_station");
        eventually(() -> onServer(() -> world(LOBBY)) != null, "the world is missing");
    }

    /** The station of the lobby stands around its spawn in an empty world with the biome of the datapack. */
    private void lobbyHub() throws Exception {
        space("enable space_station");
        hub(onServer(() -> world(LOBBY)));
    }

    void hub(World world) throws Exception {
        Location spawn = onServer(world::getSpawnLocation);
        isTrue(spawn.getBlockX() == 0 && spawn.getBlockZ() == 0, "the spawn is at " + spawn);
        Block feet = at(spawn, spawn::getBlock);
        isTrue(at(spawn, () -> feet.getRelative(BlockFace.DOWN).getType()).isSolid(), "no floor below the spawn");
        isTrue(
                at(
                        spawn,
                        () -> feet.getType().isAir()
                                && feet.getRelative(BlockFace.UP).getType().isAir()),
                "no room");
        isTrue(at(spawn, () -> feet.getLightFromBlocks()) > 0, "the hub is dark");
        NamespacedKey biome = at(
                spawn,
                () -> RegistryAccess.registryAccess()
                        .getRegistry(RegistryKey.BIOME)
                        .getKey(feet.getBiome()));
        isTrue(LOBBY_BIOME.equals(biome), "the biome is " + biome);
        Location away = new Location(world, 300, 0, 300);
        isTrue(at(away, () -> world.getHighestBlockYAt(away)) < world.getMinHeight(), "there is ground far away");
    }

    /** {@code /spawn} leads there, the main world is as before without it. */
    private void lobbyIsHome() throws Exception {
        MainSpawn spawn = getPlugin(CyberEnte.class).getServices().getMainSpawn();
        World main = getServer().getWorlds().getFirst();
        isTrue(onServer(spawn::location).getWorld().equals(main), "home before it is switched on");
        space("enable " + Feature.SPACE_STATION_HOME.word());
        World lobby = onServer(() -> world(LOBBY));
        eventually(() -> onServer(spawn::location).getWorld().equals(lobby), "the main world is still the home");
        space("disable space_station");
        eventually(() -> onServer(spawn::location).getWorld().equals(main), "home while lobbies are off");
        space("enable space_station");
        eventually(() -> onServer(spawn::homeWorld).equals(lobby), "not back");
    }

    /** A frame as lobbies had it before, one of its blocks replaced; the world does not know that it was looked at. */
    private void oldFrame(World world) throws Exception {
        at(new Location(world, 0, 101, -42), () -> {
            for (int x : new int[] {-2, 2}) {
                for (int y = 101; y <= 104; y++) world.getBlockAt(x, y, -42).setType(Material.QUARTZ_PILLAR);
            }
            for (int x = -2; x <= 2; x++) world.getBlockAt(x, 105, -42).setType(Material.WHITE_CONCRETE);
            world.getBlockAt(0, 105, -42).setType(Material.SEA_LANTERN);
            world.getBlockAt(2, 102, -42).setType(Material.GOLD_BLOCK);
            world.getBlockAt(0, 101, -42).setType(Material.QUARTZ_PILLAR);
            return true;
        });
        onServer(() -> {
            world.getPersistentDataContainer().remove(FRAMES_REMOVED);
            return true;
        });
    }

    private void frameIsGone() throws Exception {
        World world = world(BUILT_LOBBY);
        eventually(() -> onServer(() -> world.getPersistentDataContainer().has(FRAMES_REMOVED)), "nobody looked");
        at(new Location(world, 0, 101, -42), () -> {
            for (int x = -2; x <= 2; x++) {
                for (int y = 101; y <= 105; y++) {
                    Material left = world.getBlockAt(x, y, -42).getType();
                    Material expected = x == 2 && y == 102
                            ? Material.GOLD_BLOCK
                            : x == 0 && y == 101 ? Material.QUARTZ_PILLAR : Material.AIR;
                    isTrue(left == expected, x + "/" + y + " is " + left);
                }
            }
            return true;
        });
    }

    /** Stations from before have a sign there. One of somebody else stays. */
    private void oldSigns(Location door) throws Exception {
        Location inside = new Location(door.getWorld(), 3, 104, -15);
        for (boolean isOurs : new boolean[] {false, true}) {
            at(door, () -> {
                Block block = door.getBlock();
                block.setBlockData(Bukkit.createBlockData("birch_wall_sign[facing=south]"), false);
                Sign sign = (Sign) block.getState();
                sign.setWaxed(isOurs);
                sign.update(true, false);
                // So it is put there again
                door.getNearbyEntitiesByType(TextDisplay.class, 2.5).forEach(Entity::remove);
                return true;
            });
            eventually(() -> labels(this, door, "Krankenstation") == 1, "the name does not come back");
            boolean isThere = at(door, () -> door.getBlock().getType() == Material.BIRCH_WALL_SIGN);
            isTrue(isThere != isOurs, isOurs ? "the old sign stays" : "the sign of somebody else is gone");
        }
        isTrue(at(inside, () -> inside.getBlock().isEmpty()), "a sign in the room");
    }

    boolean hasBay(String name) {
        return has(name, "lobby_bay");
    }

    /** Whether this part of a lobby is finished. */
    boolean has(String name, String part) {
        return Boolean.TRUE.equals(Objects.requireNonNull(world(name))
                .getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", part), PersistentDataType.BOOLEAN));
    }

    /** Finished, with its name over the door instead of the sign from before, and free places in front of the capsules. */
    private void bay(String name) throws Exception {
        built(() -> onServer(() -> hasBay(name)), "no finished bay");
        World world = world(name);
        Location door = new Location(world, 3, 104.5, -12);
        keepLoaded(door, true);
        try {
            eventually(() -> labels(this, door, "Krankenstation") == 1, "no name over the door");
            oldSigns(door);
        } finally {
            keepLoaded(door, false);
        }
        for (int x : new int[] {4, 6, 8, 10}) {
            Location place = new Location(world, x + 0.5, 101, -20.5);
            // It needs its chunk loaded
            isTrue(at(place, () -> place.getChunk().isLoaded() && SafePlace.isSafe(place)), "not free: " + place);
        }
    }

    static Warps warps() {
        return getPlugin(CyberEnte.class).getServices().getWarps();
    }

    private void warp(String name) throws Exception {
        eventually(() -> warps().find(name).isPresent(), "missing");
        Location place = warps().find(name).orElseThrow().place();
        await(place.getWorld().getChunkAtAsync(place));
        isTrue(
                at(place, () -> {
                    // Chunks that are not loaded count as solid, and nobody keeps them here
                    for (int x = -1; x <= 1; x++) {
                        for (int z = -1; z <= 1; z++) {
                            place.getWorld()
                                    .getChunkAt(place.getBlockX() + 16 * x >> 4, place.getBlockZ() + 16 * z >> 4);
                        }
                    }
                    return SafePlace.isSafe(place);
                }),
                "not safe: " + place + ", there: " + at(place, () -> around(place)));
        isTrue(at(place, () -> place.getBlock().getType().isAir()), "no air: " + place);
    }

    private static String around(Location place) {
        List<String> found = new ArrayList<>();
        for (int up = 2; up >= -1; up--)
            found.add(place.getBlock().getRelative(0, up, 0).getType().name());
        place.getNearbyEntities(1, 2, 1).forEach(entity -> found.add(entity.getType() + " " + entity.getLocation()));
        return found.toString();
    }

    /** A registered world that is not loaded, as when the plugin with its generator is missing. */
    private Path unloadedWorld() throws Exception {
        answer("worlds generate " + WORLD + " normal none");
        eventually(() -> worlds().contains(WORLD), "the world is not registered");
        Path folder = onServer(() -> world(WORLD).getWorldFolder().toPath());
        isTrue(onServer(() -> getServer().unloadWorld(WORLD, true)), "the world stays loaded");
        return folder;
    }

    private static void deleteFolder(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
        }
    }

    static String worlds() throws IOException {
        return Files.readString(Path.of("plugins", "CyberEnte-Core", "worlds.json"));
    }

    // region Cars
    /** A saved car gets its body when cars are on, exactly once, and keeps its data without it. */
    private void cars() {
        World world = getServer().getWorlds().getFirst();
        Location place = new Location(world, 8.5, 200, 8.5);
        check("a saved car waits while cars are off", () -> {
            onServer(() -> {
                world.setChunkForceLoaded(0, 0, true);
                return true;
            });
            at(place, () -> {
                place.getBlock().getRelative(BlockFace.DOWN).setType(Material.STONE);
                return spawnRoot(place, "sports");
            });
            eventually(() -> seats(place) == 0 && roots(place) == 1, "it has a body");
        });
        check("switching cars on builds it", () -> {
            space("enable vehicle");
            // Off in a new config
            space("enable cars");
            space("enable boats");
            eventually(() -> seats(place) == 1 && roots(place) == 1, "no body");
        });
        check("switching twice builds only one", () -> {
            space("disable vehicle");
            eventually(() -> seats(place) == 0 && roots(place) == 1, "the body is still there");
            space("enable vehicle");
            eventually(() -> seats(place) == 1 && roots(place) == 1, "not exactly one body");
        });
        check("a parked car tells Bedrock players nothing and Java players do not get their model", () -> {
            Thread.sleep(500);
            at(place, () -> {
                ArmorStand stand = nearby(place, ArmorStand.class).iterator().next();
                isTrue(!stand.isVisibleByDefault(), "everybody gets the armor stand");
                isTrue(stand.getLeftLegRotations().z() <= 0, "lights are on: " + stand.getLeftLegRotations());
                return true;
            });
        });
        check("without its marker the car is gone", () -> removeCar(place));
        check("the battle car has its model from the pack", () -> {
            space("disable vehicle");
            at(place, () -> spawnRoot(place, "battle"));
            space("enable vehicle");
            eventually(() -> packModels(place).equals(List.of("cyberente:car_battle_red")), "wrong or no model");
            removeCar(place);
        });
        check("the armoured car is only there while its switch is on", () -> {
            space("disable vehicle");
            at(place, () -> spawnRoot(place, "armored"));
            space("enable vehicle");
            eventually(() -> seats(place) == 0 && roots(place) == 1, "it is there while it is off");
            space("enable " + Feature.ARMORED_CAR.word());
            // The two parts of the turret look like nothing to clients without them
            List<String> models = List.of("cyberente:car_armored_red", "minecraft:air", "minecraft:air");
            eventually(() -> packModels(place).stream().sorted().toList().equals(models), "wrong or no model");
            removeCar(place);
            eventually(() -> packModels(place).isEmpty(), "a part of it is left");
        });
        check("a boat comes up and stays at the surface", () -> {
            space("disable vehicle");
            at(place, () -> {
                fillBasin(place.getBlock());
                return spawnRoot(place, "motorboat");
            });
            space("enable vehicle");
            // Two blocks of water, the hull is 0.3 below the surface
            double height = place.getBlockY() + 1 + 8 / 9.0 - 0.3;
            eventually(() -> Math.abs(seatHeight(place) - height) < 0.05, "it does not float");
            Thread.sleep(1500);
            isTrue(Math.abs(seatHeight(place) - height) < 0.05, "it left the surface");
            // Under water the game takes living things off their seat, and an armor stand is one
            isTrue(
                    at(place, () -> nearby(place, ArmorStand.class).stream().anyMatch(Entity::isInsideVehicle)),
                    "the model for Bedrock has left the boat");
            removeCar(place);
        });
    }

    /** A saved UFO in the air gets its body when UFOs are on, and sinks to the ground with its root. */
    private void ufos() {
        World world = getServer().getWorlds().getFirst();
        Location ground = new Location(world, 24.5, 200, 8.5);
        Location air = ground.clone().add(0, 12, 0);
        check("a saved UFO waits while UFOs are off", () -> {
            onServer(() -> {
                world.setChunkForceLoaded(1, 0, true);
                return true;
            });
            at(ground, () -> {
                ground.getBlock().getRelative(BlockFace.DOWN).setType(Material.STONE);
                return world.spawn(
                        air,
                        Marker.class,
                        marker -> marker.getPersistentDataContainer().set(UFO, PersistentDataType.BOOLEAN, true));
            });
            eventually(() -> seats(air) == 0 && roots(air) == 1, "it has a body");
        });
        check("switching UFOs on builds it and it sinks to the ground", () -> {
            space("enable ufo");
            eventually(() -> seats(ground) == UFO_SEATS && roots(ground) == 1, "not one UFO on the ground");
            eventually(() -> hitboxes(ground) == 1, "it cannot be clicked");
            isTrue(roots(air) == 0, "a second root in the air");
        });
        check("switching twice builds only one UFO", () -> {
            space("disable ufo");
            eventually(() -> seats(ground) == 0 && roots(ground) == 1, "the body is still there");
            space("enable ufo");
            eventually(() -> seats(ground) == UFO_SEATS && roots(ground) == 1, "not exactly one body");
        });
        check("animals in the UFO stay in it while it has no body", () -> {
            byte[] animal = {1, 0, 1};
            var type = PersistentDataType.LIST.byteArrays();
            at(ground, () -> {
                Marker root = nearby(ground, Marker.class).iterator().next();
                root.getPersistentDataContainer().set(BOXES, type, List.of(animal));
                return true;
            });
            space("disable ufo");
            eventually(() -> seats(ground) == 0 && roots(ground) == 1, "the body is still there");
            space("enable ufo");
            eventually(() -> seats(ground) == UFO_SEATS && roots(ground) == 1, "not exactly one body");
            at(ground, () -> {
                Marker root = nearby(ground, Marker.class).iterator().next();
                List<byte[]> left = root.getPersistentDataContainer().get(BOXES, type);
                isTrue(left != null && left.size() == 1 && Arrays.equals(animal, left.getFirst()), "they have changed");
                root.getPersistentDataContainer().remove(BOXES);
                return true;
            });
        });
        check("without the ground the UFO sinks on", () -> {
            at(ground, () -> {
                ground.getBlock().getRelative(BlockFace.DOWN).setType(Material.AIR);
                return true;
            });
            eventually(() -> roots(ground) == 0 && seats(ground) == 0, "it still stands");
            at(ground, () -> {
                for (Marker marker : world.getNearbyEntitiesByType(Marker.class, ground, 4, 400, 4)) marker.remove();
                return true;
            });
        });
    }

    /** The UFO is always there, these have a switch of their own. */
    private void ships() {
        List<String> ships = List.of("ship_scout", "ship_rescue", "ship_freighter", "ship_fighter");
        check(
                "the ships are off",
                () -> ships.forEach(ship -> isTrue(extraItems().create(ship).isEmpty(), ship + " can be given")));
        check("the ships are switched on", () -> {
            space("enable ships");
            eventually(
                    () -> ships.stream()
                            .allMatch(ship -> extraItems().create(ship).isPresent()),
                    "still off");
        });
        check(
                "every ship is its own item and does not stack",
                () -> onServer(() -> {
                    for (String ship : ships) {
                        ItemStack item = extraItems().create(ship).orElseThrow();
                        String kind = item.getPersistentDataContainer().get(SHIP, PersistentDataType.STRING);
                        isTrue(ship.equals(kind), ship + " is marked as " + kind);
                        isTrue(item.getMaxStackSize() == 1, ship + " stacks");
                    }
                    ItemStack ufo = extraItems().create("ufo").orElseThrow();
                    isTrue(ufo.getPersistentDataContainer().has(UFO), "the UFO lost its mark");
                    isTrue(ufo.getMaxStackSize() == 64, "UFOs no longer stack");
                    return true;
                }));
        check(
                "every vehicle can be given as an item",
                () -> onServer(() -> {
                    List<String> models = List.of(
                            "classic",
                            "sports",
                            "sedan",
                            "compact",
                            "van",
                            "rover",
                            "battle",
                            "armored",
                            "speedboat",
                            "motorboat",
                            "fishingboat");
                    for (String model : models) {
                        ItemStack item = extraItems()
                                .create("vehicle", Map.of("model", model))
                                .orElseThrow();
                        String kind = item.getPersistentDataContainer().get(CAR_MODEL, PersistentDataType.STRING);
                        isTrue(model.equals(kind), model + " is marked as " + kind);
                    }
                    return true;
                }));
        check(
                "the ships are crafted",
                () -> onServer(() -> {
                    Material eye = Material.ENDER_EYE;
                    Material iron = Material.IRON_BLOCK;
                    Material glass = Material.GLASS;
                    Material diamond = Material.DIAMOND_BLOCK;
                    Material rocket = Material.FIREWORK_ROCKET;
                    Material lead = Material.LEAD;
                    Material chest = Material.CHEST;
                    Material redstone = Material.REDSTONE_BLOCK;
                    Material netherite = Material.NETHERITE_INGOT;
                    crafts("ship_scout", null, glass, null, iron, eye, iron, rocket, diamond, rocket);
                    crafts("ship_rescue", glass, glass, glass, iron, eye, iron, lead, diamond, lead);
                    crafts("ship_freighter", iron, chest, iron, chest, eye, chest, iron, diamond, iron);
                    crafts("ship_fighter", redstone, glass, redstone, iron, eye, iron, diamond, netherite, diamond);
                    return true;
                }));
    }

    private void crafts(String ship, Material... grid) {
        ItemStack[] items = Stream.of(grid)
                .map(material -> material == null ? null : ItemStack.of(material))
                .toArray(ItemStack[]::new);
        ItemStack crafted = getServer().craftItem(items, getServer().getWorlds().getFirst());
        isTrue(crafted.equals(extraItems().create(ship).orElseThrow()), ship + " crafted: " + crafted);
    }

    /** What lies in the hold is only in the root; it must be the same after everything that takes the body away. */
    private void freighter() {
        World world = getServer().getWorlds().getFirst();
        // In a chunk of its own, far away from everything that keeps chunks loaded
        Location place = new Location(world, 1608.5, 200, 1608.5);
        int chunk = 1608 >> 4;
        ItemStack[] cargo = new ItemStack[54];
        cargo[0] = ItemStack.of(Material.DIAMOND, 64);
        cargo[53] = ItemStack.of(Material.NETHERITE_SWORD);
        byte[] items = ItemStack.serializeItemsAsBytes(cargo);
        check("a freighter with a load gets its body", () -> {
            onServer(() -> {
                world.setChunkForceLoaded(chunk, chunk, true);
                return true;
            });
            at(place, () -> {
                place.getBlock().getRelative(BlockFace.DOWN).setType(Material.STONE);
                return world.spawn(place, Marker.class, marker -> {
                    marker.getPersistentDataContainer().set(SHIP, PersistentDataType.STRING, "ship_freighter");
                    marker.getPersistentDataContainer().set(HOLD, PersistentDataType.BYTE_ARRAY, items);
                });
            });
            space("disable ships");
            space("enable ships");
            eventually(() -> seats(place) == 2 && roots(place) == 1, "it has no body with two seats");
            isTrue(holds(place, cargo), "the load has changed");
        });
        check("switching off and on keeps the load", () -> {
            space("disable ships");
            eventually(() -> seats(place) == 0 && roots(place) == 1, "the body is still there");
            space("enable ships");
            eventually(() -> seats(place) == 2 && roots(place) == 1, "not exactly one body");
            isTrue(holds(place, cargo), "the load has changed");
        });
        check("unloading and loading the chunk keeps the load", () -> {
            onServer(() -> {
                world.setChunkForceLoaded(chunk, chunk, false);
                return true;
            });
            eventually(() -> onServer(() -> !world.isChunkLoaded(chunk, chunk)), "the chunk stays loaded");
            onServer(() -> {
                world.setChunkForceLoaded(chunk, chunk, true);
                return true;
            });
            hasOneBody(place, 2);
            isTrue(holds(place, cargo), "the load has changed");
            at(place, () -> {
                nearby(place, Marker.class).forEach(Entity::remove);
                return true;
            });
            onServer(() -> {
                world.setChunkForceLoaded(chunk, chunk, false);
                return true;
            });
        });
    }

    private boolean holds(Location place, ItemStack[] cargo) throws Exception {
        byte[] items = at(
                place,
                () -> nearby(place, Marker.class)
                        .iterator()
                        .next()
                        .getPersistentDataContainer()
                        .get(HOLD, PersistentDataType.BYTE_ARRAY));
        ItemStack[] found = ItemStack.deserializeItemsFromBytes(items);
        return found.length == cargo.length && found[0].equals(cargo[0]) && found[53].equals(cargo[53]);
    }

    /** What an unloaded chunk leaves behind of a body must not come back beside the new one. */
    private void hasOneBody(Location place, int seats) throws Exception {
        try {
            eventually(() -> seats(place) == seats && roots(place) == 1, "not exactly one body");
        } catch (AssertionError problem) {
            throw new AssertionError(problem.getMessage() + ": " + seats(place) + " seats, " + roots(place) + " roots");
        }
    }

    private int hitboxes(Location place) throws Exception {
        return at(place, () -> nearby(place, Interaction.class).size());
    }

    /**
     * The pad is built once the feature is on, and UFOs find it by its mark.
     *
     * @param block something that only this building has, null for none
     */
    private void landingPad(String name, String feature, String block) throws Exception {
        World world = Objects.requireNonNull(onServer(() -> world(name)));
        NamespacedKey mark = new NamespacedKey("cyberente", "landing_pad");
        isTrue(
                onServer(() -> !world.getPersistentDataContainer().has(mark)),
                "there is a pad although " + feature + " was off");
        space("enable " + feature);
        built(() -> isFinished(world, mark), "no finished pad");
        int[] pad = onServer(() -> world.getPersistentDataContainer().get(mark, PersistentDataType.INTEGER_ARRAY));
        // The pad of Mars lies north of the middle of its station
        Location middle = new Location(world, pad[0], pad[1], pad[2] - (block == null ? 0 : 10));
        isTrue(at(middle, () -> middle.getBlock().getType()) == Material.SEA_LANTERN, "no light in the middle");
        isTrue(at(middle, () -> world.getHighestBlockYAt(middle)) == pad[1], "something stands on the pad");
        if (block == null) return;
        Location bed = new Location(world, pad[0] - 6, pad[1] + 1, pad[2] + 18);
        String found = at(bed, () -> bed.getBlock().getType().getKey().getKey());
        isTrue(found.equals(block), "no station: " + found);
    }

    /** It starts in the wall of the lab in the east, see TunnelBlueprint. */
    private void tunnel() throws Exception {
        World world = Objects.requireNonNull(onServer(() -> world("test_moon")));
        NamespacedKey mark = new NamespacedKey("cyberente", "station_tunnel");
        built(() -> isFinished(world, mark), "no finished tunnel");
        int[] station = onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", "moon_station"), PersistentDataType.INTEGER_ARRAY));
        Location door = new Location(world, station[0] + 39, station[1] + 1, station[2]);
        Material found = at(door, () -> door.getBlock().getType());
        isTrue(found == Material.IRON_DOOR, "no door: " + found);
    }

    private void marsOre() throws Exception {
        PlanetOre ore = PlanetOre.MARS_ORE;
        isTrue(count("test_mars", ore) > 0, "no ore on Mars");
        isTrue(count("test_moon", ore) == 0, "ore of Mars on the moon");
        isTrue(count("test_moon", PlanetOre.MOON_CRYSTAL) > 0, "no crystals on the moon");
        isTrue(extraItems().ids().contains(ore.id()), "no item for /give");
    }

    /** In some chunks away from the stations. */
    private int count(String name, PlanetOre ore) throws Exception {
        World world = Objects.requireNonNull(world(name));
        int found = 0;
        for (int chunk = 20; chunk < 24; chunk++) {
            Location place = new Location(world, chunk << 4, 0, chunk << 4);
            ChunkSnapshot blocks = at(place, () -> place.getChunk().getChunkSnapshot());
            for (int index = 0; index < 256; index++) {
                for (int y = world.getMinHeight(); y < 100; y++) {
                    if (blocks.getBlockType(index & 15, y, index >> 4) == ore.material()) found++;
                }
            }
        }
        return found;
    }

    private void leader(String name, String mark, int x, int z, String person) throws Exception {
        World world = Objects.requireNonNull(onServer(() -> world(name)));
        int[] station = onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", mark), PersistentDataType.INTEGER_ARRAY));
        standsThere(new Location(world, station[0] + x + 0.5, station[1] + 1, station[2] + z + 0.5), person);
    }

    private void standsThere(Location place, String person) throws Exception {
        keepLoaded(place, true);
        eventually(
                () -> at(
                                place,
                                () -> nearby(place, Villager.class).stream()
                                        .filter(leader -> PlainTextComponentSerializer.plainText()
                                                .serialize(leader.customName())
                                                .startsWith(person))
                                        .count())
                        == 1,
                "no " + person + " in " + place.getWorld().getName());
        keepLoaded(place, false);
    }

    /** A full inventory: things of two runs, also in a bundle and a shulker box, between own ones of the same kind. */
    private boolean gear() {
        ItemStack own = ItemStack.of(Material.WHEAT, 7);
        ItemStack over = Gear.create(Material.WHEAT, "over", null, List.of(), null);
        ItemStack running = Gear.create(Material.WHEAT, "running", null, List.of(), null);
        isTrue(!Gear.isGear(own) && !own.isSimilar(over) && !over.isSimilar(running), "they are all the same");

        ItemStack bundle = ItemStack.of(Material.BUNDLE);
        bundle.setData(DataComponentTypes.BUNDLE_CONTENTS, BundleContents.bundleContents(List.of(over, own, running)));
        ItemStack box = ItemStack.of(Material.SHULKER_BOX);
        box.setData(
                DataComponentTypes.CONTAINER,
                ItemContainerContents.containerContents(List.of(own, over, bundle, running)));

        Inventory inventory = getServer().createInventory(null, 27);
        for (int slot = 0; slot < inventory.getSize(); slot++) inventory.setItem(slot, own);
        inventory.setItem(3, over);
        inventory.setItem(4, running);
        inventory.setItem(5, box);
        GearSweep.sweep(inventory, "over"::equals);

        isTrue(inventory.getItem(3) == null, "it is still there");
        isTrue(running.equals(inventory.getItem(4)), "the one of the other run is gone");
        for (int slot = 6; slot < inventory.getSize(); slot++) {
            isTrue(own.equals(inventory.getItem(slot)), "own things are gone");
        }
        List<ItemStack> inBox = Objects.requireNonNull(inventory.getItem(5))
                .getData(DataComponentTypes.CONTAINER)
                .contents();
        isTrue(
                inBox.get(0).equals(own)
                        && inBox.get(1).isEmpty()
                        && inBox.get(3).equals(running),
                "box: " + inBox);
        List<ItemStack> inBundle =
                inBox.get(2).getData(DataComponentTypes.BUNDLE_CONTENTS).contents();
        isTrue(inBundle.equals(List.of(own, running)), "bundle: " + inBundle);

        List<ItemStack> drops = new ArrayList<>(List.of(own, over, bundle, own));
        GearSweep.sweep(drops, "over"::equals);
        isTrue(drops.size() == 3 && drops.get(0) == own && drops.get(2) == own, "drops: " + drops);

        ItemStack before = inventory.getItem(5);
        isTrue(GearSweep.without(before, "over"::equals) == before, "it was changed for nothing");
        return true;
    }

    /** Each one only takes air, keeps what a player has built there, and leaves everything as it was. */
    private void sites(String name) throws Exception {
        World world = Objects.requireNonNull(onServer(() -> world(name)));
        // Beside the station, wherever it stands: its wings grow later and do not take built ground
        String mark = name.equals("test_mars") ? "landing_pad" : "moon_station";
        int[] station = onServer(() -> world.getPersistentDataContainer()
                .get(new NamespacedKey("cyberente", mark), PersistentDataType.INTEGER_ARRAY));
        int half = 8;
        Location place = new Location(
                world, (station[0] + SITES_DISTANCE & ~15) + half, 0, (station[2] + SITES_DISTANCE & ~15) + half);
        // Making it can take longer than a step may
        CompletableFuture<Chunk> loading = world.getChunkAtAsync(place);
        eventually(loading::isDone, "the chunk is missing");
        at(place, () -> {
            // Something built all over the chunk, only a corner is free
            Chunk chunk = place.getChunk();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    if (x > 6 || z > 6)
                        top(chunk, x, z).getRelative(BlockFace.UP).setType(Material.OAK_PLANKS);
                }
            }
            for (Site site : Site.values()) {
                List<String> before = blocks(chunk);
                Block middle = SiteBlocks.raise(site, place);
                List<String> with = blocks(chunk);
                isTrue(!before.equals(with), site + " is not there");
                for (int index = 0; index < before.size(); index++) {
                    boolean kept = before.get(index).equals(with.get(index));
                    isTrue(kept || before.get(index).equals("AIR"), site + " replaced " + before.get(index));
                }
                isTrue(SiteBlocks.find(site, chunk).equals(Optional.of(middle)), site + " is not known");
                isTrue(SiteBlocks.raise(site, place).equals(middle), site + " is there twice");
                isTrue(blocks(chunk).equals(with), site + " changed");
                SiteBlocks.clear(site, chunk);
                isTrue(blocks(chunk).equals(before), site + " left something");
                isTrue(SiteBlocks.find(site, chunk).isEmpty(), site + " is still known");
            }
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    Block top = top(chunk, x, z);
                    if (top.getType() == Material.OAK_PLANKS) top.setType(Material.AIR);
                }
            }
            return true;
        });
    }

    private static Block top(Chunk chunk, int x, int z) {
        return chunk.getWorld().getHighestBlockAt(chunk.getX() * 16 + x, chunk.getZ() * 16 + z);
    }

    /** Everything around the surface, on Mars it is far below the one of the moon. */
    private static List<String> blocks(Chunk chunk) {
        ChunkSnapshot blocks = chunk.getChunkSnapshot();
        List<String> all = new ArrayList<>();
        for (int index = 0; index < 256; index++) {
            for (int y = -60; y < 160; y++) {
                Material type = blocks.getBlockType(index & 15, y, index >> 4);
                all.add(type.isAir() ? "AIR" : type.name());
            }
        }
        return all;
    }

    private boolean isFinished(World world, NamespacedKey mark) throws Exception {
        int[] pad = onServer(() -> world.getPersistentDataContainer().get(mark, PersistentDataType.INTEGER_ARRAY));
        return pad != null && pad[4] != 0;
    }

    static Marker spawnRoot(Location place, String model) {
        return place.getWorld()
                .spawn(
                        place,
                        Marker.class,
                        marker -> marker.getPersistentDataContainer().set(CAR_MODEL, PersistentDataType.STRING, model));
    }

    /** Two blocks deep, with walls of glass. */
    private static boolean fillBasin(Block middle) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean isWall = Math.abs(x) == 3 || Math.abs(z) == 3;
                middle.getRelative(x, -1, z).setType(Material.STONE);
                for (int y = 0; y < 2; y++) {
                    middle.getRelative(x, y, z).setType(isWall ? Material.GLASS : Material.WATER);
                }
            }
        }
        return true;
    }

    private double seatHeight(Location place) throws Exception {
        return at(
                place,
                () -> nearby(place, Pig.class).stream()
                        .mapToDouble(Entity::getY)
                        .findFirst()
                        .orElse(Double.NEGATIVE_INFINITY));
    }

    void removeCar(Location place) throws Exception {
        at(place, () -> {
            nearby(place, Marker.class).forEach(Entity::remove);
            return true;
        });
        eventually(() -> seats(place) == 0 && roots(place) == 0, "something is left");
    }

    private List<String> packModels(Location place) throws Exception {
        return at(
                place,
                () -> nearby(place, ItemDisplay.class).stream()
                        .map(display -> String.valueOf(
                                display.getItemStack().getItemMeta().getItemModel()))
                        .toList());
    }

    void space(String arguments) throws Exception {
        onServer(() -> getServer().dispatchCommand(getServer().getConsoleSender(), "space features " + arguments));
        // Folia runs on with the players meanwhile, so wait until the tick with the switch is over
        if (FOLIA) onServer(() -> null);
    }

    int seats(Location place) throws Exception {
        return at(place, () -> nearby(place, Pig.class).size());
    }

    int roots(Location place) throws Exception {
        return at(place, () -> nearby(place, Marker.class).size());
    }

    void keepLoaded(Location place, boolean isLoaded) throws Exception {
        onServer(() -> {
            place.getWorld().setChunkForceLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4, isLoaded);
            return true;
        });
    }

    /** Like {@link #onServer}, on the region of a place (Folia). */
    <T> T at(Location place, Callable<T> action) throws Exception {
        return await(start(place, action));
    }

    /** Like {@link #at}, without waiting: for many places at once. */
    <T> CompletableFuture<T> start(Location place, Callable<T> action) {
        CompletableFuture<T> result = new CompletableFuture<>();
        getServer().getRegionScheduler().execute(this, place, () -> complete(result, action));
        return result;
    }

    static <T extends Entity> Collection<T> nearby(Location place, Class<T> type) {
        return place.getWorld().getNearbyEntitiesByType(type, place, 4);
    }
    // endregion

    /** A marked cow that is loaded in a moon world strolls no more, it has the moonwalk instead. */
    private void moonwalk() throws Exception {
        World moon = Objects.requireNonNull(onServer(() -> world("test_moon")));
        // The namespace of everything in the worlds, see SpaceKeys
        NamespacedKey marker = new NamespacedKey("cyberente", "moon_cow");
        // Cows start by chance: with several of them one soon does
        onServer(() -> {
            // Entities only get their tasks in chunks that tick, also where the cows glide to
            forceMoonChunks(moon, true);
            return null;
        });
        Location middle = new Location(moon, 8, 0, 8);
        List<Cow> cows = at(middle, () -> {
            Location place = moon.getHighestBlockAt(middle).getLocation().add(0.5, 1, 0.5);
            List<Cow> spawned = new ArrayList<>();
            while (spawned.size() < 8) {
                Cow fresh = moon.spawn(
                        place,
                        Cow.class,
                        cow -> cow.getPersistentDataContainer().set(marker, PersistentDataType.BOOLEAN, true));
                // Only one in four walks backwards, chosen by the id
                if (Math.floorMod(fresh.getUniqueId().hashCode(), 4) == 0) spawned.add(fresh);
                else fresh.remove();
            }
            new EntitiesLoadEvent(place.getChunk(), List.copyOf(spawned)).callEvent();
            return spawned;
        });
        Cow cow = cows.getFirst();
        GoalKey<Cow> walk = GoalKey.of(Cow.class, new NamespacedKey("cyberente", "moonwalk"));
        eventually(() -> at(middle, () -> getServer().getMobGoals().hasGoal(cow, walk)), "no moonwalk");
        List<String> goals = at(
                middle,
                () -> getServer().getMobGoals().getAllGoals(cow).stream()
                        .map(goal -> goal.getKey().getNamespacedKey().getKey())
                        .toList());
        isTrue(goals.stream().noneMatch(goal -> goal.contains("random_stroll")), "still strolls: " + goals);
        // Every cow is looked at, as that keeps it awake
        eventually(
                () -> at(
                        middle,
                        () -> cows.stream()
                                        .filter(SpaceServerTest::glidesBackwards)
                                        .count()
                                > 0),
                "does not walk backwards");
        at(middle, () -> {
            cows.forEach(Cow::remove);
            return null;
        });
        onServer(() -> {
            forceMoonChunks(moon, false);
            return null;
        });
    }

    private static void forceMoonChunks(World moon, boolean forced) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) moon.setChunkForceLoaded(x, z, forced);
        }
    }

    /** Whether the cow moves now and looks the other way. Without players near by only new animals are awake. */
    private static boolean glidesBackwards(Cow cow) {
        cow.setTicksLived(1);
        Vector way = cow.getVelocity().setY(0);
        if (way.length() < 0.03) return false;
        Vector view = cow.getLocation().getDirection().setY(0);
        return view.normalize().dot(way.normalize()) < -0.9;
    }

    static String config() throws IOException {
        return Files.readString(Path.of("plugins", "CyberEnte-Space", "config.json"));
    }

    private void generates(String type) throws Exception {
        String name = "test_" + type.toLowerCase();
        World world = onServer(() ->
                FOLIA ? world(name) : getServer().createWorld(new WorldCreator(name).generator("CyberEnte:" + type)));
        isTrue(Objects.requireNonNull(world).getGenerator() != null, "vanilla terrain");
        int height = at(new Location(world, 0, 0, 0), () -> world.getHighestBlockYAt(0, 0));
        isTrue(height > world.getMinHeight(), "no ground");
    }

    /** Nothing floats where no player is, unless the chunk is forced. */
    static void load(SpaceServerTest server, Location place, boolean isForced) throws Exception {
        server.onServer(() -> {
            place.getWorld().setChunkForceLoaded(place.getBlockX() >> 4, place.getBlockZ() >> 4, isForced);
            return true;
        });
    }

    /** How many texts with these words float close to a place. */
    static int labels(SpaceServerTest server, Location place, String words) throws Exception {
        return server.at(place, () -> (int) place.getNearbyEntitiesByType(TextDisplay.class, 2.5).stream()
                .map(display -> PlainTextComponentSerializer.plainText().serialize(display.text()))
                .filter(text -> text.contains(words))
                .count());
    }
}
