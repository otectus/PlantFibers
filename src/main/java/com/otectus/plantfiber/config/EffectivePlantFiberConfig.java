package com.otectus.plantfiber.config;

import java.lang.ref.WeakReference;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.LevelReader;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The views of gameplay config that mod code is allowed to read. Each view is one immutable
 * {@link GameplayConfigSnapshot}, published atomically, so a single operation never mixes generations.
 *
 * <ul>
 *   <li><b>Local</b> — this installation's own COMMON file, or {@link GameplayConfigSnapshot#DEFAULTS}
 *       before it loads. It is the only authority on a logical server.</li>
 *   <li><b>Remote</b> — the snapshot the joined server sent. It is tied to the connection it arrived
 *       on and is ignored as soon as that connection closes, so a failed login, a disconnect or a
 *       return to the title screen can never leave a stale server value behind.</li>
 *   <li><b>Recipe load</b> — the local view frozen at the start of one server resource reload, so every
 *       {@code plantfiber:config} data condition in that reload sees the same flags. It never reads the
 *       remote view.</li>
 * </ul>
 *
 * <p>An integrated server and its client share this class. Server-side code with a level therefore
 * uses {@link #forLevel}, which returns the local view on the logical server whatever any client has
 * received; only code on the logical client sees the remote view.
 */
public final class EffectivePlantFiberConfig {
    private static volatile GameplayConfigSnapshot local = GameplayConfigSnapshot.DEFAULTS;
    @Nullable
    private static volatile RemoteView remote;
    @Nullable
    private static volatile GameplayConfigSnapshot recipeLoad;

    private EffectivePlantFiberConfig() {
    }

    /** This installation's own settings: the authority for every server-side decision. */
    public static GameplayConfigSnapshot local() {
        return local;
    }

    /** What the logical client uses: the joined server's snapshot while connected, else the local view. */
    public static GameplayConfigSnapshot client() {
        RemoteView view = remote;
        return view != null && view.isLive() ? view.snapshot() : local;
    }

    /** The view for code that knows its level: local on the logical server, {@link #client()} on the client. */
    public static GameplayConfigSnapshot forLevel(LevelReader level) {
        return level.isClientSide() ? client() : local;
    }

    /**
     * For hooks that receive no level, such as {@code Item#getMaxDamage(ItemStack)} and tooltips. On the
     * running server's thread it is the local view; on any other thread (the client, menus before a
     * world exists, data generation) it is {@link #client()}, which falls back to the local view whenever
     * no server connection is open.
     */
    public static GameplayConfigSnapshot contextFree() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.isSameThread()) {
            return local;
        }
        return client();
    }

    /** The view {@code plantfiber:config} data conditions evaluate against. */
    public static GameplayConfigSnapshot recipeLoad() {
        GameplayConfigSnapshot frozen = recipeLoad;
        return frozen != null ? frozen : local;
    }

    /** Freeze the current local view for the server resource reload that is starting. */
    public static void beginRecipeLoad() {
        recipeLoad = local;
    }

    /** Publish a complete replacement of the local view. */
    public static void publishLocal(GameplayConfigSnapshot snapshot) {
        local = Objects.requireNonNull(snapshot, "snapshot");
    }

    /** Rebuild the local view from the COMMON spec; a no-op until the spec has loaded. */
    public static boolean refreshLocalFromSpec() {
        if (!PlantFiberConfig.SPEC.isLoaded()) {
            return false;
        }
        publishLocal(PlantFiberConfig.snapshot());
        return true;
    }

    /** Adopt the snapshot a server sent over {@code connection}; it lapses when the connection closes. */
    public static void acceptRemote(GameplayConfigSnapshot snapshot, Connection connection) {
        remote = new RemoteView(Objects.requireNonNull(snapshot, "snapshot"), new WeakReference<>(connection));
    }

    public static void clearRemote() {
        remote = null;
    }

    private record RemoteView(GameplayConfigSnapshot snapshot, WeakReference<Connection> connection) {
        boolean isLive() {
            Connection open = connection.get();
            return open != null && open.isConnected();
        }
    }
}
