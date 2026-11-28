package de.illunium.custom.afk;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class AfkModuleTest {

    @Test
    void afkCommandItselfIsNoActivity() {
        assertTrue(AfkModule.isAfkCommand("/afk"));
        assertTrue(AfkModule.isAfkCommand("/AFK"));
        assertTrue(AfkModule.isAfkCommand("/illuniumcustom:afk now"));
        assertFalse(AfkModule.isAfkCommand("/afkinfo"));
        assertFalse(AfkModule.isAfkCommand("/spawn"));
    }

    @Test
    void onlyViewRotationCountsAsMovementInput() {
        Location from = new Location(null, 0, 64, 0, 90, 10);
        assertFalse(AfkModule.rotated(from, new Location(null, 3, 60, -2, 90, 10)), "water/piston/knockback drift");
        assertTrue(AfkModule.rotated(from, new Location(null, 0, 64, 0, 91, 10)));
        assertTrue(AfkModule.rotated(from, new Location(null, 0, 64, 0, 90, -5)));
        assertFalse(AfkModule.rotated(from, null));
    }
}
