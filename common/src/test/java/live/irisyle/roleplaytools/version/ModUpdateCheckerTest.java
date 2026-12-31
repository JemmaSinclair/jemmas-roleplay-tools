package live.irisyle.roleplaytools.version;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModUpdateCheckerTest {

    @Test
    void stripsOptionalLeadingV() {
        assertEquals("0.2.0", ModUpdateChecker.stripLeadingV("v0.2.0"));
        assertEquals("1.0.0", ModUpdateChecker.stripLeadingV("V1.0.0"));
        assertEquals("0.1.0-alpha.1", ModUpdateChecker.stripLeadingV("0.1.0-alpha.1"));
    }

    @Test
    void comparesSemverAndPrereleasesAccurately() {
        assertTrue(ModUpdateChecker.compareVersions("0.1.0-alpha.1", "0.1.0") < 0);
        assertTrue(ModUpdateChecker.compareVersions("0.1.0", "0.2.0") < 0);
        assertTrue(ModUpdateChecker.compareVersions("0.1.9", "0.1.10") < 0);
        assertEquals(0, ModUpdateChecker.compareVersions("v0.2.0", "0.2.0"));
        assertTrue(ModUpdateChecker.compareVersions("0.2.0", "0.1.9") > 0);
    }
}
