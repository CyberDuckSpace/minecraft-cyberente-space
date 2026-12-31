package de.datenente.cyberente.space.town.build;

import org.bukkit.block.BlockFace;

/** Turns a house into a shop: a striped awning instead of the beak, goods in the windows and the huge sign on the roof. */
final class ShopKit {

    /** The front layer of the sign on the roof. */
    private static final int SIGN_X = 3;

    private static final int AWNING_X = HouseKit.FRONT + 1;

    private ShopKit() {}

    static void addTo(Plot plot, Shop shop, HouseRoof roof) {
        for (int side = -HouseKit.HALF; side <= HouseKit.HALF; side++) {
            String color = side % 2 == 0 ? shop.awning() : "white";
            plot.set(AWNING_X, HouseKit.BEAM, side, color + "_wool");
        }
        plot.set(AWNING_X + 1, HouseKit.BEAM, 0, "air");
        plot.sign(AWNING_X, HouseKit.BEAM + 1, 0, "birch", BlockFace.EAST, shop.text());
        for (int side : new int[] {-2, 2}) plot.set(HouseKit.FRONT - 2, 1, side, shop.goods());
        bigSign(plot, shop, roof);
        plot.keepView(AWNING_X + 4, 0);
    }

    private static void bigSign(Plot plot, Shop shop, HouseRoof roof) {
        int bottom = roof.height(SIGN_X, 0) + 1;
        for (int layer = 0; layer < shop.sign().size(); layer++) {
            int x = SIGN_X - layer;
            shop.sign().get(layer).draw(plot, x, bottom);
            for (int side : new int[] {-shop.posts(), shop.posts()}) {
                for (int y = roof.height(x, side) + 1; y < bottom; y++) {
                    plot.add(x, y, side, "stripped_dark_oak_log[axis=y]");
                }
            }
        }
    }
}
