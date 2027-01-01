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
package de.datenente.cyberente.space.town.residents;

import de.datenente.cyberente.space.SpaceKeys;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;

/**
 * What a duck looks like: models of the resource pack at the same place, all in the same frame. The names are in {@code
 * docs/features/duck-town.md}.
 *
 * @param bedrockName of the model that has all of it at once, in its colors: Bedrock can not color items
 */
public record DuckLook(List<Layer> layers, String bedrockName) {

    /** Clothes over the body. */
    public enum Outfit {
        MARKET("market"),
        HARBOUR("harbour"),
        MAYOR("mayor"),
        BANKER("banker"),
        STRAW_HAT("straw_hat"),
        KERCHIEF("kerchief"),
        KNIT_CAP("knit_cap"),
        SHAWL("shawl");

        private final String model;

        Outfit(String model) {
            this.model = model;
        }

        private Layer layer(List<Color> colors) {
            return new Layer("duck/outfit/" + this.model, colors);
        }

        private String with(Plumage plumage) {
            return this.model + "_" + plumage.name().toLowerCase(Locale.ROOT);
        }
    }

    /** @param colors for {@code custom_model_data} */
    public record Layer(String model, List<Color> colors) {}

    private static final String CHICK = "chick";
    private static final String BODY = "duck/body";

    /** The pack divides by it to find the frame. */
    private static final float FRAMES = 16f;

    public DuckLook {
        layers = List.copyOf(layers);
    }

    /** A figure with a model of its own. */
    static DuckLook whole(String model) {
        return new DuckLook(List.of(new Layer("duck/" + model, List.of())), model);
    }

    /** With the usual color of the clothes. */
    static DuckLook dressed(Plumage plumage, Outfit outfit) {
        return new DuckLook(List.of(new Layer(BODY, plumage.colors()), outfit.layer(List.of())), outfit.with(plumage));
    }

    /** @param cloth color of the kerchief, the cap or the shawl */
    static DuckLook dressed(Plumage plumage, Outfit outfit, int cloth) {
        return new DuckLook(
                List.of(new Layer(BODY, plumage.colors()), outfit.layer(List.of(Color.fromRGB(cloth)))),
                "%s_%06x".formatted(outfit.with(plumage), cloth));
    }

    /** Small, without clothes. */
    static DuckLook chick(Down down) {
        return new DuckLook(
                List.of(new Layer("duck/" + CHICK, down.colors())),
                CHICK + "_" + down.name().toLowerCase(Locale.ROOT));
    }

    /** The items of a layer, by frame. Not shared: the server changes nothing on them, but copies them for each display. */
    static List<ItemStack> frames(Layer layer) {
        List<ItemStack> frames = new ArrayList<>();
        for (int frame = 0; frame < DuckAnimation.FRAMES; frame++) frames.add(item(layer, frame));
        return List.copyOf(frames);
    }

    private static ItemStack item(Layer layer, int frame) {
        ItemStack item = model(layer.model());
        item.editMeta(meta -> {
            CustomModelDataComponent data = meta.getCustomModelDataComponent();
            data.setFloats(List.of(frame / FRAMES));
            data.setColors(layer.colors());
            meta.setCustomModelDataComponent(data);
        });
        return item;
    }

    /** For an armor stand that Bedrock players see. */
    ItemStack bedrockModel() {
        return model("duck/bedrock/" + this.bedrockName);
    }

    static ItemStack marker(String name) {
        return model("town/marker/" + name);
    }

    private static ItemStack model(String name) {
        ItemStack item = ItemStack.of(Material.PAPER);
        item.editMeta(meta -> meta.setItemModel(SpaceKeys.of(name)));
        return item;
    }
}
