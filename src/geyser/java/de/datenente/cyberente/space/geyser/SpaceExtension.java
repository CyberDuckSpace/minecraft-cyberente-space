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
package de.datenente.cyberente.space.geyser;

import org.geysermc.event.subscribe.Subscribe;
import org.geysermc.geyser.api.entity.custom.CustomEntityDefinition;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineEntitiesEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineEntityPropertiesEvent;
import org.geysermc.geyser.api.extension.Extension;
import org.geysermc.geyser.api.util.Identifier;

/**
 * Tells Geyser about the cars that Bedrock players see as own entities. Nothing else: Geyser asks for them before any
 * plugin runs, so only an extension can do this. Which entity becomes such a car is up to CyberEnte-Space, and without
 * it this changes nothing.
 *
 * <p>The names are also in {@code BedrockCar} of the plugin and in the resource pack.
 */
public final class SpaceExtension implements Extension {

    public static final String NAMESPACE = "cyberente_server";
    public static final String BATTLE_CAR = NAMESPACE + ":battle";

    /** All dyes from a to z. */
    public static final int LAST_COLOR = 15;

    /** Half blocks per second, above 0 = forward. */
    public static final int MAX_SPEED = 100;

    @Subscribe
    public void onDefineEntities(GeyserDefineEntitiesEvent event) {
        event.register(CustomEntityDefinition.of(BATTLE_CAR));
    }

    @Subscribe
    public void onDefineProperties(GeyserDefineEntityPropertiesEvent event) {
        Identifier car = Identifier.of(BATTLE_CAR);
        event.registerIntegerProperty(car, property("color"), 0, LAST_COLOR, 0);
        event.registerIntegerProperty(car, property("speed"), -MAX_SPEED, MAX_SPEED, 0);
        for (String name : new String[] {"driven", "dark", "braking", "bite"}) {
            event.registerBooleanProperty(car, property(name), false);
        }
    }

    private static Identifier property(String name) {
        return Identifier.of(NAMESPACE, name);
    }
}
