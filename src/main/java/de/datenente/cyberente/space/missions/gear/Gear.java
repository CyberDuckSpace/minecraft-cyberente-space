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
package de.datenente.cyberente.space.missions.gear;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Things a mission hands out. They carry a mark with the run they are for, the {@code stageId} or {@code stepId} of an
 * {@link de.datenente.cyberente.space.missions.Assignment}, and are taken away when that is over: see {@link GearKeeper}.
 * What players own themselves never has the mark. Other parts of the plugin can lend things the same way, see {@link
 * #outsideRun}.
 */
public final class Gear {

    private static final NamespacedKey KEY = SpaceKeys.of("mission_gear");

    /** The mark of data storages from before there was one for everything. Same content. */
    private static final NamespacedKey OLD_KEY = SpaceKeys.of("probe_data");

    /** Runs that belong to no mission. */
    private static final String OUTSIDE = "outside:";

    private Gear() {}

    /** The beginning of runs that no mission knows: whoever hands out such things also takes them away again. */
    public static String outsideRun(String name) {
        return OUTSIDE + name;
    }

    static boolean isMissionRun(String run) {
        return !run.startsWith(OUTSIDE);
    }

    /**
     * @param name null for the name of the material
     * @param model null for the look of the material
     */
    public static ItemStack create(
            Material material,
            String run,
            @Nullable Component name,
            List<Component> lore,
            @Nullable NamespacedKey model) {
        ItemStack item = ItemStack.of(material);
        item.editMeta(meta -> {
            if (name != null) meta.displayName(upright(name));
            meta.lore(lore.stream().map(Gear::upright).toList());
            if (model != null) meta.setItemModel(model);
            meta.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, run);
        });
        return item;
    }

    /** The same item, but lent: what it is otherwise stays. */
    public static ItemStack lend(ItemStack item, String run) {
        ItemStack lent = item.clone();
        lent.editPersistentDataContainer(data -> data.set(KEY, PersistentDataType.STRING, run));
        return lent;
    }

    private static Component upright(Component text) {
        return text.decoration(TextDecoration.ITALIC, false);
    }

    /** What the item is for; empty for everything that no mission has handed out. */
    public static Optional<String> run(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return Optional.empty();
        return Stream.of(KEY, OLD_KEY)
                .map(key -> item.getPersistentDataContainer().get(key, PersistentDataType.STRING))
                .filter(Objects::nonNull)
                .findFirst();
    }

    /** Whether it is only lent: it can be neither sold nor used for anything else. */
    public static boolean isGear(@Nullable ItemStack item) {
        return run(item).isPresent();
    }

    /** Whether a run is one of this player. */
    static boolean isOf(String run, UUID player) {
        return run.startsWith(player.toString());
    }
}
