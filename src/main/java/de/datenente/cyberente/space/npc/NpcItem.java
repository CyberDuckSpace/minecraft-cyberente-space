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

import de.datenente.cyberente.messages.Messages;
import de.datenente.cyberente.npc.NpcKind;
import de.datenente.cyberente.space.build.AdminItem;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Places an NPC on the floor an admin clicks; it looks at him. */
public final class NpcItem implements AdminItem {

    private static final double MIDDLE = 0.5;

    /**
     * What is placed.
     *
     * @param look of the item, as far as that is not its text
     * @param isOn whether its part is switched on
     * @param kind what the NPC does at this place
     */
    public record Person(
            String id,
            Texts texts,
            String permission,
            Material look,
            BooleanSupplier isOn,
            Function<Location, NpcKind> kind) {}

    private final Messages messages;
    private final NpcPlacer placer;
    private final Person person;

    public NpcItem(Messages messages, NpcPlacer placer, Person person) {
        this.messages = messages;
        this.placer = placer;
        this.person = person;
    }

    @Override
    public String id() {
        return this.person.id();
    }

    @Override
    public Texts texts() {
        return this.person.texts();
    }

    @Override
    public String permission() {
        return this.person.permission();
    }

    @Override
    public boolean isHandedOut() {
        return this.person.isOn().getAsBoolean();
    }

    @Override
    public ItemStack create() {
        return ItemStack.of(this.person.look());
    }

    @Override
    public boolean onClick(Player admin, Click click) {
        if (click.isLeft()) return true;
        Block feet = click.block().getRelative(BlockFace.UP);
        boolean isFree = click.face() == BlockFace.UP
                && feet.isPassable()
                && feet.getRelative(BlockFace.UP).isPassable();
        if (!isFree) {
            this.messages.send(admin, "build.npc.no-room");
            return true;
        }
        Location place = feet.getLocation().add(MIDDLE, 0, MIDDLE);
        place.setDirection(
                admin.getLocation().toVector().subtract(place.toVector()).setY(0));
        NpcKind kind = this.person.kind().apply(place);
        this.placer.place(kind, place);
        this.messages.send(admin, "build.npc.placed", kind.look("").name());
        return true;
    }
}
