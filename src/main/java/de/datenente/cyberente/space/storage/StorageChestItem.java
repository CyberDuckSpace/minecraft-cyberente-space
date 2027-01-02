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
package de.datenente.cyberente.space.storage;

import de.datenente.cyberente.space.bases.BasesCommand;
import de.datenente.cyberente.space.build.AdminItem;
import java.util.function.BooleanSupplier;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Places a chest that opens the storage of the base it stands in. A click on a chest that is there already makes it one, or
 * an ordinary one again, like the command of {@link ChestAdmin}.
 */
final class StorageChestItem implements AdminItem {

    private final BooleanSupplier isOn;
    private final ChestAdmin admin;

    StorageChestItem(BooleanSupplier isOn, ChestAdmin admin) {
        this.isOn = isOn;
        this.admin = admin;
    }

    @Override
    public String id() {
        return "storage_chest";
    }

    @Override
    public Texts texts() {
        return new Texts("build.item.storage-chest", "build.item.storage-chest.info");
    }

    @Override
    public String permission() {
        return BasesCommand.ADMIN_PERMISSION;
    }

    @Override
    public boolean isHandedOut() {
        return this.isOn.getAsBoolean();
    }

    @Override
    public ItemStack create() {
        return ItemStack.of(Material.CHEST);
    }

    @Override
    public boolean onClick(Player admin, Click click) {
        if (click.isLeft() || admin.isSneaking() || !StorageChests.isPossible(click.block())) return false;
        this.admin.toggle(admin, click.block());
        return true;
    }

    @Override
    public boolean canPlace(Player admin, Block block) {
        return this.admin.baseAround(admin, block).isPresent();
    }

    @Override
    public void onPlace(Player admin, Block block) {
        this.admin.baseAround(admin, block).ifPresent(base -> this.admin.assign(admin, block, base));
    }
}
