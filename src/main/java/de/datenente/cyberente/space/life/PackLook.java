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
package de.datenente.cyberente.space.life;

import de.datenente.cyberente.space.SpaceKeys;
import de.datenente.cyberente.space.guns.LaserGun;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;

/**
 * Items creatures wear. The resource pack knows them by a name and draws something nicer. Without the pack, with an old one
 * and on Bedrock they are what the material is, so nobody ever sees a missing texture.
 */
public final class PackLook {

    /** On the body of a moon cow, over white concrete. */
    public static final String COW_SUIT = "cow_suit";

    static final String RAIDER_HELMET = "raider_helmet";
    static final String LEADER_HELMET = "raider_leader_helmet";
    static final String BOULDER_HEAD = "boulder_head";
    static final String LASER_GUN = LaserGun.ID;

    private PackLook() {}

    public static ItemStack of(Material material, String name) {
        ItemStack item = ItemStack.of(material);
        item.editMeta(meta -> {
            CustomModelDataComponent look = meta.getCustomModelDataComponent();
            look.setStrings(List.of(SpaceKeys.of(name).asString()));
            meta.setCustomModelDataComponent(look);
        });
        return item;
    }
}
