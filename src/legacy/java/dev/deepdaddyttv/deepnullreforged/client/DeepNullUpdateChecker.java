package dev.deepdaddyttv.deepnullreforged.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraftforge.fml.ModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Main line release check: once per session, a chat message when a newer release exists. */
public final class DeepNullUpdateChecker {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/DeepDaddyTTV/DeepNull-Reforged/releases/latest";
    private static final String CURSEFORGE_PROJECT_URL = "https://www.curseforge.com/minecraft/mc-mods/deepnull-reforged";

    private static boolean started;
    private static boolean notified;
    private static CompletableFuture<String> pendingRequest;

    private DeepNullUpdateChecker() {
    }

    public static void tick(Minecraft minecraft) {
        if (!DeepNullConfig.isUpdateCheckerEnabled()) {
            pendingRequest = null;
            return;
        }
        if (notified || minecraft.player == null) return;
        if (!started) {
            started = true;
            pendingRequest = CompletableFuture.supplyAsync(DeepNullUpdateChecker::requestLatestVersion);
            return;
        }
        if (pendingRequest == null || !pendingRequest.isDone()) return;
        String latest;
        try {
            latest = pendingRequest.join();
        } catch (Exception exception) {
            LOGGER.debug("DeepNull update check failed", exception);
            latest = null;
        }
        notified = true;
        if (latest == null || !isNewerVersion(latest, localVersion())) return;
        minecraft.player.displayClientMessage(buildUpdateMessage(latest), false);
    }

    private static String localVersion() {
        return ModList.get().getModContainerById(DeepNullReforged.MODID)
                .map(container -> container.getModInfo().getVersion().toString()).orElse("0");
    }

    private static String requestLatestVersion() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(GITHUB_LATEST_RELEASE_API).openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            connection.setRequestProperty("User-Agent", "DeepNull-Reforged-Update-Checker");
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new IllegalStateException("Unexpected GitHub response: " + status);
            try (Reader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
                String version = normalizeVersion(root.has("tag_name") ? root.get("tag_name").getAsString() : "");
                return version.isEmpty() ? null : version;
            }
        } catch (Exception exception) {
            LOGGER.debug("Unable to fetch DeepNull release information", exception);
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static IFormattableTextComponent buildUpdateMessage(String latestVersion) {
        IFormattableTextComponent prefix = new StringTextComponent("[DeepNull Reforged] ").withStyle(TextFormatting.AQUA);
        IFormattableTextComponent body = new StringTextComponent("A newer version is available on CurseForge: v" + latestVersion + " ")
                .withStyle(TextFormatting.YELLOW);
        IFormattableTextComponent link = new StringTextComponent("Open CurseForge").setStyle(Style.EMPTY
                .withColor(TextFormatting.GOLD)
                .setUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, CURSEFORGE_PROJECT_URL))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new StringTextComponent(CURSEFORGE_PROJECT_URL))));
        return prefix.append(body).append(link);
    }

    /** Package-private for tests. Compares only the mod version, so a tag like v4.3.0-forge-1.16.5 reads as 4.3.0. */
    static boolean isNewerVersion(String remoteVersion, String localVersion) {
        List<Integer> remoteParts = versionParts(remoteVersion);
        List<Integer> localParts = versionParts(localVersion);
        int max = Math.max(remoteParts.size(), localParts.size());
        for (int i = 0; i < max; i++) {
            int remote = i < remoteParts.size() ? remoteParts.get(i) : 0;
            int local = i < localParts.size() ? localParts.get(i) : 0;
            if (remote != local) return remote > local;
        }
        return false;
    }

    private static List<Integer> versionParts(String version) {
        String[] rawParts = normalizeVersion(version).split("[^0-9]+");
        List<Integer> parts = new ArrayList<>(rawParts.length);
        for (String rawPart : rawParts) {
            if (!rawPart.isEmpty()) parts.add(Integer.parseInt(rawPart));
        }
        return parts;
    }

    private static String normalizeVersion(String version) {
        String normalized = version == null ? "" : version.trim();
        if (normalized.startsWith("v") || normalized.startsWith("V")) normalized = normalized.substring(1);
        // Release tags carry the loader and Minecraft version after the mod version (v4.3.0-forge-1.16.5).
        // Those numbers aren't part of the mod version, so drop everything after the first dash.
        int dash = normalized.indexOf('-');
        return dash >= 0 ? normalized.substring(0, dash) : normalized;
    }
}
