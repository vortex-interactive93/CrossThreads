package com.crossthreads.bible.data.model

import androidx.annotation.DrawableRes
import com.crossthreads.bible.R

enum class PerspectiveLens(
    val id: String,
    val title: String,
    @get:DrawableRes val drawableRes: Int,
    val description: String,
    val sampleKeys: List<String>
) {
    PEACE(
        id = "PEACE",
        title = "Peace & Anxiety",
        drawableRes = R.drawable.lens_peace_anxiety,
        description = "Divine calm and rest for anxious thoughts.",
        sampleKeys = listOf("PHP 4:6", "JHN 14:27", "MAT 11:28", "ISA 26:3", "PSA 4:8", "PSA 91:1", "1PE 5:7", "PSA 29:11", "COL 3:15")
    ),
    GRIEF(
        id = "GRIEF",
        title = "Grief & Comfort",
        drawableRes = R.drawable.lens_grief_comfort,
        description = "Tender comfort and hope in times of sorrow.",
        sampleKeys = listOf("PSA 23:4", "LAM 3:22", "2CO 1:3", "REV 21:4", "MAT 5:4", "PSA 34:18", "PSA 147:3", "ISA 61:3", "JHN 11:25")
    ),
    WISDOM(
        id = "WISDOM",
        title = "Wisdom & Direction",
        drawableRes = R.drawable.lens_wisdom_direction,
        description = "Practical wisdom and guidance for daily life.",
        sampleKeys = listOf("PRO 3:5", "PSA 119:105", "JAS 1:5", "PSA 32:8", "PRO 16:3", "PRO 4:23", "PRO 1:7", "PRO 16:9", "PSA 25:4")
    ),
    GRACE(
        id = "GRACE",
        title = "Grace & Forgiveness",
        drawableRes = R.drawable.lens_grace_forgiveness,
        description = "Boundless mercy, forgiveness, and renewal.",
        sampleKeys = listOf("EPH 2:8", "ROM 5:8", "1JN 1:9", "PSA 103:12", "ROM 8:1", "ISA 53:5", "2CO 5:17", "HEB 4:16", "COL 1:14")
    ),
    PERSEVERANCE(
        id = "PERSEVERANCE",
        title = "Perseverance",
        drawableRes = R.drawable.lens_perseverance,
        description = "Unshakeable endurance, courage, and strength.",
        sampleKeys = listOf("ROM 8:28", "ISA 40:31", "2CO 12:9", "GAL 6:9", "HEB 12:2", "JAS 1:2", "2TI 4:7", "ROM 5:3", "1CO 15:58")
    ),
    CHRIST(
        id = "CHRIST",
        title = "Christ & Covenant",
        drawableRes = R.drawable.lens_christ_covenant,
        description = "Scriptural threads fulfilled in Christ Jesus.",
        sampleKeys = listOf("JHN 1:1", "GEN 3:15", "EXO 12:13", "ISA 9:6", "MIC 5:2", "HEB 1:1", "REV 22:13", "COL 1:15", "ACT 4:12")
    ),
    HOPE(
        id = "HOPE",
        title = "Hope & Purpose",
        drawableRes = R.drawable.lens_peace_anxiety,
        description = "Divine promise, identity, and future hope in Christ.",
        sampleKeys = listOf("JER 29:11", "ROM 15:13", "PSA 42:11", "1PE 1:3", "ISA 40:29", "EPH 1:18", "HEB 6:19", "ROM 8:24")
    ),
    STRENGTH(
        id = "STRENGTH",
        title = "Courage & Strength",
        drawableRes = R.drawable.lens_wisdom_direction,
        description = "Boldness, God's protection, and strength in weakness.",
        sampleKeys = listOf("JOS 1:9", "PSA 27:1", "ISA 41:10", "2TI 1:7", "PSA 46:1", "1CO 16:13", "EPH 6:10", "PSA 18:2")
    ),
    LOVE(
        id = "LOVE",
        title = "Love & Fellowship",
        drawableRes = R.drawable.lens_grief_comfort,
        description = "Brotherly love, sacrificial care, and divine affection.",
        sampleKeys = listOf("1CO 13:4", "1JN 4:19", "JHN 13:34", "ROM 12:9", "COL 3:14", "1PE 4:8", "1JN 3:18", "JHN 15:13")
    ),
    FAITH(
        id = "FAITH",
        title = "Faith & Trust",
        drawableRes = R.drawable.lens_perseverance,
        description = "Unshakable trust and believing God's promises.",
        sampleKeys = listOf("HEB 11:1", "2CO 5:7", "PRO 3:6", "MRK 11:24", "ROM 10:17", "GAL 2:20", "PSA 37:5", "HEB 11:6")
    )
}
