package com.mimistudio.mimiafk.data;

import java.util.UUID;

public record LeaderboardEntry(UUID uuid, String username, double voids, long afkTimeSeconds) {
}
