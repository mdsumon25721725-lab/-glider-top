package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.Color
import com.example.R

/**
 * Single registry for all apps & games connected to Glider Mail (@glider.top OTP Hub).
 *
 * HOW TO ADD YOUR OWN APP:
 * Add a new `StoreApp(...)` entry inside `items` below with a unique `id` and `senderEmail`.
 * Both the App Launcher, Split-View OTP Tester, and Security Dashboard will pick it up automatically.
 */
object AppCatalog {

  val items: List<StoreApp> =
    listOf(
      StoreApp(
        id = "game_zone",
        name = "Glider Game Zone",
        developer = "Glider Arcade",
        category = AppCategory.GAMES,
        tagline = "Arcade tournaments, leaderboards & instant OTP login",
        description =
          "Launch multiplayer mini-games, save your high scores, and compete in weekly cups using " +
            "your @glider.top ID secured with 6-digit verification codes delivered right to Glider Mail.",
        rating = 4.9f,
        reviewCount = "28.4K",
        downloads = "1.2M+",
        sizeLabel = "148 MB",
        version = "2.4.1",
        senderEmail = "verify@gamezone.glider.top",
        accentColor = Color(0xFF0B63F6),
        secondaryColor = Color(0xFF06B6D4),
        icon = Icons.Rounded.SportsEsports,
        requestedScopes =
          listOf(AppScope.GLIDER_ID, AppScope.BASIC_PROFILE, AppScope.LEADERBOARDS, AppScope.CLOUD_SYNC),
        highlights = listOf("6-digit OTP login", "Global leaderboards", "Cloud saves"),
        isFeatured = true,
        heroBannerRes = R.drawable.img_hero_nebula,
      ),
      StoreApp(
        id = "glider_tube",
        name = "Glider Tube",
        developer = "Glider Media",
        category = AppCategory.MEDIA,
        tagline = "Creator videos, livestreams & playlists with @glider.top",
        description =
          "Watch tech tutorials, gaming highlights, and music streams without sharing your personal " +
            "Gmail. Sign in seamlessly using your Glider Mail 6-digit verification code.",
        rating = 4.8f,
        reviewCount = "19.2K",
        downloads = "940K+",
        sizeLabel = "72 MB",
        version = "3.0.4",
        senderEmail = "security@tube.glider.top",
        accentColor = Color(0xFFDC2626),
        secondaryColor = Color(0xFFF97316),
        icon = Icons.Rounded.PlayCircle,
        requestedScopes = listOf(AppScope.GLIDER_ID, AppScope.BASIC_PROFILE, AppScope.CLOUD_SYNC),
        highlights = listOf("Subscriptions & history", "HD streams", "OTP sign-in"),
        isFeatured = true,
        heroBannerRes = R.drawable.img_hero_beats,
      ),
      StoreApp(
        id = "glider_store",
        name = "Glider Store",
        developer = "Glider Platform",
        category = AppCategory.TOOLS,
        tagline = "Discover and connect apps built for the @glider.top ecosystem",
        description =
          "Browse verified apps, games, and developer tools linked to your universal @glider.top " +
            "identity. Manage updates and review app permissions from one central hub.",
        rating = 4.9f,
        reviewCount = "14.6K",
        downloads = "1.5M+",
        sizeLabel = "36 MB",
        version = "2.1.0",
        senderEmail = "auth@store.glider.top",
        accentColor = Color(0xFF00897B),
        secondaryColor = Color(0xFF14B8A6),
        icon = Icons.Rounded.Storefront,
        requestedScopes = listOf(AppScope.GLIDER_ID, AppScope.BASIC_PROFILE),
        highlights = listOf("Verified apps", "One-ID sign-in", "Permission audit"),
        isFeatured = true,
        heroBannerRes = R.drawable.img_hero_workspace,
      ),
      StoreApp(
        id = "glider_docs",
        name = "Glider Docs",
        developer = "Glider Workspace",
        category = AppCategory.PRODUCTIVITY,
        tagline = "Notes, docs & shared drafts protected by 2-step OTP",
        description =
          "Draft crisp documents, project briefs, and checklists connected to your @glider.top " +
            "workspace with real-time security alerts inside Glider Mail.",
        rating = 4.8f,
        reviewCount = "11.9K",
        downloads = "620K+",
        sizeLabel = "42 MB",
        version = "3.1.0",
        senderEmail = "noreply@docs.glider.top",
        accentColor = Color(0xFF0284C7),
        secondaryColor = Color(0xFF38BDF8),
        icon = Icons.Rounded.CloudDone,
        requestedScopes = listOf(AppScope.GLIDER_ID, AppScope.BASIC_PROFILE, AppScope.CLOUD_SYNC),
        highlights = listOf("Offline-first notes", "Markdown & tables", "2-step secured"),
      ),
      StoreApp(
        id = "glider_chat",
        name = "Glider Chat",
        developer = "Glider Social",
        category = AppCategory.SOCIAL,
        tagline = "Private messaging using only your @glider.top handle",
        description =
          "Message teammates and friends by @glider.top username with zero phone number exposure. " +
            "New device sign-ins trigger an instant 6-digit OTP email.",
        rating = 4.6f,
        reviewCount = "9.8K",
        downloads = "540K+",
        sizeLabel = "58 MB",
        version = "2.0.2",
        senderEmail = "verify@chat.glider.top",
        accentColor = Color(0xFF2563EB),
        secondaryColor = Color(0xFF60A5FA),
        icon = Icons.Rounded.Forum,
        requestedScopes = listOf(AppScope.GLIDER_ID, AppScope.BASIC_PROFILE),
        highlights = listOf("Handle-only chat", "Instant OTP check", "Group channels"),
      ),
      StoreApp(
        id = "pulsewave_audio",
        name = "PulseWave",
        developer = "Harmonic Labs",
        category = AppCategory.MEDIA,
        tagline = "Spatial music mixes, focus radio, and podcast queues",
        description =
          "Carry your favorites, listening streaks, and equalizer presets across devices with " +
            "@glider.top OTP verification.",
        rating = 4.7f,
        reviewCount = "7.4K",
        downloads = "410K+",
        sizeLabel = "64 MB",
        version = "1.9.4",
        senderEmail = "auth@pulsewave.glider.top",
        accentColor = Color(0xFFD97706),
        secondaryColor = Color(0xFFF59E0B),
        icon = Icons.Rounded.GraphicEq,
        requestedScopes = listOf(AppScope.GLIDER_ID, AppScope.BASIC_PROFILE, AppScope.CLOUD_SYNC),
        highlights = listOf("Focus stems", "Lossless queue", "Sleep timer"),
      ),
      StoreApp(
        id = "keyvault",
        name = "KeyVault",
        developer = "Glider Security",
        category = AppCategory.TOOLS,
        tagline = "Recovery codes and connected session vault",
        description =
          "Store backup codes, secrets, and audit logs secured by your central @glider.top " +
            "2-step verification hub.",
        rating = 4.9f,
        reviewCount = "6.2K",
        downloads = "380K+",
        sizeLabel = "29 MB",
        version = "1.5.8",
        senderEmail = "security@vault.glider.top",
        accentColor = Color(0xFF0F766E),
        secondaryColor = Color(0xFF2DD4BF),
        icon = Icons.Rounded.Lock,
        requestedScopes = listOf(AppScope.GLIDER_ID, AppScope.BASIC_PROFILE, AppScope.CLOUD_SYNC),
        highlights = listOf("Backup codes", "Session audit", "Local encrypted"),
      ),
      StoreApp(
        id = "dev_sandbox",
        name = "Glider DevKit",
        developer = "Glider Platform",
        category = AppCategory.TOOLS,
        tagline = "Test @glider.top OTP payloads & webhook claims",
        description =
          "Built for developers integrating 6-digit @glider.top OTP login into external web or " +
            "Android apps. Inspect claims and copy boilerplate snippets.",
        rating = 4.9f,
        reviewCount = "3.7K",
        downloads = "180K+",
        sizeLabel = "21 MB",
        version = "3.0.1",
        senderEmail = "dev@devkit.glider.top",
        accentColor = Color(0xFF334155),
        secondaryColor = Color(0xFF0B63F6),
        icon = Icons.Rounded.Code,
        requestedScopes = listOf(AppScope.GLIDER_ID, AppScope.BASIC_PROFILE),
        highlights = listOf("OTP API template", "JWT preview", "Firebase ready"),
      ),
    )

  fun findById(id: String): StoreApp? = items.firstOrNull { it.id == id }
}
