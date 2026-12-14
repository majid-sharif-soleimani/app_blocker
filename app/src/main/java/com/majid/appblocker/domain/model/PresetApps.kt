package com.majid.appblocker.domain.model

/**
 * Default selectable social media apps shown out of the box.
 */
object PresetApps {

    val linkedIn = BlockedApp(
        id = "preset:linkedin",
        displayName = "LinkedIn",
        packageNames = setOf(
            "com.linkedin.android",
            "com.linkedin.android.lite",
        ),
        aliases = setOf("linkedin", "linked in"),
        isPreset = true,
    )

    val facebook = BlockedApp(
        id = "preset:facebook",
        displayName = "Facebook",
        packageNames = setOf(
            "com.facebook.katana",
            "com.facebook.lite",
        ),
        aliases = setOf("facebook", "facebook lite"),
        isPreset = true,
    )

    val instagram = BlockedApp(
        id = "preset:instagram",
        displayName = "Instagram",
        packageNames = setOf(
            "com.instagram.android",
            "com.instagram.lite",
        ),
        aliases = setOf("instagram", "instagram lite"),
        isPreset = true,
    )

    val tikTok = BlockedApp(
        id = "preset:tiktok",
        displayName = "TikTok",
        packageNames = setOf(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.zhiliaoapp.musically.go",
            "com.ss.android.ugc.trill.go",
        ),
        aliases = setOf("tiktok", "tik tok", "tiktok lite"),
        isPreset = true,
    )

    val all: List<BlockedApp> = listOf(
        linkedIn,
        facebook,
        instagram,
        tikTok,
    )
}
