package com.mimistudio.mimiafk.utils;

import org.bukkit.Bukkit;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerTextures;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ItemUtils {

    private static final Pattern TEXTURE_URL_PATTERN = Pattern.compile("\"url\"\\s*:\\s*\"(https?://textures\\.minecraft\\.net/texture/[A-Za-z0-9]+)\"");
    private static final Pattern BASE64_VALUE_PATTERN = Pattern.compile("value\\s*[:=]\\s*\"([A-Za-z0-9+/=]+)\"");

    public static void applyHeadTexture(Logger logger, SkullMeta meta, String textureSource) {
        try {
            String resolvedTextureUrl = resolveTextureUrl(textureSource);
            if (resolvedTextureUrl == null || resolvedTextureUrl.isBlank()) {
                logger.warning("Could not resolve head texture source: " + textureSource);
                return;
            }

            resolvedTextureUrl = resolvedTextureUrl.replace("http://", "https://");

            org.bukkit.profile.PlayerProfile profile = Bukkit.createPlayerProfile(UUID.randomUUID(), "mimiafk_head");
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(URI.create(resolvedTextureUrl).toURL());
            profile.setTextures(textures);
            meta.setOwnerProfile(profile);
        } catch (Exception exception) {
            logger.warning("Could not apply texture to head item: " + textureSource);
        }
    }

    private static String resolveTextureUrl(String textureSource) {
        if (textureSource == null || textureSource.isBlank()) {
            return null;
        }

        String trimmed = textureSource.trim();
        if (trimmed.startsWith("http://textures.minecraft.net/texture/") || trimmed.startsWith("https://textures.minecraft.net/texture/")) {
            return trimmed;
        }

        if (trimmed.contains("minecraft-heads.com/custom-heads/head/")) {
            return resolveMinecraftHeadsPage(trimmed);
        }

        return decodeTextureUrl(trimmed);
    }

    private static String decodeTextureUrl(String base64Texture) {
        try {
            String decoded = new String(Base64.getDecoder().decode(base64Texture), StandardCharsets.UTF_8);
            Matcher matcher = TEXTURE_URL_PATTERN.matcher(decoded);
            if (matcher.find()) {
                return matcher.group(1);
            }
        } catch (IllegalArgumentException ignored) {
        }
        return null;
    }

    private static String resolveMinecraftHeadsPage(String pageUrl) {
        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(pageUrl).toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            connection.setRequestProperty("User-Agent", "MimiAFK/1.0");

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            String page = response.toString()
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace("&amp;", "&");

            Matcher base64Matcher = BASE64_VALUE_PATTERN.matcher(page);
            if (base64Matcher.find()) {
                return decodeTextureUrl(base64Matcher.group(1));
            }

            Matcher urlMatcher = TEXTURE_URL_PATTERN.matcher(page);
            if (urlMatcher.find()) {
                return urlMatcher.group(1);
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
