package dev.doctor4t.wathe.cca;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.*;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.game.TeamSizes;
import dev.doctor4t.wathe.game.hidden.HiddenRole;
import dev.doctor4t.wathe.game.hidden.HiddenRoles;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

public class GameWorldComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<GameWorldComponent> KEY = ComponentRegistry.getOrCreate(Wathe.id("game"), GameWorldComponent.class);
    private final World world;

    private boolean lockedToSupporters = false;
    private boolean enableWeights = false;

    public void setWeightsEnabled(boolean enabled) {
        this.enableWeights = enabled;
    }

    public boolean areWeightsEnabled() {
        return enableWeights;
    }

    public enum GameStatus {
        INACTIVE, STARTING, ACTIVE, STOPPING
    }

    private GameMode gameMode = WatheGameModes.MURDER;
    private MapEffect mapEffect = WatheMapEffects.GENERIC;

    private boolean bound = true;

    private GameStatus gameStatus = GameStatus.INACTIVE;
    private int fade = 0;

    private final HashMap<UUID, Role> roles = new HashMap<>();

    private int ticksUntilNextResetAttempt = -1;

    private int psychosActive = 0;

    private UUID looseEndWinner;

    private final HiddenRoles hiddenRoles = new HiddenRoles();
    private @Nullable UUID jesterWinner;
    private float jesterChance = 0.5f;

    private float backfireChancePerInnocentKill = 0.2f;
    private float secretMurderRoundChance = 0f;
    private float debuffMurderRoundChance = 0f;

    private int killerDividend = 5;
    private int vigilanteDividend = 5;

    public GameWorldComponent(World world) {
        this.world = world;
    }

    public void sync() {
        GameWorldComponent.KEY.sync(this.world);
    }

    public boolean isBound() {
        return bound;
    }

    public void setBound(boolean bound) {
        this.bound = bound;
        this.sync();
    }

    public int getFade() {
        return fade;
    }

    public void setFade(int fade) {
        this.fade = MathHelper.clamp(fade, 0, GameConstants.FADE_TIME + GameConstants.FADE_PAUSE);
    }

    public void setGameStatus(GameStatus gameStatus) {
        this.gameStatus = gameStatus;
        this.sync();
    }

    public GameStatus getGameStatus() {
        return gameStatus;
    }

    public boolean isRunning() {
        return this.gameStatus == GameStatus.ACTIVE || this.gameStatus == GameStatus.STOPPING;
    }

    public void addRole(PlayerEntity player, Role role) {
        this.addRole(player.getUuid(), role);
    }

    public void addRole(UUID player, Role role) {
        this.roles.put(player, role);
    }

    public void resetRole(Role role) {
        roles.entrySet().removeIf(entry -> entry.getValue() == role);
    }

    public void setRoles(List<UUID> players, Role role) {
        resetRole(role);

        for (UUID player : players) {
            addRole(player, role);
        }
    }

    public HashMap<UUID, Role> getRoles() {
        return roles;
    }

    public Role getRole(PlayerEntity player) {
        return getRole(player.getUuid());
    }

    public @Nullable Role getRole(UUID uuid) {
        return roles.get(uuid);
    }

    public List<UUID> getAllKillerTeamPlayers() {
        List<UUID> ret = new ArrayList<>();
        roles.forEach((uuid, playerRole) -> {
            if (playerRole.canUseKiller()) {
                ret.add(uuid);
            }
        });

        return ret;
    }

    public List<UUID> getAllWithRole(Role role) {
        List<UUID> ret = new ArrayList<>();
        roles.forEach((uuid, playerRole) -> {
            if (playerRole == role) {
                ret.add(uuid);
            }
        });

        return ret;
    }

    public boolean isRole(@NotNull PlayerEntity player, Role role) {
        return isRole(player.getUuid(), role);
    }

    public boolean isRole(@NotNull UUID uuid, Role role) {
        return this.roles.get(uuid) == role;
    }

    public boolean canUseKillerFeatures(@NotNull PlayerEntity player) {
        return getRole(player) != null && getRole(player).canUseKiller();
    }

    public boolean isInnocent(@NotNull PlayerEntity player) {
        return getRole(player) != null && getRole(player).isInnocent();
    }

    public void clearRoleMap() {
        this.roles.clear();
        this.hiddenRoles.clear();
        this.jesterWinner = null;
        setPsychosActive(0);
    }

    public void queueMapReset() {
        ticksUntilNextResetAttempt = 10;
    }

    public int getPsychosActive() {
        return psychosActive;
    }

    public boolean isPsychoActive() {
        return psychosActive > 0;
    }

    public void setPsychosActive(int psychosActive) {
        this.psychosActive = Math.max(0, psychosActive);
        this.sync();
    }

    public GameMode getGameMode() {
        return gameMode;
    }

    public void setGameMode(GameMode gameMode) {
        this.gameMode = gameMode;
        this.sync();
    }

    public MapEffect getMapEffect() {
        return mapEffect;
    }

    public void setMapEffect(MapEffect mapEffect) {
        this.mapEffect = mapEffect;
        this.sync();
    }

    public UUID getLooseEndWinner() {
        return this.looseEndWinner;
    }

    public void setLooseEndWinner(UUID looseEndWinner) {
        this.looseEndWinner = looseEndWinner;
        this.sync();
    }

    public HiddenRoles getHiddenRoles() {
        return this.hiddenRoles;
    }

    public void addHiddenRole(HiddenRole role, UUID uuid) {
        this.hiddenRoles.add(role, uuid);
        this.sync();
    }

    public boolean isJester(@NotNull PlayerEntity player) {
        return this.hiddenRoles.has(HiddenRole.JESTER, player.getUuid());
    }

    public Set<UUID> getJesters() {
        return this.hiddenRoles.get(HiddenRole.JESTER);
    }

    public boolean isAccomplice(@NotNull PlayerEntity player) {
        return this.hiddenRoles.has(HiddenRole.ACCOMPLICE, player.getUuid());
    }

    public Set<UUID> getAccomplices() {
        return this.hiddenRoles.get(HiddenRole.ACCOMPLICE);
    }

    public boolean isPassengerSide(@NotNull PlayerEntity player) {
        return this.isInnocent(player) && !this.isAccomplice(player);
    }


    public @Nullable UUID getJesterWinner() {
        return this.jesterWinner;
    }

    public void setJesterWinner(@Nullable UUID jesterWinner) {
        this.jesterWinner = jesterWinner;
    }

    public float getJesterChance() {
        return jesterChance;
    }

    public void setJesterChance(float jesterChance) {
        this.jesterChance = jesterChance;
    }

    public boolean isLockedToSupporters() {
        return lockedToSupporters;
    }

    public void setLockedToSupporters(boolean lockedToSupporters) {
        this.lockedToSupporters = lockedToSupporters;
    }

    public float getBackfireChancePerInnocentKill() {
        return backfireChancePerInnocentKill;
    }

    public void setBackfireChancePerInnocentKill(float backfireChancePerInnocentKill) {
        this.backfireChancePerInnocentKill = backfireChancePerInnocentKill;
        this.sync();
    }

    public float getSecretMurderRoundChance() {
        return secretMurderRoundChance;
    }

    public float getDebuffMurderRoundChance() {
        return debuffMurderRoundChance;
    }

    public void setSecretMurderRoundChance(float secretMurderRoundChance) {
        this.secretMurderRoundChance = secretMurderRoundChance;
        this.sync();
    }

    public void setDebuffMurderRoundChance(float debuffMurderRoundChance) {
        this.debuffMurderRoundChance = debuffMurderRoundChance;
        this.sync();
    }

    public int getKillerDividend() {
        return killerDividend;
    }

    public int getKillerCount(int playerCount) {
        return TeamSizes.killers(playerCount);
    }

    public void setKillerDividend(int killerDividend) {
        this.killerDividend = killerDividend;
        this.sync();
    }

    public int getVigilanteDividend() {
        return vigilanteDividend;
    }

    public void setVigilanteDividend(int vigilanteDividend) {
        this.vigilanteDividend = vigilanteDividend;
        this.sync();
    }

    @Override
    public void readFromNbt(@NotNull NbtCompound nbtCompound, RegistryWrapper.WrapperLookup wrapperLookup) {
        this.lockedToSupporters = nbtCompound.getBoolean("LockedToSupporters");
        this.enableWeights = nbtCompound.getBoolean("EnableWeights");

        this.gameMode = WatheGameModes.GAME_MODES.get(Identifier.of(nbtCompound.getString("GameMode")));
        this.mapEffect = WatheMapEffects.MAP_EFFECTS.get(Identifier.of(nbtCompound.getString("MapEffect")));
        this.gameStatus = GameStatus.valueOf(nbtCompound.getString("GameStatus"));

        this.fade = nbtCompound.getInt("Fade");
        this.psychosActive = nbtCompound.getInt("PsychosActive");

        this.backfireChancePerInnocentKill = nbtCompound.getFloat("BackfireChancePerInnocentKill");
        this.secretMurderRoundChance = nbtCompound.getFloat("SecretMurderRoundChance");

        this.killerDividend = nbtCompound.getInt("KillerDividend");
        this.vigilanteDividend = nbtCompound.getInt("VigilanteDividend");

        for (Role role : WatheRoles.ROLES) {
            this.setRoles(uuidListFromNbt(nbtCompound, role.identifier().toString()), role);
        }

        if (nbtCompound.contains("JesterChance")) this.jesterChance = nbtCompound.getFloat("JesterChance");

        if (nbtCompound.contains("LooseEndWinner")) {
            this.looseEndWinner = nbtCompound.getUuid("LooseEndWinner");
        } else {
            this.looseEndWinner = null;
        }
    }

    private ArrayList<UUID> uuidListFromNbt(NbtCompound nbtCompound, String listName) {
        ArrayList<UUID> ret = new ArrayList<>();
        for (NbtElement e : nbtCompound.getList(listName, NbtElement.INT_ARRAY_TYPE)) {
            ret.add(NbtHelper.toUuid(e));
        }
        return ret;
    }

    @Override
    public void writeToNbt(@NotNull NbtCompound nbtCompound, RegistryWrapper.WrapperLookup wrapperLookup) {
        nbtCompound.putBoolean("LockedToSupporters", lockedToSupporters);
        nbtCompound.putBoolean("EnableWeights", enableWeights);

        nbtCompound.putString("GameMode", this.gameMode != null ? this.gameMode.identifier.toString() : "");
        nbtCompound.putString("MapEffect", this.mapEffect != null ? this.mapEffect.identifier.toString() : "");
        nbtCompound.putString("GameStatus", this.gameStatus.toString());

        nbtCompound.putInt("Fade", fade);
        nbtCompound.putInt("PsychosActive", psychosActive);

        nbtCompound.putFloat("BackfireChancePerInnocentKill", backfireChancePerInnocentKill);
        nbtCompound.putFloat("SecretMurderRoundChance", secretMurderRoundChance);

        nbtCompound.putInt("KillerDividend", killerDividend);
        nbtCompound.putInt("VigilanteDividend", vigilanteDividend);

        this.writeRoles(nbtCompound, this.roles::get);

        if (this.looseEndWinner != null) nbtCompound.putUuid("LooseEndWinner", this.looseEndWinner);
        nbtCompound.putFloat("JesterChance", jesterChance);
    }

    @Override
    public void writeSyncPacket(RegistryByteBuf buf, ServerPlayerEntity recipient) {
        NbtCompound tag = new NbtCompound();
        this.writeToNbt(tag, buf.getRegistryManager());
        if (this.canUseKillerFeatures(recipient)) this.writeRoles(tag, this::roleSeenByKillers);
        buf.writeNbt(tag);
    }

    private @Nullable Role roleSeenByKillers(UUID uuid) {
        return this.hiddenRoles.has(HiddenRole.ACCOMPLICE, uuid) ? WatheRoles.KILLER : this.roles.get(uuid);
    }

    private void writeRoles(NbtCompound nbtCompound, Function<UUID, Role> view) {
        for (Role role : WatheRoles.ROLES) {
            nbtCompound.put(role.identifier().toString(), nbtFromUuidList(this.uuidsSeenAs(role, view)));
        }
    }

    private List<UUID> uuidsSeenAs(Role role, Function<UUID, Role> view) {
        List<UUID> uuids = new ArrayList<>();
        for (UUID uuid : this.roles.keySet()) {
            if (view.apply(uuid) == role) uuids.add(uuid);
        }
        return uuids;
    }

    private NbtList nbtFromUuidList(List<UUID> list) {
        NbtList ret = new NbtList();
        for (UUID player : list) {
            ret.add(NbtHelper.fromUuid(player));
        }
        return ret;
    }

    @Override
    public void clientTick() {
        tickCommon();

        if (this.isRunning()) {
            gameMode.tickClientGameLoop();
        }
    }


    @Override
    public void serverTick() {
        tickCommon();

        if (!(this.world instanceof ServerWorld serverWorld)) {
            return;
        }

        MapVariablesWorldComponent areas = MapVariablesWorldComponent.KEY.get(serverWorld);

        // attempt to reset the play area
        if (--ticksUntilNextResetAttempt == 0) {
            if (GameFunctions.tryResetTrain(serverWorld)) {
                queueMapReset();
            } else {
                ticksUntilNextResetAttempt = -1;
            }
        }

        // if not running and spectators or not in lobby reset them
        if (serverWorld.getTime() % 20 == 0) {
            for (ServerPlayerEntity player : serverWorld.getPlayers()) {
                if (!isRunning() && (player.isSpectator() && serverWorld.getServer().getPermissionLevel(player.getGameProfile()) < 2 || (GameFunctions.isPlayerAliveAndSurvival(player) && areas.playArea.contains(player.getPos())))) {
                    GameFunctions.resetPlayer(player);
                }
            }
        }

        if (serverWorld.getServer().getOverworld().equals(serverWorld)) {
            TrainWorldComponent trainComponent = TrainWorldComponent.KEY.get(serverWorld);

            // spectator limits
            if (trainComponent.getSpeed() > 0) {
                for (ServerPlayerEntity player : serverWorld.getPlayers()) {
                    if (!GameFunctions.isPlayerAliveAndSurvival(player) && isBound()) {
                        GameFunctions.limitPlayerToBox(player, areas.playArea);
                    }
                }
            }

            if (this.isRunning()) {
                for (ServerPlayerEntity player : serverWorld.getPlayers()) {
                    if (GameFunctions.isPlayerAliveAndSurvival(player)) {
                        // kill players who fell off the train
                        if (player.getY() < areas.playArea.minY) {
                            GameFunctions.killPlayer(player, false, player.getLastAttacker() instanceof PlayerEntity killerPlayer ? killerPlayer : null, GameConstants.DeathReasons.FELL_OUT_OF_TRAIN);
                        }

                        // put players with no role in spectator mode
                        if (GameWorldComponent.KEY.get(world).getRole(player) == null) {
                            player.changeGameMode(net.minecraft.world.GameMode.SPECTATOR);
                        }
                    }

                }


                // run game loop logic
                gameMode.tickServerGameLoop(serverWorld, this);
            }
        }

        if (serverWorld.getTime() % 20 == 0) {
            this.sync();
        }
    }

    private void tickCommon() {
        if (gameMode == null) {
            gameMode = WatheGameModes.MURDER;
        }
        if (mapEffect == null) {
            mapEffect = WatheMapEffects.HARPY_EXPRESS_NIGHT;
        }

        // fade and start / stop game
        if (this.getGameStatus() == GameStatus.STARTING || this.getGameStatus() == GameStatus.STOPPING) {
            this.setFade(fade + 1);

            if (this.getFade() >= GameConstants.FADE_TIME + GameConstants.FADE_PAUSE) {
                if (world instanceof ServerWorld serverWorld) {
                    if (this.getGameStatus() == GameStatus.STARTING)
                        GameFunctions.initializeGame(serverWorld);
                    if (this.getGameStatus() == GameStatus.STOPPING)
                        GameFunctions.finalizeGame(serverWorld);
                }
            }
        } else if (this.getGameStatus() == GameStatus.ACTIVE || this.getGameStatus() == GameStatus.INACTIVE) {
            this.setFade(fade - 1);
        }

        if (this.isRunning()) {
            gameMode.tickCommonGameLoop();
        }
    }

}
