package de.datenente.cyberente.space.town.build;

import de.datenente.cyberente.space.planets.PlanetBase.Spot;
import de.datenente.cyberente.space.moon.station.Area;
import de.datenente.cyberente.space.moon.station.BlockPos;
import de.datenente.cyberente.space.moon.station.PadPlaces;
import de.datenente.cyberente.space.town.TownLayout;
import de.datenente.cyberente.space.town.TownLayout.Kind;
import de.datenente.cyberente.space.town.build.HouseKit.Style;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.bukkit.block.BlockFace;

/**
 * Quakenburg: the pond in the middle, the town hall in the north, the market in the west, the harbour in the east, the workshop in
 * the north-east, and houses in between. Always the same, so a build that was interrupted can go on.
 *
 * @param blocks relative to the middle and the ground, as block data
 * @param signs where one of the blocks is a sign, with the key of its text
 * @param padFloors blocks of the ground that can become a charging pad, the best first: beside the workshop, on no way and not
 *     where somebody stands
 */
public record TownBlueprint(
        Map<BlockPos, String> blocks, TownLayout layout, Map<BlockPos, String> signs, List<BlockPos> padFloors) {

    /** Of the flat ground, everything is on it. */
    public static final int RADIUS = 50;

    public static final Area GROUND = Area.circle(RADIUS);

    /** Where the road from the station may arrive. */
    public static final List<String> GATES = List.of("gate_south", "gate_west", "gate_north", "gate_east");

    /** Where players appear: they see the pond with the town hall behind it. */
    public static final String ARRIVAL = "arrival";

    /** Of the charging pad to ways and spots: the ducks pass by without stepping on it. */
    private static final double PAD_DISTANCE = 1.5;

    /** @param crossing the spot of the street in front of it */
    private record House(int x, int z, BlockFace front, String crossing, Style style) {}

    private static final List<House> HOUSES = List.of(
            // South-west, along the lane to the market
            shop(-10, 21, BlockFace.NORTH, "way_sw1", "yellow_concrete", "spruce", "brick", 2, Shop.BAKERY),
            house(-20, 21, BlockFace.NORTH, "way_sw2", "light_blue_concrete", "dark_oak", "deepslate_tile", 3, HouseShape.LEANING_RIGHT),
            house(-30, 21, BlockFace.NORTH, "way_sw3", "pink_concrete", "oak", "dark_prismarine", 2, HouseShape.STRAIGHT),
            // South-east, along the lane to the harbour
            house(10, 21, BlockFace.NORTH, "way_se1", "lime_concrete", "dark_oak", "red_nether_brick", 3, HouseShape.STRAIGHT),
            house(20, 21, BlockFace.NORTH, "way_se2", "white_concrete", "mangrove", "warped", 2, HouseShape.POINTED),
            shop(30, 21, BlockFace.NORTH, "way_se3", "orange_concrete", "spruce", "deepslate_tile", 3, Shop.BOOTS),
            // Along the street to the south
            house(-8, 31, BlockFace.EAST, "way_s2", "magenta_terracotta", "dark_oak", "purpur", 3, HouseShape.SLOPING_LEFT),
            house(8, 31, BlockFace.WEST, "way_s2", "yellow_terracotta", "oak", "prismarine_brick", 2, HouseShape.STRAIGHT),
            house(-8, 42, BlockFace.EAST, "way_s3", "cyan_terracotta", "spruce", "mangrove", 2, HouseShape.TOP_HEAVY),
            house(8, 42, BlockFace.WEST, "way_s3", "red_concrete", "birch", "deepslate_brick", 3, HouseShape.POINTED),
            // North-west, between the market and the town hall
            shop(-18, -21, BlockFace.SOUTH, "way_nw1", "light_blue_terracotta", "spruce", "brick", 3, Shop.HAIRDRESSER),
            house(-28, -21, BlockFace.SOUTH, "way_nw2", "yellow_concrete", "dark_oak", "dark_prismarine", 2, HouseShape.LEANING_RIGHT),
            house(-37, -21, BlockFace.SOUTH, "way_nw3", "white_concrete", "dark_oak", "crimson", 3, HouseShape.SLOPING_RIGHT),
            house(-18, -32, BlockFace.SOUTH, "way_nn1", "pink_concrete", "spruce", "deepslate_tile", 3, HouseShape.POINTED),
            house(-28, -32, BlockFace.SOUTH, "way_nn2", "lime_terracotta", "oak", "brick", 3, HouseShape.LEANING_LEFT));

    private static final int[][] HIDEOUTS = {
        {15, 27}, {-15, 27}, {-26, 30}, {-14, 38}, {15, 37}, {25, 29}, {-44, 8}, {-45, -9}, {-23, -38}, {0, -38}, {25, -37},
        {43, -17}
    };

    private static House house(
            int x,
            int z,
            BlockFace front,
            String crossing,
            String wall,
            String wood,
            String roof,
            int upper,
            HouseShape shape) {
        return new House(x, z, front, crossing, new Style(wall, wood, roof, upper, shape, null));
    }

    private static House shop(
            int x,
            int z,
            BlockFace front,
            String crossing,
            String wall,
            String wood,
            String roof,
            int upper,
            Shop shop) {
        return new House(x, z, front, crossing, new Style(wall, wood, roof, upper, HouseShape.STRAIGHT, shop));
    }

    public static TownBlueprint create() {
        TownDraft town = new TownDraft(RADIUS);
        PondKit.addTo(town);
        Streets.addTo(town);
        crossings(town);
        int number = 1;
        for (House house : HOUSES) {
            HouseKit.addTo(new Plot(town, house.x(), house.z(), house.front()), house.style(), number);
            town.walk("door_" + number, house.crossing());
            number++;
        }
        TownHallKit.addTo(town, number++);
        WorkshopKit.addTo(town, number++);
        HarbourKit.addTo(town, number);
        town.walk("door_" + number, "way_quay_n");
        MarketKit.addTo(town);
        ways(town);
        for (int i = 0; i < HIDEOUTS.length; i++) {
            town.spot("hide_" + (i + 1), Kind.HIDE, HIDEOUTS[i][0], 1, HIDEOUTS[i][1], BlockFace.SOUTH);
        }
        CableCar.addTo(town);
        TownLife.addTo(town);
        TubePost.addTo(town);
        Greenery.addTo(town);
        return new TownBlueprint(town.blocks(), inOrderOfTheTour(town.layout()), town.signs(), padFloors(town));
    }

    /** Where the upgrade bench can stand in the workshop, the best place first. */
    public static List<Spot> benches() {
        return WorkshopKit.BENCHES;
    }

    private static List<BlockPos> padFloors(TownDraft town) {
        BlockPos workshop = town.layout().spot("workshop").orElseThrow().feet();
        return PadPlaces.near(town.blocks(), workshop, List.of()).stream()
                .filter(floor -> !town.isNearWay(floor.x(), floor.z(), PAD_DISTANCE))
                // The nearest place on the street before the nearest one on the lawn
                .sorted(Comparator.comparing(
                        floor -> town.at(floor.x(), floor.y(), floor.z()).startsWith("grass_block")))
                .toList();
    }

    // region Ways
    private static void crossings(TownDraft town) {
        town.spot("tour_pond", Kind.TOUR, 3, 1, 12, BlockFace.NORTH);
        town.spot("bank", Kind.BANK, 7, 1, -19, BlockFace.SOUTH);
        town.spot(ARRIVAL, Kind.CROSSING, 0, 1, 19, BlockFace.NORTH);
        town.crossing("way_pond_s", 0, 12);
        town.crossing("way_pond_sw", -11, 9);
        town.crossing("way_pond_wsw", -15, 5);
        town.crossing("way_pond_w", -16, 0);
        town.crossing("way_pond_wnw", -15, -5);
        town.crossing("way_pond_nw", -11, -9);
        town.crossing("way_pond_n", 0, -12);
        town.crossing("way_pond_ne", 11, -9);
        town.crossing("way_pond_se", 11, 9);
        for (int i = 0; i < Streets.BRIDGES.length; i++) {
            int x = Streets.BRIDGES[i];
            town.crossing("way_bridge" + (i + 1) + "_n", x, -7);
            town.spot("way_bridge" + (i + 1), Kind.CROSSING, x, 4, 0, BlockFace.EAST);
            town.crossing("way_bridge" + (i + 1) + "_s", x, 7);
        }
        town.crossing("way_s1", 0, 15);
        town.crossing("way_s2", 0, 31);
        town.crossing("way_s3", 0, 42);
        town.crossing("way_sw1", -10, 15);
        town.crossing("way_sw2", -20, 15);
        town.crossing("way_sw3", -29, 15);
        town.crossing("way_se1", 10, 15);
        town.crossing("way_se2", 20, 15);
        town.crossing("way_se3", 31, 15);
        town.crossing("way_nw0", -12, -15);
        town.crossing("way_nw1", -18, -15);
        town.crossing("way_nw2", -29, -15);
        town.crossing("way_nw3", -37, -15);
        town.crossing("way_nn0", -12, -26);
        town.crossing("way_nn1", -18, -26);
        town.crossing("way_nn2", -28, -26);
        town.crossing("way_n1", 12, -15);
        town.crossing("way_n2", 12, -20);
        town.crossing("way_ne", 25, -12);
        town.crossing("way_quay_nw", 24, -10);
        town.crossing("way_quay_n", 35, -10);
        town.crossing("way_quay_ne", 46, -10);
        town.crossing("way_quay_e", 46, 0);
        town.crossing("way_quay_se", 45, 10);
        town.crossing("way_quay_s", 31, 10);
        town.crossing("way_quay_sw", 24, 10);
        town.crossing("gate_south", 0, 49);
        town.crossing("gate_west", -49, 0);
        town.crossing("gate_north", 12, -48);
        town.crossing("gate_east", 49, 0);
    }

    private static void ways(TownDraft town) {
        // Around the pond and over both bridges
        town.walk("way_pond_s", "way_pond_sw", "way_pond_wsw", "way_pond_w", "way_pond_wnw", "way_pond_nw", "way_pond_n", "way_pond_ne", "way_bridge1_n");
        town.walk("way_bridge1_n", "way_bridge1", "way_bridge1_s", "way_pond_se", "tour_pond", "way_pond_s", "jetty_1");
        town.walk("way_bridge2_n", "way_bridge2", "way_bridge2_s");
        town.walk("way_bridge1_n", "way_bridge2_n", "way_quay_nw");
        town.walk("way_bridge1_s", "way_bridge2_s", "way_quay_sw");
        town.walk("way_pond_w", "jetty_2");
        // South
        town.walk("way_pond_s", "way_s1", ARRIVAL, "way_s2", "way_s3", "gate_south");
        town.walk("way_s1", "way_sw1", "way_sw2", "way_sw3", "way_market_s2");
        town.walk("way_s1", "way_se1", "way_se2", "way_se3", "way_quay_s");
        // West and north
        town.walk("way_pond_w", "tour_market");
        town.walk("way_market_w", "gate_west");
        town.walk("way_pond_n", "tour_hall", "way_nw0", "way_nw1", "way_nw2", "way_nw3");
        town.walk("tour_hall", "bank");
        town.walk("way_nw2", "way_market_n2");
        town.walk("way_nw0", "way_nn0", "way_nn1", "way_nn2");
        town.walk("tour_hall", "way_n1", "way_n2", "gate_north");
        town.walk("way_n2", "tour_workshop", "way_ne", "way_quay_nw");
        // Around the harbour
        town.walk("way_quay_nw", "harbour_1", "way_quay_n", "way_quay_ne", "way_quay_e", "gate_east");
        town.walk("way_quay_sw", "way_quay_s", "tour_harbour", "harbour_3", "way_quay_se", "harbour_2", "way_quay_e");
        town.walk("tour_harbour", "jetty_3");
        town.walk("repair_crane", "way_quay_e");
    }

    private static TownLayout inOrderOfTheTour(TownLayout layout) {
        List<String> tour = List.of("tour_pond", "tour_harbour", "tour_workshop", "tour_hall", "tour_market");
        List<TownLayout.Spot> spots = layout.spots().stream()
                .sorted(Comparator.comparingInt(spot -> tour.indexOf(spot.id())))
                .toList();
        return new TownLayout(layout.radius(), spots, layout.ways());
    }
    // endregion
}
