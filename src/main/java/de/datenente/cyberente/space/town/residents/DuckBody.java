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

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Activity;
import de.datenente.cyberente.space.town.residents.DuckAnimation.Pose;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The entities of a duck. An invisible chicken as large as the model carries everything and takes the clicks. Java players with the
 * pack see the displays on it, Bedrock players with the pack a {@link BedrockDuck} and everybody else a {@link PlainDuck} at the same
 * place, which are only there while somebody needs them. Nothing is saved with the world.
 *
 * <p>The carrier goes through everything and does not fall: it is always exactly where its {@link DuckWalk} wants it. Everything
 * here runs on its region.
 */
public final class DuckBody {

    /**
     * Who the duck is.
     *
     * @param name over the head; chicks have none
     * @param onHit for a left click; on phones every tap is one
     */
    public record Person(
            Optional<Component> name,
            DuckLook look,
            Optional<String> marker,
            DuckSize size,
            Consumer<Player> onClick,
            Consumer<Player> onHit) {

        /** A grown-up for whom every click is the same. */
        public Person(Component name, DuckLook look, Optional<String> marker, Consumer<Player> onClick) {
            this(name, look, marker, onClick, onClick);
        }

        /** A grown-up. */
        public Person(
                Component name,
                DuckLook look,
                Optional<String> marker,
                Consumer<Player> onClick,
                Consumer<Player> onHit) {
            this(Optional.of(name), look, marker, DuckSize.DUCK, onClick, onHit);
        }

        static Person chick(DuckLook look, Consumer<Player> onClick) {
            return new Person(Optional.empty(), look, Optional.empty(), DuckSize.CHICK, onClick, onClick);
        }
    }

    /** The feet of the model are half a block below its middle. */
    private static final float HALF_MODEL = 0.5f;

    private static final float MARKER_HEIGHT = 2.7f;
    private static final float MARKER_SIZE = 0.6f;
    private static final Display.Brightness BRIGHT = new Display.Brightness(15, 15);

    /** Smaller turns are not worth a packet. */
    private static final float MIN_TURN = 3;

    /** What is left of the speed in the second tick, and both ticks together. */
    private static final double AIR = 1.91;

    private static final double WATER = 1.8;

    /** Closer is good enough. */
    private static final double EXACT = 0.01;

    private final Ducks ducks;
    private final Person person;
    private final Predicate<Player> audience;
    private final Chicken carrier;
    private final List<ItemDisplay> layers = new ArrayList<>();
    private final List<List<ItemStack>> frames;
    private final List<ItemDisplay> displays = new ArrayList<>();

    /** For Bedrock players with the pack, and for those without it. */
    private final SpareFigure bedrock;

    private final SpareFigure plain;
    private Pose shown;
    private float shownYaw;
    private boolean isStill;
    private Runnable onGone = () -> {};
    private volatile boolean gone;

    /**
     * On the region of the place, in a chunk that ticks.
     *
     * @param audience who may see it at all
     * @param isPrivate whether nobody sees it until {@link #appearTo}
     */
    public static DuckBody spawn(
            Ducks ducks, Person person, Location place, Predicate<Player> audience, boolean isPrivate) {
        return new DuckBody(ducks, person, place, audience, isPrivate);
    }

    private DuckBody(Ducks ducks, Person person, Location place, Predicate<Player> audience, boolean isPrivate) {
        this.ducks = ducks;
        this.person = person;
        this.audience = audience;
        this.frames = person.look().layers().stream().map(DuckLook::frames).toList();
        this.shown = DuckAnimation.at(Activity.STAND, 0);
        this.shownYaw = place.getYaw();
        Location start = place.clone();
        start.setYaw(0);
        start.setPitch(0);
        this.carrier = start.getWorld().spawn(start, Chicken.class, chicken -> {
            prepare(ducks, chicken, person.size().carrier());
            chicken.setVisibleByDefault(!isPrivate);
            chicken.setInvisible(true);
            chicken.setGravity(false);
            chicken.setNoPhysics(true);
            ducks.add(chicken, this);
        });
        for (List<ItemStack> looks : this.frames) this.layers.add(spawnLayer(start, looks.getFirst()));
        this.displays.addAll(this.layers);
        person.marker().ifPresent(marker -> this.displays.add(spawnMarker(start, marker)));
        this.displays.forEach(this.carrier::addPassenger);
        this.bedrock = new SpareFigure(ducks, this, () -> BedrockDuck.spawn(ducks, person, place(), this.shownYaw));
        this.plain = new SpareFigure(ducks, this, () -> PlainDuck.spawn(ducks, person, place(), this.shownYaw));
    }

    /** A chicken that does nothing by itself. */
    static void prepare(Ducks ducks, Chicken chicken, double size) {
        ducks.mark(chicken);
        chicken.setAware(false);
        chicken.setSilent(true);
        chicken.setInvulnerable(true);
        chicken.setCollidable(false);
        chicken.setCanPickupItems(false);
        chicken.setEggLayTime(Integer.MAX_VALUE);
        // Also keeps it out of the number of animals a world may have
        chicken.setRemoveWhenFarAway(false);
        AttributeInstance scale = chicken.getAttribute(Attribute.SCALE);
        if (scale != null) scale.setBaseValue(size);
    }

    private ItemDisplay spawnLayer(Location place, ItemStack look) {
        boolean isFirst = this.layers.isEmpty();
        return spawnDisplay(place, look, display -> {
            display.setTransformation(transformation(this.person.size(), this.shown, this.shownYaw));
            display.setInterpolationDuration(DuckAnimation.FRAME_TICKS);
            if (isFirst) name(display, this.person);
        });
    }

    static void name(Entity entity, Person person) {
        person.name().ifPresent(name -> {
            entity.customName(name);
            entity.setCustomNameVisible(true);
        });
    }

    private ItemDisplay spawnMarker(Location place, String marker) {
        return spawnDisplay(place, DuckLook.marker(marker), display -> {
            display.setBillboard(Display.Billboard.VERTICAL);
            display.setBrightness(BRIGHT);
            display.setTransformation(new Transformation(
                    new Vector3f(0, MARKER_HEIGHT - this.person.size().seat().y(), 0),
                    new Quaternionf(),
                    new Vector3f(MARKER_SIZE),
                    new Quaternionf()));
        });
    }

    private ItemDisplay spawnDisplay(Location place, ItemStack look, Consumer<ItemDisplay> more) {
        return place.getWorld().spawn(place, ItemDisplay.class, display -> {
            this.ducks.mark(display);
            display.setVisibleByDefault(false);
            display.setItemStack(look);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            more.accept(display);
        });
    }

    // region Life
    /**
     * Runs until the duck is gone, also when its chunk is unloaded.
     *
     * @param onGone once, whatever the reason
     */
    public void live(Consumer<TaskHandle> life, Runnable onGone) {
        this.onGone = onGone;
        Object started = this.ducks
                .scheduler()
                .runOnTimer(this.carrier, life, this::vanish, DuckWalk.STEP_TICKS, DuckWalk.STEP_TICKS);
        if (started == null) vanish();
    }

    /** From any thread. */
    public boolean isGone() {
        return this.gone;
    }

    /** Whose thread it is on. */
    Entity carrier() {
        return this.carrier;
    }

    /** From any thread. */
    public void remove() {
        this.ducks.scheduler().runOn(this.carrier, this::vanish, null);
    }

    /** One of its entities is no longer in the world. */
    void lose(Entity part) {
        if (part.equals(this.carrier)) vanish();
    }

    /** All of it, whatever is still there. */
    private void vanish() {
        if (this.gone) return;
        this.gone = true;
        this.ducks.forget(this.carrier);
        this.displays.forEach(this.ducks::remove);
        this.ducks.remove(this.carrier);
        this.bedrock.drop();
        this.plain.drop();
        this.onGone.run();
    }

    /** Somebody may have removed a part of it with a command. */
    boolean isComplete() {
        return this.displays.stream().allMatch(Entity::isValid);
    }
    // endregion

    // region Movement
    public Location place() {
        return this.carrier.getLocation();
    }

    /** Is there in {@link DuckWalk#STEP_TICKS}. */
    void follow(Vector position, boolean swims, float yaw) {
        Vector way = position.clone().subtract(this.carrier.getLocation().toVector());
        boolean isThere = way.lengthSquared() < EXACT * EXACT;
        if (!isThere || !this.isStill) {
            this.carrier.setVelocity(isThere ? new Vector() : way.multiply(1 / (swims ? WATER : AIR)));
        }
        this.isStill = isThere;
        this.bedrock.follow(place(), swims, yaw);
        this.plain.follow(place(), swims, yaw);
    }
    // endregion

    // region Look
    public boolean isSeen() {
        return !this.carrier.getTrackedBy().isEmpty();
    }

    /** Who could see it, near and far. */
    public Iterable<Player> watchers() {
        return this.carrier.getTrackedBy();
    }

    /** Whether it has to pretend that somebody is not there: he is invisible, or it is not there for him. */
    boolean isUnnoticed(Player player) {
        return this.ducks.viewers().hidden().test(player) || !this.audience.test(player);
    }

    /**
     * @param activity what it does; Bedrock moves by itself then
     * @param pose how it looks right now
     * @param yaw where it looks: 0 is south, 90 is west
     */
    void show(Activity activity, Pose pose, float yaw) {
        this.bedrock.show(activity);
        boolean isTurned = Math.abs(Location.normalizeYaw(yaw - this.shownYaw)) >= MIN_TURN;
        if (pose.equals(this.shown) && !isTurned) return;
        boolean isNewFrame = pose.frame() != this.shown.frame();
        this.shown = pose;
        this.shownYaw = yaw;
        Transformation transformation = transformation(this.person.size(), pose, yaw);
        for (int i = 0; i < this.layers.size(); i++) {
            ItemDisplay layer = this.layers.get(i);
            if (isNewFrame) layer.setItemStack(this.frames.get(i).get(pose.frame()));
            layer.setInterpolationDelay(0);
            layer.setTransformation(transformation);
        }
    }

    /** Turns and leans around the feet. */
    static Transformation transformation(DuckSize size, Pose pose, float yaw) {
        Quaternionf rotation = new Quaternionf()
                .rotationY((float) Math.toRadians(-yaw))
                .rotateX((float) Math.toRadians(pose.pitch()))
                .rotateZ((float) Math.toRadians(pose.roll()));
        Vector3f middle = rotation.transform(new Vector3f(0, HALF_MODEL, 0)).add(0, pose.lift(), 0);
        return new Transformation(middle.sub(size.seat()), rotation, new Vector3f(1), new Quaternionf());
    }
    // endregion

    // region Viewers
    /** Everybody near gets the figure he can see. Again and again: the pack may be loaded long after the join. */
    void updateViewers() {
        // Its last step may come right after its end, and nobody would remove a figure made now
        if (this.gone) return;
        boolean needsBedrock = false;
        boolean needsPlain = false;
        for (Player player : List.copyOf(this.carrier.getTrackedBy())) {
            boolean isWelcome = this.audience.test(player);
            boolean seesModel = this.ducks.viewers().seesSkin(player);
            boolean seesBedrock = !seesModel && this.ducks.seesBedrockModel(player);
            boolean seesPlain = !seesModel && !seesBedrock;
            needsBedrock |= isWelcome && seesBedrock;
            needsPlain |= isWelcome && seesPlain;
            for (ItemDisplay display : this.displays) set(player, display, isWelcome && seesModel);
            for (Entity part : this.bedrock.parts()) set(player, part, isWelcome && seesBedrock);
            for (Entity part : this.plain.parts()) set(player, part, isWelcome && seesPlain);
            set(player, this.carrier, isWelcome);
        }
        this.bedrock.update(needsBedrock);
        this.plain.update(needsPlain);
    }

    private void set(Player player, Entity part, boolean isVisible) {
        if (player.canSee(part) == isVisible) return;
        if (isVisible) player.showEntity(this.ducks.plugin(), part);
        else player.hideEntity(this.ducks.plugin(), part);
    }

    /** For somebody it was hidden from: a hidden one does not notice players by itself. */
    public void appearTo(Player player) {
        set(player, this.carrier, true);
    }
    // endregion

    /** On the thread of the player. */
    void click(Player player, boolean isHit) {
        if (this.audience.test(player)) (isHit ? this.person.onHit() : this.person.onClick()).accept(player);
    }
}
