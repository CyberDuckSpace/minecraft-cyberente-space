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

import de.datenente.cyberente.menu.MenuIcon;
import de.datenente.cyberente.platform.BedrockPacks;
import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.updater.Version;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.object.ObjectContents;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Pictures of our resource pack that stand for something in windows, for everybody whose pack has them; others see an item of the game. */
public final class PackPictures {

    /**
     * @param model in the resource pack
     * @param since the first pack that has it; with an older one it would be a broken model
     * @param otherwise what everybody else sees, and lists as long as Core does not know the picture
     */
    public record Picture(String model, Version since, Material otherwise) {}

    private static final Key ITEMS = Key.key("items");

    /** Where the pack has the flat ones, see its {@code scripts/generate_menu_pictures.py}. */
    private static final String FLAT = "item/menu/";

    private final NpcViewers viewers;
    private final Predicate<Version> isInPack;
    private final BiPredicate<Player, Version> isOnBedrock;

    /**
     * @param isInPack whether the pack of the server is at least this version
     * @param isOnBedrock whether the pack that a Bedrock player got from Geyser is
     */
    public PackPictures(NpcViewers viewers, Predicate<Version> isInPack, BiPredicate<Player, Version> isOnBedrock) {
        this.viewers = viewers;
        this.isInPack = isInPack;
        this.isOnBedrock = isOnBedrock;
    }

    public PackPictures(NpcViewers viewers, Predicate<Version> isInPack, BedrockPacks packs) {
        this(
                viewers,
                isInPack,
                (player, since) -> packs.version(player.getUniqueId(), BedrockPacks.CYBERENTE)
                        .filter(version -> version.compareTo(since) >= 0)
                        .isPresent());
    }

    /** For a button. */
    public MenuIcon icon(Player player, Picture picture) {
        return sees(player, picture.since())
                ? new MenuIcon(picture.otherwise(), item(picture))
                : MenuIcon.of(picture.otherwise());
    }

    /** For a slot of a window, without a name. */
    public ItemStack item(Player player, Picture picture) {
        return sees(player, picture.since()) ? item(picture) : ItemStack.of(picture.otherwise());
    }

    /**
     * A text with the picture in front, for titles and lines of windows. Bedrock cannot draw pictures in texts, there and without
     * the pack it is only the text.
     */
    public Component text(Player player, Picture picture, Component text) {
        if (this.viewers.bedrock().test(player) || !sees(player, picture.since())) return text;
        Key sprite = SpaceKeys.of(FLAT + picture.model());
        Component drawn = Component.object(ObjectContents.sprite(ITEMS, sprite)).color(NamedTextColor.WHITE);
        return Component.textOfChildren(drawn, Component.space(), text);
    }

    private boolean sees(Player player, Version since) {
        if (this.viewers.bedrock().test(player)) return this.isOnBedrock.test(player, since);
        return this.viewers.seesSkin(player) && this.isInPack.test(since);
    }

    private static ItemStack item(Picture picture) {
        ItemStack item = ItemStack.of(Material.PAPER);
        item.editMeta(meta -> meta.setItemModel(SpaceKeys.of(picture.model())));
        return item;
    }
}
