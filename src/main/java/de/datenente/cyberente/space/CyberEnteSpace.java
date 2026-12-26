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
package de.datenente.cyberente.space;

import de.datenente.cyberente.CyberEnte;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Composition root of the space plugin: creates all services in {@link #onEnable()} and hands them on via constructors.
 * The shared services come from {@link CyberEnte}, which the server enables first (see {@code paper-plugin.yml}).
 */
public final class CyberEnteSpace extends JavaPlugin {

    @Override
    public void onEnable() {
        CyberEnte core = JavaPlugin.getPlugin(CyberEnte.class);
        getLogger()
                .info("Using CyberEnte " + core.getPluginMeta().getVersion() + " on "
                        + core.getPlatform().getName());
    }
}
