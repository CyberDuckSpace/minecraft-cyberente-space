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
package de.datenente.cyberente.space.sounds;

import de.datenente.cyberente.preferences.Setting;
import de.datenente.cyberente.space.features.Feature;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Sounds of this plugin that every player can have quieter or not at all, in {@code /settings}. Whoever plays one of them does it
 * with {@link #play} or {@link #around}; for a new group a name in the messages is enough.
 */
public enum SoundGroup {
    /** The quackophones of others. */
    QUACKS("sounds.quacks", Material.GOAT_HORN, Feature.DUCK_TOWN),
    /** The ducks of Quakenburg. */
    DUCKS("sounds.ducks", Material.FEATHER, Feature.DUCK_TOWN),
    /** Accepted, found and done. */
    MISSIONS("sounds.missions", Material.SUNFLOWER, Feature.MISSIONS),
    /** Lasers and rockets, also of vehicles and monsters. */
    WEAPONS(
            "sounds.weapons",
            Material.BLAZE_POWDER,
            Feature.GUNS,
            Feature.ROCKETS,
            Feature.ARMORED_CAR,
            Feature.PLANES,
            Feature.SHIPS),
    /** Tractor beam, mining laser and gravity laser. */
    BEAMS(
            "sounds.beams",
            Material.BEACON,
            Feature.UFO,
            Feature.TRACTOR_BEAM,
            Feature.MINING_TOOLS,
            Feature.GRAVITY_LASER),
    JETPACK("sounds.jetpack", Material.FIREWORK_ROCKET, Feature.SUIT_MODULES),
    /** An empty battery, meteor showers and monsters that come. */
    WARNINGS(
            "sounds.warnings",
            Material.BELL,
            Feature.BATTERY,
            Feature.METEOR_SHOWERS,
            Feature.MOON_MONSTERS,
            Feature.MARS_MONSTERS);

    /** How far a volume of one is heard, in blocks. */
    private static final double RANGE = 16;

    private final String nameKey;
    private final Material icon;

    /** With any of them there is something to hear. */
    private final List<Feature> features;

    private final Setting<Loudness> setting;

    SoundGroup(String nameKey, Material icon, Feature... features) {
        this.nameKey = nameKey;
        this.icon = icon;
        this.features = List.of(features);
        this.setting = Setting.oneOf("sound/" + name().toLowerCase(Locale.ROOT), Loudness.ON);
    }

    Material icon() {
        return this.icon;
    }

    List<Feature> features() {
        return this.features;
    }

    /** Saved for all servers. */
    public Setting<Loudness> setting() {
        return this.setting;
    }

    String nameKey() {
        return this.nameKey;
    }

    // region Playing
    /** What of a volume this player wants to hear, 0 for nothing. On his thread; on another one it is the full volume. */
    public float volume(Player hearer, float volume) {
        return Bukkit.isOwnedByCurrentRegion(hearer) ? this.setting.of(hearer).of(volume) : volume;
    }

    /** Only for this player. */
    public void play(Player hearer, Location place, Sound sound, SoundCategory category, float volume, float pitch) {
        float wanted = volume(hearer, volume);
        if (wanted > 0) hearer.playSound(place, sound, category, wanted, pitch);
    }

    /** @param sound of a resource pack */
    public void play(Player hearer, Location place, String sound, SoundCategory category, float volume, float pitch) {
        float wanted = volume(hearer, volume);
        if (wanted > 0) hearer.playSound(place, sound, category, wanted, pitch);
    }

    /** Only for this player, where he is. On his thread. */
    public void play(Player hearer, net.kyori.adventure.sound.Sound sound) {
        float wanted = this.setting.of(hearer).of(sound.volume());
        if (wanted > 0) {
            hearer.playSound(
                    net.kyori.adventure.sound.Sound.sound(sound).volume(wanted).build());
        }
    }

    /** For everybody near who wants to hear it, as {@code World#playSound} does it for all. */
    public void around(Location place, Sound sound, SoundCategory category, float volume, float pitch) {
        hearers(place, volume).forEach(hearer -> play(hearer, place, sound, category, volume, pitch));
    }

    /** @param sound by its name */
    public void around(Location place, String sound, SoundCategory category, float volume, float pitch) {
        hearers(place, volume).forEach(hearer -> play(hearer, place, sound, category, volume, pitch));
    }

    private static Stream<Player> hearers(Location place, float volume) {
        double range = RANGE * Math.max(volume, 1);
        return place.getWorld().getPlayers().stream()
                .filter(hearer -> hearer.getLocation().distanceSquared(place) < range * range);
    }
    // endregion
}
