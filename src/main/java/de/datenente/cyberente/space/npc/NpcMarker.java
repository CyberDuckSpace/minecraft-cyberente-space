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
package de.datenente.cyberente.space.npc;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.npc.PackPictures.Picture;
import de.datenente.cyberente.updater.Version;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * What floats over the head of somebody who does something for players, people and ducks alike, and over blocks: {@code
 * cyberente:town/marker/<name>} in the resource pack.
 */
public enum NpcMarker {
    /** Sells: a stall. */
    SHOP(Since.TOWN),
    /** Hands out missions: a notice. */
    MISSIONS(Since.TOWN),
    /** Repairs and builds: a wrench. */
    WORKSHOP(Since.TOWN),
    /** A coin with a duck. */
    BANK(Since.TOWN),
    /** An anchor. */
    HARBOUR(Since.TOWN),
    /** Shows the town: a pennant. */
    GUIDE(Since.TOWN),
    /** Buys from players: a sack of coins. */
    SELL(Since.STATIONS),
    /** Sells flags: two of them. */
    FLAGS(Since.STATIONS),
    /** Leads to the Lucky Block islands: the block. */
    LUCKY(Since.STATIONS),
    /** Leads to the random recipes: a colorful crafting table. */
    RECIPES(Since.STATIONS),
    /** Leads to the races: a checkered flag. */
    RACES(Since.STATIONS),
    /** Opens the auction house: a hammer. */
    AUCTION(Since.STATIONS),
    /** Over a chest with the own storage: a padlock. */
    STORAGE(Since.BLOCKS),
    /** Over the chest of a station: two people. */
    STATION_CHEST(Since.BLOCKS),
    /** Over a loading crate: an arrow, it goes on a journey. */
    CRATE(Since.BLOCKS),
    /** Over an upgrade bench: an arrow up. */
    BENCH(Since.BLOCKS);

    /** The first packs that have them on Java and on Bedrock. */
    private static final class Since {

        private static final Version TOWN = Version.of(6, 7, 0);
        private static final Version STATIONS = Version.of(7, 1, 0);
        private static final Version BLOCKS = Version.of(7, 2, 0);
    }

    private static final String FOLDER = "town/marker/";

    private final Version since;

    NpcMarker(Version since) {
        this.since = since;
    }

    /** The first pack that has it; with an older one it would be a broken model. */
    Version since() {
        return this.since;
    }

    boolean isIn(Version pack) {
        return pack.compareTo(this.since) >= 0;
    }

    /** In the folder of the models. */
    String model() {
        return FOLDER + name().toLowerCase(Locale.ROOT);
    }

    /** For windows. */
    public Picture picture(Material otherwise) {
        return new Picture(model(), this.since, otherwise);
    }

    ItemStack item() {
        ItemStack item = ItemStack.of(Material.PAPER);
        item.editMeta(meta -> meta.setItemModel(SpaceKeys.of(model())));
        return item;
    }
}
