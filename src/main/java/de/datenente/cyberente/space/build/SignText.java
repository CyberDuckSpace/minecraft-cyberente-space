package de.datenente.cyberente.space.build;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;

/** Writes on the signs that the plugin puts up. */
public final class SignText {

    private static final int LINES = 4;

    private SignText() {}

    /** On the front, from the first line on; nobody can change it afterwards. On the thread of the region. */
    public static void write(Sign sign, List<Component> text) {
        for (int line = 0; line < Math.min(LINES, text.size()); line++) {
            sign.getSide(Side.FRONT).line(line, text.get(line));
        }
        sign.setWaxed(true);
        sign.update(true, false);
    }
}
