package de.datenente.cyberente.space.town.build;

import java.util.List;
import java.util.Map;

/** The funny shops of the town: each has a huge sign on its roof. */
enum Shop {
    BAKERY(
            "orange",
            "town.build.sign-bakery",
            "hay_block[axis=y]",
            2,
            new Picture(
                    List.of(
                            "..BSB.BSB..",
                            ".BB.BBB.BB.",
                            "SB...B...BS",
                            "B...BSB...B",
                            "BS.BB.BB.SB",
                            ".BBS...SBB.",
                            "..BB...BB..",
                            "...BSBSB..."),
                    Map.of('B', "orange_terracotta", 'S', "white_concrete")),
            new Picture(
                    List.of(
                            "..BBB.BBB..",
                            ".BB.BBB.BB.",
                            "BB...B...BB",
                            "B...BBB...B",
                            "BB.BB.BB.BB",
                            ".BBB...BBB.",
                            "..BB...BB..",
                            "...BBBBB..."),
                    Map.of('B', "orange_terracotta"))),
    HAIRDRESSER(
            "magenta",
            "town.build.sign-hairdresser",
            "white_wool",
            3,
            new Picture(
                    List.of(
                            "I.......I",
                            "II.....II",
                            ".II...II.",
                            "..II.II..",
                            "...IGI...",
                            ".RRR.RRR.",
                            "RR.R.R.RR",
                            "R..R.R..R",
                            ".RR...RR."),
                    Map.of('I', "iron_block", 'G', "gold_block", 'R', "red_concrete"))),
    BOOTS(
            "light_blue",
            "town.build.sign-boots",
            "slime_block",
            1,
            boot("YYY", "YYY"),
            boot("Y.Y", "Y.Y"),
            boot("YYY", "YYY"));

    private final String awning;
    private final String text;
    private final String goods;
    private final int posts;
    private final List<Picture> sign;

    /**
     * @param awning the colour of its stripes
     * @param text the key of what is written over the door
     * @param goods what lies in the windows
     * @param posts what carries the sign on the roof is this far from the middle
     * @param sign its layers from the front to the back
     */
    Shop(String awning, String text, String goods, int posts, Picture... sign) {
        this.awning = awning;
        this.text = text;
        this.goods = goods;
        this.posts = posts;
        this.sign = List.of(sign);
    }

    /** One of three layers, open at the top. */
    private static Picture boot(String rim, String leg) {
        return new Picture(
                List.of(
                        "." + rim.replace('Y', 'W') + "...",
                        "." + leg + "...",
                        "." + leg + "...",
                        ".YYY...",
                        ".YYYYY.",
                        ".YYYYYY",
                        ".BBBBBB"),
                Map.of('W', "white_concrete", 'Y', "yellow_concrete", 'B', "black_concrete"));
    }

    String awning() {
        return this.awning;
    }

    String text() {
        return this.text;
    }

    String goods() {
        return this.goods;
    }

    int posts() {
        return this.posts;
    }

    List<Picture> sign() {
        return this.sign;
    }
}
