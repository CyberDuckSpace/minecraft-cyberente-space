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

import com.destroystokyo.paper.entity.ai.GoalType;
import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Llama;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Gives every {@link VerdaniaAnimal} that comes into a world its {@link AnimalLook}: new ones, loaded ones, young ones once they
 * are grown up and those that a ship lets down. Works without the switch as well, the animals stay what they are.
 */
final class AnimalLooks implements Listener {

    private final AnimalLook.Services services;

    AnimalLooks(AnimalLook.Services services) {
        this.services = services;
    }

    @EventHandler
    public void onAppear(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Animals animal)) return;
        VerdaniaAnimal.of(animal)
                .ifPresent(kind -> this.services.scheduler().runOnLater(animal, () -> prepare(animal, kind), null, 1L));
    }

    private void prepare(Animals animal, VerdaniaAnimal kind) {
        if (!animal.isValid()) return;
        // A llama spits back; this one is shy
        if (animal instanceof Llama deer) Bukkit.getMobGoals().removeAllGoals(deer, GoalType.TARGET);
        dress(animal, kind);
    }

    private void dress(Animals animal, VerdaniaAnimal kind) {
        if (!animal.isValid() || AnimalLook.isWornBy(animal)) return;
        if (animal.isAdult()) {
            AnimalLook.putOn(animal, kind, this.services);
            return;
        }
        // The age of a young one counts up to 0
        this.services.scheduler().runOnLater(animal, () -> dress(animal, kind), null, 1L - animal.getAge());
    }
}
