package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.ReadingPlan
import com.crossthreads.bible.data.model.ReadingPlanDay

class ReadingPlanRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_plans_prefs", Context.MODE_PRIVATE)

    companion object {
        const val PLAN_JOHN_21 = "john_21"
        const val PLAN_THREADS_30 = "scripture_threads_30"
        const val PLAN_PSALMS_PROVERBS_14 = "psalms_proverbs_14"
        const val PLAN_NT_30 = "nt_foundations_30"
    }

    val allPlans: List<ReadingPlan> = listOf(
        ReadingPlan(
            id = PLAN_JOHN_21,
            title = "Gospel of John in 21 Days",
            description = "Walk through the 21 chapters of John to witness the divine word, signs, and resurrection of Jesus.",
            totalDays = 21,
            category = "Gospel & Life of Christ",
            days = listOf(
                ReadingPlanDay(1, "The Eternal Word", "JHN", 1, "The Word was with God and became flesh to reveal divine glory.", 1),
                ReadingPlanDay(2, "Water to Wine", "JHN", 2, "Jesus manifests His glory at Cana, pointing to the new covenant joy.", 11),
                ReadingPlanDay(3, "Born Again & God's Love", "JHN", 3, "God so loved the world that He gave His Son for eternal life.", 16),
                ReadingPlanDay(4, "Living Water", "JHN", 4, "Jesus offers living water at the well that springs up into everlasting life.", 14),
                ReadingPlanDay(5, "Authority of the Son", "JHN", 5, "Whoever hears My word and believes has passed from death to life.", 24),
                ReadingPlanDay(6, "The Bread of Life", "JHN", 6, "I am the bread of life; whoever comes to Me shall not hunger.", 35),
                ReadingPlanDay(7, "Rivers of Living Water", "JHN", 7, "Out of his heart will flow rivers of living water through the Spirit.", 37),
                ReadingPlanDay(8, "Light of the World", "JHN", 8, "Whoever follows Me will not walk in darkness but have the light of life.", 12),
                ReadingPlanDay(9, "Healing the Blind", "JHN", 9, "One thing I know: I was blind, but now I see.", 25),
                ReadingPlanDay(10, "The Good Shepherd", "JHN", 10, "The good shepherd lays down His life for the sheep.", 11),
                ReadingPlanDay(11, "Resurrection & Life", "JHN", 11, "I am the resurrection and the life; whoever believes shall live.", 25),
                ReadingPlanDay(12, "Triumphant Entry", "JHN", 12, "If anyone serves Me, he must follow Me; where I am, My servant will be.", 26),
                ReadingPlanDay(13, "Washing Feet & New Command", "JHN", 13, "Love one another as I have loved you.", 34),
                ReadingPlanDay(14, "Way, Truth, & Life", "JHN", 14, "No one comes to the Father except through Me.", 6),
                ReadingPlanDay(15, "The True Vine", "JHN", 15, "Abide in Me, and I in you; apart from Me you can do nothing.", 5),
                ReadingPlanDay(16, "Promise of the Spirit", "JHN", 16, "In the world you will have tribulation, but take heart; I have overcome the world.", 33),
                ReadingPlanDay(17, "High Priestly Prayer", "JHN", 17, "This is eternal life, that they know You the only true God.", 3),
                ReadingPlanDay(18, "Arrest & Trial", "JHN", 18, "For this purpose I was born and came into the world: to bear witness to the truth.", 37),
                ReadingPlanDay(19, "Crucifixion", "JHN", 19, "When Jesus had received the sour wine, He said: It is finished.", 30),
                ReadingPlanDay(20, "Empty Tomb", "JHN", 20, "Blessed are those who have not seen and yet have believed.", 29),
                ReadingPlanDay(21, "Restoration of Peter", "JHN", 21, "Feed My sheep. Follow Me.", 15)
            )
        ),
        ReadingPlan(
            id = PLAN_THREADS_30,
            title = "30-Day Scripture Threads",
            description = "Trace 30 key chapters connecting Old Testament promises to New Testament fulfillment.",
            totalDays = 30,
            category = "Cross-References & Covenant",
            days = listOf(
                ReadingPlanDay(1, "Creation & Beginning", "GEN", 1, "God creates the heavens and earth by His word.", 1),
                ReadingPlanDay(2, "The Fall & Redemption Seed", "GEN", 3, "The first promise of the offspring who crushes the serpent.", 15),
                ReadingPlanDay(3, "The Call of Abraham", "GEN", 12, "All nations of the earth will be blessed through Abraham's seed.", 3),
                ReadingPlanDay(4, "Sacrifice on Moriah", "GEN", 22, "God will provide Himself the lamb for a burnt offering.", 8),
                ReadingPlanDay(5, "The Passover Lamb", "EXO", 12, "When I see the blood, I will pass over you.", 13),
                ReadingPlanDay(6, "The Ten Commandments", "EXO", 20, "I am the Lord your God who brought you out of bondage.", 2),
                ReadingPlanDay(7, "The Suffering Messiah Psalm", "PSA", 22, "My God, my God, why have you forsaken me?", 1),
                ReadingPlanDay(8, "The Lord is My Shepherd", "PSA", 23, "The Lord is my shepherd; I shall not want.", 1),
                ReadingPlanDay(9, "Priest in Melchizedek", "PSA", 110, "You are a priest forever after the order of Melchizedek.", 4),
                ReadingPlanDay(10, "Trusting with All Your Heart", "PRO", 3, "Trust in the Lord with all your heart and lean not on your own understanding.", 5),
                ReadingPlanDay(11, "Immanuel Promise", "ISA", 7, "Behold, the virgin shall conceive and bear a son, Immanuel.", 14),
                ReadingPlanDay(12, "Prince of Peace", "ISA", 9, "Unto us a child is born, unto us a son is given.", 6),
                ReadingPlanDay(13, "The Suffering Servant", "ISA", 53, "He was wounded for our transgressions, crushed for our iniquities.", 5),
                ReadingPlanDay(14, "New Covenant Promise", "JER", 31, "I will put my law within them and write it on their hearts.", 31),
                ReadingPlanDay(15, "Birth of Jesus", "MAT", 1, "You shall call His name Jesus, for He will save His people from their sins.", 21),
                ReadingPlanDay(16, "Beatitudes & Light", "MAT", 5, "Blessed are the poor in spirit, for theirs is the kingdom of heaven.", 3),
                ReadingPlanDay(17, "Word Made Flesh", "JHN", 1, "The Word became flesh and dwelt among us.", 14),
                ReadingPlanDay(18, "God So Loved", "JHN", 3, "Whoever believes in Him should not perish but have eternal life.", 16),
                ReadingPlanDay(19, "Pentecost Spirit", "ACT", 2, "Repent and be baptized in the name of Jesus Christ.", 38),
                ReadingPlanDay(20, "Justification by Faith", "ROM", 3, "For all have sinned and fall short of the glory of God.", 23),
                ReadingPlanDay(21, "Peace Through Grace", "ROM", 5, "God shows His love for us in that while we were still sinners, Christ died for us.", 8),
                ReadingPlanDay(22, "More Than Conquerors", "ROM", 8, "All things work together for good for those who love God.", 28),
                ReadingPlanDay(23, "Excellence of Love", "1CO", 13, "So now faith, hope, and love abide, these three; but the greatest of these is love.", 13),
                ReadingPlanDay(24, "New Creation", "2CO", 5, "If anyone is in Christ, he is a new creation.", 17),
                ReadingPlanDay(25, "Saved by Grace", "EPH", 2, "By grace you have been saved through faith; it is the gift of God.", 8),
                ReadingPlanDay(26, "Mind of Christ", "PHP", 2, "Have this mind among yourselves, which is in Christ Jesus.", 5),
                ReadingPlanDay(27, "Supremacy of Christ", "COL", 1, "He is the image of the invisible God, the firstborn of all creation.", 15),
                ReadingPlanDay(28, "Hall of Faith", "HEB", 11, "Faith is the assurance of things hoped for, the conviction of things not seen.", 1),
                ReadingPlanDay(29, "God Is Love", "1JH", 4, "We love because He first loved us.", 19),
                ReadingPlanDay(30, "New Heaven & New Earth", "REV", 21, "He will wipe away every tear from their eyes, and death shall be no more.", 4)
            )
        ),
        ReadingPlan(
            id = PLAN_PSALMS_PROVERBS_14,
            title = "Psalms & Proverbs Daily Rhythm (14 Days)",
            description = "A 14-day rhythm alternating core Psalms for prayer and Proverbs for wisdom.",
            totalDays = 14,
            category = "Wisdom & Devotional",
            days = listOf(
                ReadingPlanDay(1, "Planted by the Water", "PSA", 1, "He is like a tree planted by streams of water that yields fruit in its season.", 3),
                ReadingPlanDay(2, "Beginning of Wisdom", "PRO", 1, "The fear of the Lord is the beginning of knowledge.", 7),
                ReadingPlanDay(3, "Glory of God in Heavens", "PSA", 19, "The heavens declare the glory of God, and the sky proclaims His handiwork.", 1),
                ReadingPlanDay(4, "Trust with All Heart", "PRO", 3, "Acknowledge Him in all your ways, and He will make straight your paths.", 5),
                ReadingPlanDay(5, "Light & Salvation", "PSA", 27, "The Lord is my light and my salvation; whom shall I fear?", 1),
                ReadingPlanDay(6, "Guard Your Heart", "PRO", 4, "Keep your heart with all vigilance, for from it flow the springs of life.", 23),
                ReadingPlanDay(7, "Refuge & Strength", "PSA", 46, "Be still, and know that I am God.", 10),
                ReadingPlanDay(8, "Soft Answer", "PRO", 15, "A soft answer turns away wrath, but a harsh word stirs up anger.", 1),
                ReadingPlanDay(9, "Abiding Under the Shadow", "PSA", 91, "He who dwells in the shelter of the Most High will abide in the shadow of the Almighty.", 1),
                ReadingPlanDay(10, "Commit Your Works", "PRO", 16, "Commit your work to the Lord, and your plans will be established.", 3),
                ReadingPlanDay(11, "Bless the Lord, O My Soul", "PSA", 103, "Bless the Lord, O my soul, and forget not all His benefits.", 2),
                ReadingPlanDay(12, "Strong Tower", "PRO", 18, "The name of the Lord is a strong tower; the righteous man runs into it and is safe.", 10),
                ReadingPlanDay(13, "My Help Comes from Lord", "PSA", 121, "My help comes from the Lord, who made heaven and earth.", 2),
                ReadingPlanDay(14, "Wisdom & Honor", "PRO", 31, "Charm is deceitful, and beauty is vain, but a woman who fears the Lord is to be praised.", 30)
            )
        ),
        ReadingPlan(
            id = PLAN_NT_30,
            title = "New Testament Foundations (30 Days)",
            description = "Explore foundational chapters across the Gospels, Acts, and Epistles.",
            totalDays = 30,
            category = "New Testament Foundations",
            days = listOf(
                ReadingPlanDay(1, "Beatitudes & Salt", "MAT", 5, "You are the light of the world. A city set on a hill cannot be hidden.", 14),
                ReadingPlanDay(2, "Lord's Prayer & Trust", "MAT", 6, "Seek first the kingdom of God and His righteousness.", 33),
                ReadingPlanDay(3, "Ask, Seek, Knock", "MAT", 7, "Ask, and it will be given to you; seek, and you will find.", 7),
                ReadingPlanDay(4, "Calming the Storm", "MRK", 4, "Peace! Be still! And the wind ceased.", 39),
                ReadingPlanDay(5, "Parable of Lost Son", "LUK", 15, "My son was dead and is alive again; he was lost and is found.", 24),
                ReadingPlanDay(6, "The Word Made Flesh", "JHN", 1, "Grace and truth came through Jesus Christ.", 14),
                ReadingPlanDay(7, "Born Again", "JHN", 3, "God did not send His Son into the world to condemn the world.", 16),
                ReadingPlanDay(8, "Way, Truth, & Life", "JHN", 14, "Peace I leave with you; my peace I give to you.", 6),
                ReadingPlanDay(9, "Abide in the Vine", "JHN", 15, "These things I have spoken to you that My joy may be in you.", 5),
                ReadingPlanDay(10, "Power of the Holy Spirit", "ACT", 1, "You will receive power when the Holy Spirit has come upon you.", 8),
                ReadingPlanDay(11, "Pentecost", "ACT", 2, "They devoted themselves to the apostles' teaching and fellowship.", 42),
                ReadingPlanDay(12, "Conversion of Saul", "ACT", 9, "He is a chosen instrument of Mine to carry My name.", 15),
                ReadingPlanDay(13, "Justified by Faith", "ROM", 3, "Justified by His grace as a gift through the redemption in Christ.", 23),
                ReadingPlanDay(14, "Everlasting Love", "ROM", 8, "Nothing can separate us from the love of God in Christ Jesus.", 28),
                ReadingPlanDay(15, "Living Sacrifices", "ROM", 12, "Do not be conformed to this world, but be transformed by renewal.", 2),
                ReadingPlanDay(16, "One Body, Many Gifts", "1CO", 12, "Now you are the body of Christ and individually members of it.", 12),
                ReadingPlanDay(17, "Love Chapter", "1CO", 13, "Love is patient and kind; love does not envy or boast.", 13),
                ReadingPlanDay(18, "Resurrection Victory", "1CO", 15, "Death is swallowed up in victory. O death, where is your sting?", 55),
                ReadingPlanDay(19, "Ministers of Reconciliation", "2CO", 5, "God was in Christ reconciling the world to Himself.", 17),
                ReadingPlanDay(20, "Fruit of the Spirit", "GAL", 5, "The fruit of the Spirit is love, joy, peace, patience, kindness...", 22),
                ReadingPlanDay(21, "Saved by Grace", "EPH", 2, "We are His workmanship, created in Christ Jesus for good works.", 8),
                ReadingPlanDay(22, "Armor of God", "EPH", 6, "Put on the whole armor of God that you may stand firm.", 11),
                ReadingPlanDay(23, "Mind of Christ", "PHP", 2, "God highly exalted Him and bestowed on Him the name above every name.", 5),
                ReadingPlanDay(24, "Rejoice Always", "PHP", 4, "I can do all things through Him who strengthens me.", 13),
                ReadingPlanDay(25, "Put On the New Self", "COL", 3, "Put on then, as God's chosen ones, compassionate hearts and kindness.", 12),
                ReadingPlanDay(26, "Faith in Action", "HEB", 11, "By faith Abraham obeyed when he was called.", 1),
                ReadingPlanDay(27, "Looking to Jesus", "HEB", 12, "Let us run with endurance the race that is set before us.", 2),
                ReadingPlanDay(28, "Doers of the Word", "JAS", 1, "Be doers of the word, and not hearers only.", 22),
                ReadingPlanDay(29, "Living Hope", "1PE", 1, "He has caused us to be born again to a living hope.", 3),
                ReadingPlanDay(30, "Come, Lord Jesus", "REV", 22, "The grace of the Lord Jesus be with all. Amen.", 20)
            )
        )
    )

    fun getPlanById(id: String): ReadingPlan? {
        return allPlans.firstOrNull { it.id == id } ?: allPlans.firstOrNull()
    }

    var activePlanId: String
        get() = prefs.getString("active_plan_id", PLAN_JOHN_21) ?: PLAN_JOHN_21
        set(value) = prefs.edit().putString("active_plan_id", value).apply()

    fun getActivePlan(): ReadingPlan {
        return getPlanById(activePlanId) ?: allPlans.first()
    }

    fun getCompletedDayNumbers(planId: String): Set<Int> {
        val raw = prefs.getStringSet("completed_days_$planId", emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun markDayCompleted(planId: String, dayNumber: Int, completed: Boolean) {
        val current = getCompletedDayNumbers(planId).toMutableSet()
        if (completed) {
            current.add(dayNumber)
        } else {
            current.remove(dayNumber)
        }
        val rawSet = current.map { it.toString() }.toSet()
        prefs.edit().putStringSet("completed_days_$planId", rawSet).apply()
        updateStreakOnCompletion()
    }

    private fun updateStreakOnCompletion() {
        val lastTimestamp = prefs.getLong("last_completed_timestamp", 0L)
        val now = System.currentTimeMillis()
        val oneDayMillis = 86400000L

        var streak = prefs.getInt("current_streak", 1)
        if (lastTimestamp == 0L) {
            streak = 1
        } else if (now - lastTimestamp in oneDayMillis..(oneDayMillis * 2)) {
            streak += 1
        } else if (now - lastTimestamp > (oneDayMillis * 2)) {
            streak = 1
        }
        prefs.edit().putInt("current_streak", streak).putLong("last_completed_timestamp", now).apply()
    }

    fun getCurrentStreak(): Int {
        return prefs.getInt("current_streak", 1)
    }

    var isReminderEnabled: Boolean
        get() = prefs.getBoolean("reminder_enabled", false)
        set(value) = prefs.edit().putBoolean("reminder_enabled", value).apply()

    var reminderHour: Int
        get() = prefs.getInt("reminder_hour", 8)
        set(value) = prefs.edit().putInt("reminder_hour", value).apply()

    var reminderMinute: Int
        get() = prefs.getInt("reminder_minute", 0)
        set(value) = prefs.edit().putInt("reminder_minute", value).apply()
}
