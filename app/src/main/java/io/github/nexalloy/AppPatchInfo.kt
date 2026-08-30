package io.github.nexalloy

import io.github.nexalloy.morphe.youtube.YouTubePatches

class AppPatchInfo(val appName: String, val packageName: String, val patches: Array<Patch>)

val appPatchConfigurations = listOf(
    AppPatchInfo("YouTube", "com.google.android.youtube", YouTubePatches),
)

val patchesByPackage = appPatchConfigurations.associate { it.packageName to it.patches }
