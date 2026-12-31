package live.irisyle.roleplaytools.character;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import live.irisyle.roleplaytools.RoleplayToolsConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-world persistent storage for player {@link CharacterProfile} records.
 *
 * <p>Stored in the Overworld's {@link net.minecraft.world.level.storage.DimensionDataStorage} so
 * character identities persist across server restarts and dimension changes.
 */
public final class CharacterProfileStore extends SavedData {

    private static final String DATA_NAME = RoleplayToolsConstants.MOD_ID + "_characters";
    private static final String TAG_PROFILES = "profiles";
    private static final String TAG_UUID = "uuid";
    private static final String TAG_NAME = "name";
    private static final String TAG_ONBOARDED = "onboarded";
    private static final String TAG_LAST_CHANGE = "lastNameChange";

    private static final SavedData.Factory<CharacterProfileStore> FACTORY =
            new SavedData.Factory<>(CharacterProfileStore::new, CharacterProfileStore::load, null);

    private final Map<UUID, CharacterProfile> profiles = new HashMap<>();

    /** Returns the persistent character store for the given server. */
    public static CharacterProfileStore get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public Optional<CharacterProfile> getProfile(UUID playerId) {
        return Optional.ofNullable(profiles.get(playerId));
    }

    public Optional<String> getCharacterName(UUID playerId) {
        CharacterProfile profile = profiles.get(playerId);
        if (profile == null || !profile.hasCharacterName()) {
            return Optional.empty();
        }
        return Optional.of(profile.characterName());
    }

    /**
     * Resolves the name to display for a player, falling back to their Minecraft username when no
     * character name is set or when character names are disabled.
     */
    public String getEffectiveName(ServerPlayer player, boolean useCharacterName) {
        if (useCharacterName) {
            Optional<String> characterName = getCharacterName(player.getUUID());
            if (characterName.isPresent()) {
                return characterName.get();
            }
        }
        return player.getGameProfile().getName();
    }

    public CharacterProfile setCharacterName(
            UUID playerId, String characterName, long nowEpochSeconds) {
        CharacterProfile existing = profiles.get(playerId);
        boolean onboarded = existing == null || existing.onboarded();
        CharacterProfile updated =
                new CharacterProfile(playerId, characterName, onboarded, nowEpochSeconds);
        profiles.put(playerId, updated);
        setDirty();
        return updated;
    }

    public void clearCharacterName(UUID playerId) {
        CharacterProfile existing = profiles.get(playerId);
        if (existing == null) {
            return;
        }
        profiles.put(
                playerId,
                new CharacterProfile(
                        playerId, "", existing.onboarded(), existing.lastNameChangeEpochSeconds()));
        setDirty();
    }

    public void markOnboarded(UUID playerId) {
        CharacterProfile existing = profiles.get(playerId);
        if (existing == null) {
            profiles.put(playerId, new CharacterProfile(playerId, "", true, 0L));
        } else if (!existing.onboarded()) {
            profiles.put(
                    playerId,
                    new CharacterProfile(
                            playerId,
                            existing.characterName(),
                            true,
                            existing.lastNameChangeEpochSeconds()));
        } else {
            return;
        }
        setDirty();
    }

    /** Returns a snapshot map of all players who currently have a non-empty character name. */
    public Map<UUID, String> getAllActiveNames() {
        Map<UUID, String> result = new HashMap<>();
        for (CharacterProfile profile : profiles.values()) {
            if (profile.hasCharacterName()) {
                result.put(profile.playerId(), profile.characterName());
            }
        }
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (CharacterProfile profile : profiles.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID(TAG_UUID, profile.playerId());
            entry.putString(TAG_NAME, profile.characterName() == null ? "" : profile.characterName());
            entry.putBoolean(TAG_ONBOARDED, profile.onboarded());
            entry.putLong(TAG_LAST_CHANGE, profile.lastNameChangeEpochSeconds());
            list.add(entry);
        }
        tag.put(TAG_PROFILES, list);
        return tag;
    }

    private static CharacterProfileStore load(CompoundTag tag, HolderLookup.Provider registries) {
        CharacterProfileStore store = new CharacterProfileStore();
        ListTag list = tag.getList(TAG_PROFILES, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!entry.hasUUID(TAG_UUID)) {
                continue;
            }
            UUID uuid = entry.getUUID(TAG_UUID);
            String name = entry.getString(TAG_NAME);
            boolean onboarded = entry.getBoolean(TAG_ONBOARDED);
            long lastChange = entry.getLong(TAG_LAST_CHANGE);
            store.profiles.put(uuid, new CharacterProfile(uuid, name, onboarded, lastChange));
        }
        return store;
    }
}
