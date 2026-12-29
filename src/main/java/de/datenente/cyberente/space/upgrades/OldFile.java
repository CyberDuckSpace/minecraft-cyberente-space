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
package de.datenente.cyberente.space.upgrades;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/** A file whose form changes: the old one stays beside the new one, for example {@code suit-old.json}. */
public final class OldFile {

    private static final String END = ".json";

    private OldFile() {}

    /**
     * Before the new form is written. A copy from before is never overwritten.
     *
     * @param change for the log, what is different now
     * @return false if it could not be copied: then the file has to stay as it is
     */
    public static boolean keepCopy(Path folder, String fileName, String change, Logger logger) {
        String name = fileName.substring(0, fileName.length() - END.length()) + "-old";
        Path file = folder.resolve(fileName);
        Path copy = folder.resolve(name + END);
        for (int number = 2; Files.exists(copy); number++) copy = folder.resolve(name + "-" + number + END);
        try {
            Files.copy(file, copy);
        } catch (IOException ex) {
            logger.log(Level.WARNING, "Could not copy " + file + ", so it stays in its old form", ex);
            return false;
        }
        logger.info(fileName + " " + change + ", the old one is " + copy.getFileName());
        return true;
    }
}
