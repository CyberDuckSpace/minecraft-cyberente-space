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
package de.datenente.cyberente.space.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import de.datenente.cyberente.money.MoneyService;
import de.datenente.cyberente.space.TestMessages;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class ShopGuideTest {

    private static final ShopStation MOON = new ShopStation("moon");
    private static final ShopStation MARS = new ShopStation("mars");
    private static final String TOOL = "gravity_laser";

    private final MoneyService money = mock();
    private final ShopItems items = mock();
    private final Player player = mock();
    private final World world = mock();
    private List<ShopStation> stations = List.of(ShopStation.LOBBY, MOON);
    private boolean isOn = true;
    private boolean ownGoods = true;
    private boolean hasMoney = true;
    private Set<ShopStation> soldIn = Set.of(MOON);

    @BeforeEach
    void prepare() {
        when(this.player.hasPermission(anyString())).thenReturn(true);
        when(this.player.getWorld()).thenReturn(this.world);
        when(this.money.text(anyLong())).thenAnswer(call -> Component.text(call.getArgument(0) + " Coins"));
        when(this.items.create(any())).thenReturn(Optional.of(mock(ItemStack.class)));
    }

    private String where(String item) {
        ShopGuide guide = new ShopGuide(
                TestMessages.bundled(),
                () -> this.hasMoney ? Optional.of(this.money) : Optional.empty(),
                () -> List.of(new ShopGroup("Werkzeug", "paper", List.of(new ShopOffer(TOOL, 1, 150)), this.soldIn)),
                this.items,
                () -> this.isOn,
                () -> this.ownGoods,
                () -> Stream.of(this.stations.toArray(ShopStation[]::new)));
        // The rules of the moon need a server
        try (MockedStatic<ShopStation> place = mockStatic(ShopStation.class, CALLS_REAL_METHODS)) {
            place.when(() -> ShopStation.of(this.world)).thenReturn(ShopStation.LOBBY);
            return guide.whereToBuy(this.player, item)
                    .map(PlainTextComponentSerializer.plainText()::serialize)
                    .orElse("lent");
        }
    }

    @Test
    void saysStationAndPrice() {
        assertEquals("Shop in der " + name(MOON) + ", 150 Coins", where(TOOL));
        this.ownGoods = false;
        assertEquals("/shop, 150 Coins", where(TOOL));
    }

    /** The texts of the stations are of this plugin or of the core. */
    private static String name(ShopStation station) {
        return PlainTextComponentSerializer.plainText()
                .serialize(TestMessages.bundled().text(station.nameKey()));
    }

    @Test
    void whatNobodyCanBuyIsLent() {
        assertEquals("lent", where("laser_gun"), "not in the shop");
        this.soldIn = Set.of(MARS);
        assertEquals("lent", where(TOOL), "there is no station on Mars");
        this.soldIn = Set.of(ShopStation.OTHER);
        assertEquals("lent", where(TOOL), "nobody could say where");
        this.soldIn = ShopGroup.EVERYWHERE;
        this.hasMoney = false;
        assertEquals("lent", where(TOOL), "there is no money");
        this.hasMoney = true;
        when(this.items.create(any())).thenReturn(Optional.empty());
        assertEquals("lent", where(TOOL), "it is switched off");
    }

    @Test
    void whatIsReplacedIsNotSold() {
        when(this.items.isReplaced(any())).thenReturn(true);
        assertEquals("lent", where(TOOL));
    }

    @Test
    void switchedOffOrWithoutPermissionItIsLent() {
        this.isOn = false;
        assertEquals("lent", where(TOOL));
        this.isOn = true;
        when(this.player.hasPermission(anyString())).thenReturn(false);
        assertEquals("lent", where(TOOL));
    }
}
