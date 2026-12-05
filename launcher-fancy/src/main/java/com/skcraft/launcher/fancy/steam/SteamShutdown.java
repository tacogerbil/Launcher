package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.SteamIntegration.Sleeper;
import com.skcraft.launcher.fancy.steam.SteamIntegration.SteamContext;

import java.io.IOException;
import java.util.function.BooleanSupplier;

/**
 * Coordinates graceful Steam shutdown and optional force-close fallback before editing Steam files.
 */
final class SteamShutdown {

    static final long SHUTDOWN_TIMEOUT_MS = 30_000L;
    static final long FORCE_KILL_TIMEOUT_MS = 10_000L;
    static final long POLL_INTERVAL_MS = 500L;

    enum Outcome {
        NOT_RUNNING,
        STOPPED,
        DECLINED
    }

    private final SteamProcess process;
    private final Sleeper sleeper;

    SteamShutdown(SteamProcess process, Sleeper sleeper) {
        this.process = process;
        this.sleeper = sleeper;
    }

    Outcome shutdownIfRunning(SteamContext ctx, BooleanSupplier confirmRestart,
            BooleanSupplier confirmForceClose) throws IOException {
        if (!process.isRunning(ctx.steamDir, ctx.platform)) {
            return Outcome.NOT_RUNNING;
        }
        if (!confirmRestart.getAsBoolean()) {
            return Outcome.DECLINED;
        }
        process.shutdown(ctx.steamDir, ctx.platform);
        waitForExit(ctx, SHUTDOWN_TIMEOUT_MS);
        if (!process.isRunning(ctx.steamDir, ctx.platform)) {
            return Outcome.STOPPED;
        }
        if (!confirmForceClose.getAsBoolean()) {
            return Outcome.DECLINED;
        }
        process.forceKill(ctx.steamDir, ctx.platform);
        waitForExit(ctx, FORCE_KILL_TIMEOUT_MS);
        if (process.isRunning(ctx.steamDir, ctx.platform)) {
            throw new IOException("Steam could not be closed.");
        }
        return Outcome.STOPPED;
    }

    private void waitForExit(SteamContext ctx, long timeoutMs) throws IOException {
        long waited = 0;
        while (waited < timeoutMs && process.isRunning(ctx.steamDir, ctx.platform)) {
            try {
                sleeper.sleep(POLL_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while waiting for Steam to close.");
            }
            waited += POLL_INTERVAL_MS;
        }
    }
}
