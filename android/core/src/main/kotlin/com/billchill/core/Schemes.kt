package com.billchill.core

/** A source a number comes from, so the app and README can show where it was read. */
data class Source(val what: String, val url: String, val checked: String)

/**
 * How a state bills a home: how long a cycle is and which line the family tries to stay under.
 * The limit is only a starting value; the family types the number on their own bill.
 */
data class Scheme(
    val id: String,
    val name: String,
    val cycleDays: Int,
    val defaultLimit: Double,
    /** What the limit is, shown after the number: "free units" or "units". */
    val limitWord: String,
    /** One line on why the limit matters, shown in setup. */
    val note: String,
    val sources: List<Source>,
    /** What a good plan does, after "a plan that": "keeps the bill free". */
    val goal: String = "stays under the limit",
    /** Heading for the smallest change that reaches the goal. */
    val goalShort: String = "To stay under",
    /** One sentence on what going over costs; empty when the app cannot say. */
    val overNote: String = "",
)

object Schemes {
    val KARNATAKA = Scheme(
        id = "ka", name = "Karnataka · Gruha Jyothi", cycleDays = 30, defaultLimit = 200.0, limitWord = "free units",
        note = "Free up to your own entitlement: your 2022-23 monthly average plus 10%, at most 200 units. " +
            "Go over it and you pay for every unit above it. Your entitlement is printed on the bill.",
        sources = listOf(
            Source("Gruha Jyothi rule: 2022-23 average + 10%, capped at 200 units a month (news report; no official order found)",
                "https://www.deccanherald.com/india/karnataka/enrolment-for-gruha-jyoti-free-power-scheme-to-start-on-june-15-karnataka-energy-minister-1225628.html", "2026-12-20"),
        ),
        goal = "keeps the bill free", goalShort = "To stay free", overNote = "Every unit above it is charged.",
    )

    val TAMIL_NADU = Scheme(
        id = "tn", name = "Tamil Nadu · TNPDCL", cycleDays = 60, defaultLimit = 500.0, limitWord = "units",
        note = "Billed every two months. Use up to 500 units and the first 200 are free; go past 500 and only 100 are free, " +
            "and units above 500 cost Rs 8.80 and up instead of Rs 6.65. Stay at or under 500.",
        sources = listOf(
            Source("TNERC Tariff Order No. 7 of 2026 (07-12-2026), LT-IA Domestic bi-monthly slabs; consumers pay the existing rates (para 2.3)",
                "https://tnerc.tn.gov.in/Orders/files/TO-Suo-motu%20O071220261822.pdf", "2026-12-20"),
            Source("200 free units for homes using up to 500 units every two months, 100 above that, from 10 May 2026 (news report)",
                "https://www.dtnext.in/news/tamilnadu/free-power-supply-up-to-200-units-to-benefit-146-cr-domestic-consumers", "2026-12-20"),
        ),
        overNote = "Past 500, 100 free units are lost and each unit above 500 costs Rs 8.80 or more.",
    )

    val OTHER = Scheme(
        id = "other", name = "Other · my own limit", cycleDays = 30, defaultLimit = 200.0, limitWord = "units",
        note = "Type the units you want to stay under and how long your billing cycle is.",
        sources = emptyList(),
    )

    val all = listOf(KARNATAKA, TAMIL_NADU, OTHER)

    fun byId(id: String?): Scheme = all.firstOrNull { it.id == id } ?: KARNATAKA
}

/** The starting guess for "everything except the AC", used only until the family's own readings replace it. */
object Baseline {
    /**
     * Median of 84 homes' median daily use in November to February, when they run no cooling:
     * CEEW smart-meter data, Mathura and Bareilly (Uttar Pradesh), 2019-2021. Summer months run near 10.
     * Recompute with tools/ceew_baseline.py.
     */
    const val UNITS_PER_DAY = 3.15
    val source = Source(
        "CEEW smart-meter data, 84 homes in Mathura and Bareilly (UP), 2019-21: median daily use Nov-Feb",
        "https://dataverse.harvard.edu/dataset.xhtml?persistentId=doi:10.7910/DVN/GOCHJH", "2026-12-20",
    )
}
