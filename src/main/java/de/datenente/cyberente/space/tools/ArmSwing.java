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
package de.datenente.cyberente.space.tools;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.item.SwingAnimation;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemStack;

/**
 * How an arm swings with an item. Minecraft 26.2 has one component for it and 26.3 two others, so they are looked up by name instead of
 * using the constants, which only exist in one of the versions.
 */
public final class ArmSwing {

    private static final List<String> NAMES = List.of("swing_animation", "attack_animation", "interact_animation");

    private ArmSwing() {}

    /** The components this server has for it. */
    public static List<DataComponentType> types() {
        return valued().map(DataComponentType.class::cast).toList();
    }

    /** From now on the arm rests. */
    public static void stop(ItemStack item) {
        valued().forEach(type ->
                item.setData(type, SwingAnimation.swingAnimation().type(SwingAnimation.Animation.NONE)));
    }

    @SuppressWarnings("unchecked")
    private static Stream<DataComponentType.Valued<SwingAnimation>> valued() {
        return NAMES.stream()
                .map(NamespacedKey::minecraft)
                .map(Registry.DATA_COMPONENT_TYPE::get)
                .filter(Objects::nonNull)
                .map(type -> (DataComponentType.Valued<SwingAnimation>) type);
    }
}
