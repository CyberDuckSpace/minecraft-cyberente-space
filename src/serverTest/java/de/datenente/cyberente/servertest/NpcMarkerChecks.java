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
package de.datenente.cyberente.servertest;

import static de.datenente.cyberente.servertest.ServerTestPlugin.eventually;
import static de.datenente.cyberente.servertest.ServerTestPlugin.isTrue;

import de.datenente.cyberente.core.CyberEnteCore;
import de.datenente.cyberente.npc.Npcs;
import de.datenente.cyberente.scheduler.TaskScheduler;
import de.datenente.cyberente.space.npc.KindMarker;
import de.datenente.cyberente.space.npc.NpcMarker;
import de.datenente.cyberente.space.npc.NpcMarkers;
import de.datenente.cyberente.space.npc.NpcPerson;
import de.datenente.cyberente.space.npc.NpcSkin;
import de.datenente.cyberente.space.npc.StationNpc;
import de.datenente.cyberente.space.npc.StationNpcs;
import de.datenente.cyberente.updater.Version;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Villager;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** What floats over the people in the stations, with one of our own far away: who sees it, and that nothing of it stays. */
final class NpcMarkerChecks {

    /** In the middle of a chunk, far away from everything else in the flat world. */
    private static final int X = 2008;

    private static final int Z = -2008;
    private static final int HEIGHT = 120;

    /** Here players do not keep the chunk of the people loaded. */
    private static final int AWAY = 400;

    /** Of {@code /npc create}. */
    private static final String AUCTION_KIND = "auction";

    private static final double NEAR = 0.7;
    private static final double TALL = 4;
    private static final Version NEW_PACK = Version.of(7, 1, 0);
    private static final Version OLD_PACK = Version.of(7, 0, 0);

    /** Long enough for a second one to appear. */
    private static final long SECOND_MILLIS = 1500;

    private final SpaceServerTest server;
    private final TaskScheduler scheduler;
    private final Location place;
    private final Location leaderPlace;
    private final AtomicReference<Version> pack = new AtomicReference<>(NEW_PACK);
    private final AtomicBoolean enabled = new AtomicBoolean(true);

    /** @param scheduler for the people; who made it ends it */
    NpcMarkerChecks(SpaceServerTest server, TaskScheduler scheduler) {
        this.server = server;
        this.scheduler = scheduler;
        World world = server.getServer().getWorlds().getFirst();
        this.place = new Location(world, X + 0.5, HEIGHT, Z + 0.5);
        this.leaderPlace = this.place.clone().add(4, 0, 0);
    }

    /** Of a marker, as far as the player sees it. */
    static List<Entity> parts(TestPlayer guest, Location place) throws Exception {
        return guest.act(() -> parts(place).stream()
                .filter(part -> guest.player().canSee(part))
                .toList());
    }

    private static List<Entity> parts(Location place) {
        return List.copyOf(place.getWorld()
                .getNearbyEntities(
                        place,
                        NEAR,
                        TALL,
                        NEAR,
                        part -> part.getPersistentDataContainer().has(NpcMarkers.MARK)));
    }

    void run() {
        NpcMarkers markers = new NpcMarkers(
                this.server,
                this.scheduler,
                BedrockDuckChecks.VIEWERS,
                since -> this.pack.get().compareTo(since) >= 0,
                (player, marker) -> BedrockDuckChecks.hasModels(player));
        StationNpcs people = new StationNpcs(this.server, this.scheduler, BedrockDuckChecks.VIEWERS, markers);
        this.server.getServer().getPluginManager().registerEvents(markers, this.server);
        people.start();
        // A prisoner is none of the plugin, so nobody else cares for this one
        NpcPerson person = new NpcPerson(
                NpcSkin.PRISONER, NpcMarker.RACES, Component.text("Test"), Component.text("Test"), player -> null);
        StationNpc npc = people.add(person, this.enabled::get, player -> {});
        this.server.check("each game and each pack gets its own marker over somebody", () -> {
            this.server.keepLoaded(this.place, true);
            npc.standAt(this.place);
            looks();
        });
        this.server.check("an older pack shows only the markers it has", () -> oldPack(markers));
        this.server.check("what an earlier start left of a marker goes", this::sweeps);
        this.server.check("markers come back alone, and go with their people", this::stays);
        kinds(markers);
        HandlerList.unregisterAll(markers);
        HandlerList.unregisterAll(people);
    }

    /** NPCs of {@code /npc} without a figure in the pack. */
    private void kinds(NpcMarkers markers) {
        Npcs npcs = JavaPlugin.getPlugin(CyberEnteCore.class).getNpcs();
        AtomicBoolean isOpen = new AtomicBoolean(true);
        List<KindMarker> listeners = List.of(
                new KindMarker(npcs, markers, AUCTION_KIND, NpcMarker.AUCTION, isOpen::get),
                new KindMarker(npcs, markers, Npcs.BANK_KIND, NpcMarker.BANK, isOpen::get));
        listeners.forEach(listener -> this.server.getServer().getPluginManager().registerEvents(listener, this.server));
        this.server.check("an auctioneer gets a hammer", () -> placed(AUCTION_KIND, "auction", isOpen));
        // Without money nobody knows what a bank is
        if (SpaceServerTest.DATABASE) {
            this.server.check("the bank of Core gets a coin", () -> placed(Npcs.BANK_KIND, "bank", isOpen));
        }
        listeners.forEach(HandlerList::unregisterAll);
    }

    private void placed(String kind, String model, AtomicBoolean isOpen) throws Exception {
        this.server.keepLoaded(this.leaderPlace, true);
        try (TestPlayer java = TestPlayer.joined(this.server, BedrockDuckChecks.PACK + "Jav")) {
            java.teleport(this.leaderPlace);
            java.act(() -> {
                java.player().addAttachment(this.server, Npcs.PERMISSION, true);
                return java.player().performCommand("npc create " + kind);
            });
            eventually(() -> isOne(parts(java, this.leaderPlace), ItemDisplay.class), "there is none");
            this.server.at(this.leaderPlace, () -> {
                for (Entity part : parts(this.leaderPlace)) shows(((ItemDisplay) part).getItemStack(), model);
                return true;
            });
            isOpen.set(false);
            eventually(() -> count(this.leaderPlace) == 0, "it stays while it is off");
            isOpen.set(true);
            eventually(() -> count(this.leaderPlace) == 1, "it does not come back");
            this.server.at(this.leaderPlace, () -> {
                this.leaderPlace.getNearbyEntitiesByType(Mannequin.class, 1).forEach(Entity::remove);
                return true;
            });
            eventually(() -> count(this.leaderPlace) == 0, "it stays without the NPC");
        }
    }

    private static boolean isOne(List<Entity> parts, Class<? extends Entity> type) {
        return parts.size() == 1 && type.isInstance(parts.getFirst());
    }

    private static void shows(ItemStack item, String model) {
        String shown = item.getItemMeta().getItemModel().getKey();
        isTrue(shown.equals("town/marker/" + model), "it is " + shown);
    }

    private void looks() throws Exception {
        Location beside = this.place.clone().add(1, 0, 0);
        try (BedrockPlayer bedrock = BedrockPlayer.joined(this.server, BedrockDuckChecks.PACK + "Bedr");
                BedrockPlayer old = BedrockPlayer.joined(this.server, "OldBedr");
                TestPlayer java = TestPlayer.joined(this.server, BedrockDuckChecks.PACK + "Jav");
                TestPlayer plain = TestPlayer.joined(this.server, "PlainJav")) {
            for (TestPlayer guest : List.of(bedrock.client(), old.client(), java, plain)) guest.teleport(beside);
            eventually(() -> isOne(parts(java, this.place), ItemDisplay.class), "nothing on Java");
            eventually(() -> isOne(parts(bedrock.client(), this.place), ArmorStand.class), "nothing on Bedrock");
            isTrue(parts(plain, this.place).isEmpty(), "a broken model on Java");
            isTrue(parts(old.client(), this.place).isEmpty(), "a broken model on Bedrock");
            java.act(() -> {
                for (Entity part : parts(this.place)) {
                    isTrue(!part.isPersistent(), "it is saved");
                    if (part instanceof ItemDisplay display) shows(display.getItemStack(), "races");
                    if (part instanceof ArmorStand stand) {
                        shows(stand.getEquipment().getItem(EquipmentSlot.HEAD), "races");
                        isTrue(stand.isMarker() && stand.isInvisible(), "it is in the way");
                        double above = stand.getLocation().getY() - this.place.getY();
                        isTrue(above > 0 && above < 0.5, "the stand is at " + above);
                    }
                }
                return true;
            });
        }
        eventually(() -> count(this.place) == 0, "it stays for nobody");
    }

    private int count(Location at) throws Exception {
        return this.server.at(at, () -> parts(at).size());
    }

    private void oldPack(NpcMarkers markers) throws Exception {
        Villager leader = this.server.at(
                this.leaderPlace,
                () -> this.leaderPlace.getWorld().spawn(this.leaderPlace, Villager.class, spawned -> {
                    spawned.setPersistent(false);
                    spawned.setAware(false);
                    spawned.setGravity(false);
                }));
        try (TestPlayer java = TestPlayer.joined(this.server, BedrockDuckChecks.PACK + "Jav")) {
            java.teleport(this.place.clone().add(1, 0, 0));
            this.server.at(this.leaderPlace, () -> {
                markers.above(leader, NpcMarker.MISSIONS, () -> true);
                return true;
            });
            eventually(() -> count(this.place) == 1 && count(this.leaderPlace) == 1, "not both of them");
            this.pack.set(OLD_PACK);
            eventually(() -> count(this.place) == 0, "a broken model");
            isTrue(count(this.leaderPlace) == 1, "one that the old pack has is gone, too");
            this.pack.set(NEW_PACK);
            eventually(() -> count(this.place) == 1, "it does not come back");
            this.server.at(this.leaderPlace, () -> {
                leader.remove();
                return true;
            });
            eventually(() -> count(this.leaderPlace) == 0, "the marker of somebody who is gone stays");
        }
    }

    private void sweeps() throws Exception {
        Pig old = this.server.at(
                this.leaderPlace,
                () -> this.leaderPlace
                        .getWorld()
                        .spawn(
                                this.leaderPlace,
                                Pig.class,
                                pig -> pig.getPersistentDataContainer()
                                        .set(NpcMarkers.MARK, PersistentDataType.STRING, "before")));
        eventually(() -> this.server.at(this.leaderPlace, () -> !old.isValid()), "it stays");
    }

    /** With somebody of each game in the same world, but far away. */
    private void stays() throws Exception {
        try (BedrockPlayer bedrock = BedrockPlayer.joined(this.server, BedrockDuckChecks.PACK + "Bedr");
                TestPlayer java = TestPlayer.joined(this.server, BedrockDuckChecks.PACK + "Jav")) {
            for (TestPlayer guest : List.of(bedrock.client(), java))
                guest.teleport(this.place.clone().add(AWAY, 0, 0));
            isWhole("they do not come");
            goneAndBack(() -> parts(this.place), "killed markers");
            goneAndBack(this::figures, "killed people");
            List<Entity> before = this.server.at(this.place, () -> parts(this.place));
            this.server.keepLoaded(this.place, false);
            BaseChecks.patiently(() -> before.stream().noneMatch(Entity::isValid), "the chunk stays loaded");
            this.server.keepLoaded(this.place, true);
            isWhole("not one of each after the chunk was unloaded");
            this.enabled.set(false);
            eventually(
                    () -> count(this.place) == 0
                            && this.server.at(
                                    this.place,
                                    () -> this.place
                                            .getNearbyEntitiesByType(Mannequin.class, 1)
                                            .isEmpty()),
                    "somebody stays while it is off");
            Thread.sleep(SECOND_MILLIS);
            isTrue(count(this.place) == 0, "a marker comes back alone");
        }
    }

    private void goneAndBack(Callable<List<Entity>> which, String what) throws Exception {
        List<Entity> killed = this.server.at(this.place, () -> {
            List<Entity> all = which.call();
            isTrue(!all.isEmpty(), "there are no " + what);
            all.forEach(Entity::remove);
            return all;
        });
        eventually(
                () -> this.server.at(
                        this.place, () -> parts(this.place).stream().noneMatch(killed::contains)),
                what + " stay");
        isWhole("not one of each after " + what);
    }

    /** One for each game over two figures, and no second one a moment later. */
    private void isWhole(String otherwise) throws Exception {
        BaseChecks.patiently(() -> !people().isEmpty() && count(this.place) >= 2, otherwise);
        Thread.sleep(SECOND_MILLIS);
        List<Entity> parts = this.server.at(this.place, () -> parts(this.place));
        isTrue(
                parts.size() == 2
                        && parts.stream().anyMatch(ItemDisplay.class::isInstance)
                        && parts.stream().anyMatch(ArmorStand.class::isInstance),
                otherwise + ": " + parts);
        // One of them has the skin of the pack
        isTrue(people().size() == 2, otherwise + ": " + people());
    }

    private List<Entity> people() throws Exception {
        return this.server.at(this.place, this::figures);
    }

    private List<Entity> figures() {
        return List.copyOf(this.place.getNearbyEntitiesByType(Mannequin.class, 1));
    }
}
