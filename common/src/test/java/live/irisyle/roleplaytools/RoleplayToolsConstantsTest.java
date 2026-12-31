package live.irisyle.roleplaytools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class RoleplayToolsConstantsTest {

    @Test
    void modIdIsValidMinecraftNamespace() {
        assertTrue(
                RoleplayToolsConstants.MOD_ID.matches("[a-z0-9_.-]+"),
                "MOD_ID must only contain valid Minecraft namespace characters");
    }

    @Test
    void idCreatesNamespacedResourceLocation() {
        ResourceLocation location = RoleplayToolsConstants.id("director_wand");
        assertEquals(RoleplayToolsConstants.MOD_ID, location.getNamespace());
        assertEquals("director_wand", location.getPath());
    }

    @Test
    void idRejectsNullPath() {
        assertThrows(NullPointerException.class, () -> RoleplayToolsConstants.id(null));
    }

    @Test
    void translationKeyFormatsCategoryAndKey() {
        assertEquals(
                "command.jemmas_roleplay_tools.info",
                RoleplayToolsConstants.translationKey("command", "info"));
    }
}
