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

import de.datenente.cyberente.scheduler.TaskHandle;
import de.datenente.cyberente.scheduler.TaskScheduler;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * How a {@link HandTool} moves in the hand of somebody else. Who holds it sees that without the plugin: their client knows the
 * cooldown and the buttons; only Bedrock has to be told more, see {@link BedrockSignals}. Others get a number with what they see in
 * the hand, and the resource pack has a look for it; without the pack it looks as ever. Only packets are sent, the item itself
 * stays as it is.
 *
 * <p>On Bedrock others only see the shot and whether a tool works, not how a gun charges: each look is another item there.
 *
 * <p>On the player's thread.
 */
public final class HandMotion {

    /** A tool works. For a gun the number is what is left of its cooldown, from 1 to 0. */
    static final float WORKS = 1;

    /** Others see the item itself again. */
    static final float REST = 0;

    /** What the server itself sends about an item that has changed comes one tick later at most, and before this. */
    private static final int FIRST_TICK = 2;

    /** The gun is on its way back. */
    private static final int KICK_TICKS = 2;

    /** Between two blocks the button stays down. */
    private static final int STOP_TICKS = 10;

    record Step(int delay, float number) {}

    private final TaskScheduler scheduler;
    private final Predicate<Player> isBedrock;
    private final UnaryOperator<ItemStack> onJava;

    /** The last thing somebody did; it ends everything before. */
    private final Map<UUID, Object> turns = new ConcurrentHashMap<>();

    /** @param isBedrock who plays on Bedrock */
    public HandMotion(TaskScheduler scheduler, Predicate<Player> isBedrock) {
        this(scheduler, isBedrock, UnaryOperator.identity());
    }

    /** @param onJava the item as Java players see it in the hand of somebody else */
    public HandMotion(TaskScheduler scheduler, Predicate<Player> isBedrock, UnaryOperator<ItemStack> onJava) {
        this.scheduler = scheduler;
        this.isBedrock = isBedrock;
        this.onJava = onJava;
    }

    /** @param pause until the next shot (ticks) */
    public void shoots(Player player, int pause) {
        List<String> look = look(player.getInventory().getItemInMainHand());
        if (!look.isEmpty() && this.isBedrock.test(player)) BedrockSignals.shoots(player, look.getFirst(), pause);
        play(player, shot(pause));
    }

    /** Until something else is said. Also when the item has changed meanwhile: then others have got it as it is. */
    public void works(Player player) {
        if (this.isBedrock.test(player)) BedrockSignals.works(player);
        play(player, List.of(new Step(FIRST_TICK, WORKS)));
    }

    /** It has done something, and stops if nothing follows soon. */
    public void worksOnce(Player player) {
        if (this.isBedrock.test(player)) BedrockSignals.worksOnce(player, STOP_TICKS);
        play(player, List.of(new Step(FIRST_TICK, WORKS), new Step(STOP_TICKS, REST)));
    }

    /** It stops if nothing follows soon. */
    public void pauses(Player player) {
        if (this.isBedrock.test(player)) BedrockSignals.stops(player, STOP_TICKS);
        play(player, List.of(new Step(STOP_TICKS, REST)));
    }

    /** From any thread if the player has left. */
    public void stops(Player player) {
        if (player.isConnected() && this.isBedrock.test(player)) BedrockSignals.stops(player, 1);
        play(player, List.of(new Step(FIRST_TICK, REST)));
    }

    public void forget(Player player) {
        this.turns.remove(player.getUniqueId());
    }

    /** Few steps, as everybody around gets each of them: flash, two on the way back, one while it charges, ready. */
    static List<Step> shot(int pause) {
        List<Step> steps = new ArrayList<>();
        int kicked = FIRST_TICK + 2 * KICK_TICKS;
        for (int tick : new int[] {FIRST_TICK, FIRST_TICK + KICK_TICKS, kicked, (kicked + pause) / 2}) {
            float left = 1 - (float) (tick - FIRST_TICK) / pause;
            // The flash also of a gun that is ready again before it
            if (steps.isEmpty()) steps.add(new Step(tick, WORKS));
            else if (tick > steps.getLast().delay() && tick < pause) steps.add(new Step(tick, left));
        }
        steps.add(new Step(Math.max(pause, FIRST_TICK + 1), REST));
        return steps;
    }

    private void play(Player player, List<Step> steps) {
        UUID id = player.getUniqueId();
        List<String> look = look(player.getInventory().getItemInMainHand());
        Object turn = new Object();
        this.turns.put(id, turn);
        Runnable end = () -> this.turns.remove(id, turn);
        boolean isFirst = true;
        float before = REST;
        for (Step step : steps) {
            boolean isForBedrock = isFirst || before == WORKS;
            isFirst = false;
            before = step.number();
            TaskHandle task = this.scheduler.runOnLater(
                    player,
                    () -> {
                        if (this.turns.get(id) != turn) return;
                        if (step.number() == REST) end.run();
                        show(player, look, step.number(), isForBedrock);
                    },
                    end,
                    step.delay());
            // Has left already
            if (task == null) end.run();
        }
    }

    /** @param look of the item it was about; who has another one in the hand by now has shown it already */
    private void show(Player player, List<String> look, float number, boolean isForBedrock) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!look(held).equals(look)) return;
        Collection<Player> others = player.getTrackedBy();
        if (others.isEmpty()) return;
        ItemStack shown = number == REST ? held : moving(held, look, number);
        ItemStack onJava = this.onJava.apply(held);
        if (number != REST) onJava = moving(onJava, look, number);
        // Everything between a shot and the end looks the same on Bedrock
        ItemStack onBedrock = number == WORKS ? shown : held;
        for (Player other : others) {
            boolean isOnBedrock = this.isBedrock.test(other);
            if (!isOnBedrock) other.sendEquipmentChange(player, EquipmentSlot.HAND, onJava);
            else if (isForBedrock) other.sendEquipmentChange(player, EquipmentSlot.HAND, onBedrock);
        }
    }

    private static List<String> look(ItemStack item) {
        CustomModelData data = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        return data == null ? List.of() : data.strings();
    }

    /** Only what is needed for the look: it is sent often. */
    private static ItemStack moving(ItemStack held, List<String> look, float number) {
        ItemStack shown = ItemStack.of(held.getType());
        shown.copyDataFrom(held, HandMotion::isSeen);
        shown.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addStrings(look).addFloat(number));
        return shown;
    }

    /** The look and how it is held. */
    private static boolean isSeen(DataComponentType type) {
        return type == DataComponentTypes.ITEM_MODEL
                || type == DataComponentTypes.CHARGED_PROJECTILES
                || type == DataComponentTypes.SWING_ANIMATION;
    }
}
