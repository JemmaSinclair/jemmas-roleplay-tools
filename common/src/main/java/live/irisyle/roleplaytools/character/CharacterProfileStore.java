package live.irisyle.roleplaytools.character;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
    private static final String TAG_ACQUAINTANCES = "acquaintances";
    private static final String TAG_VIEWER = "viewer";
    private static final String TAG_KNOWN = "known";

    private static final SavedData.Factory<CharacterProfileStore> FACTORY =
            new SavedData.Factory<>(CharacterProfileStore::new, CharacterProfileStore::load, null);

    private final Map<UUID, CharacterProfile> profiles = new HashMap<>();
    private final Map<UUID, Set<UUID>> knownByViewer = new HashMap<>();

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

    /**
     * Checks whether {@code viewerId} is allowed to see {@code targetId}'s character name. Players
     * always know themselves.
     */
    public boolean knowsPlayer(UUID viewerId, UUID targetId) {
        if (viewerId == null || targetId == null) {
            return false;
        }
        if (viewerId.equals(targetId)) {
            return true;
        }
        Set<UUID> known = knownByViewer.get(viewerId);
        return known != null && known.contains(targetId);
    }

    /**
     * Grants {@code viewerId} permission to see {@code targetId}'s character name.
     *
     * @return {@code true} if this was a newly recorded introduction
     */
    public boolean recordIntroduction(UUID viewerId, UUID targetId) {
        if (viewerId == null || targetId == null || viewerId.equals(targetId)) {
            return false;
        }
        boolean added = knownByViewer.computeIfAbsent(viewerId, k -> new HashSet<>()).add(targetId);
        if (added) {
            setDirty();
        }
        return added;
    }

    /** Returns an immutable snapshot of all player UUIDs that {@code viewerId} has met. */
    public Set<UUID> getKnownPlayers(UUID viewerId) {
        Set<UUID> known = knownByViewer.get(viewerId);
        if (known == null || known.isEmpty()) {
            return Collections.emptySet();
        }
        return Set.copyOf(known);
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

        ListTag acquaintanceList = new ListTag();
        for (Map.Entry<UUID, Set<UUID>> entry : knownByViewer.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            CompoundTag viewerTag = new CompoundTag();
            viewerTag.putUUID(TAG_VIEWER, entry.getKey());
            ListTag knownTags = new ListTag();
            for (UUID knownId : entry.getValue()) {
                CompoundTag idTag = new CompoundTag();
                idTag.putUUID(TAG_UUID, knownId);
                knownTags.add(idTag);
            }
            viewerTag.put(TAG_KNOWN, knownTags);
            acquaintanceList.add(viewerTag);
        }
        tag.put(TAG_ACQUAINTANCES, acquaintanceList);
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

        ListTag acquaintanceList = tag.getList(TAG_ACQUAINTANCES, Tag.TAG_COMPOUND);
        for (int i = 0; i < acquaintanceList.size(); i++) {
            CompoundTag viewerTag = acquaintanceList.getCompound(i);
            if (!viewerTag.hasUUID(TAG_VIEWER)) {
                continue;
            }
            UUID viewerId = viewerTag.getUUID(TAG_VIEWER);
            ListTag knownTags = viewerTag.getList(TAG_KNOWN, Tag.TAG_COMPOUND);
            Set<UUID> knownSet = new HashSet<>();
            for (int j = 0; j < knownTags.size(); j++) {
                CompoundTag idTag = knownTags.getCompound(j);
                if (idTag.hasUUID(TAG_UUID)) {
                    knownSet.add(idTag.getUUID(TAG_UUID));
                }
            }
            if (!knownSet.isEmpty()) {
                store.knownByViewer.put(viewerId, knownSet);
            }
        }
        return store;
    }
}
