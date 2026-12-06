package com.hikmat.familytree.data.family

import com.hikmat.familytree.data.model.DateUtils
import com.hikmat.familytree.data.model.FamilyMember

/**
 * Pure, side-effect-free family-graph logic (no Android or database dependencies), so it is
 * fast and easy to unit-test.
 */
object GenerationResolver {

    /**
     * Works out each person's generation from the parent links instead of trusting a number typed
     * by hand: anyone with a recorded parent is one generation below that parent; someone without
     * parents but married into the family shares their partner's generation; only true roots keep
     * their stored value. Cycle-safe.
     */
    fun resolve(members: List<FamilyMember>): Map<Long, Int> {
        val byId = members.associateBy { it.id }
        val result = HashMap<Long, Int>(members.size)
        val visiting = HashSet<Long>()

        fun genOf(id: Long): Int {
            result[id]?.let { return it }
            val m = byId[id] ?: return 1
            if (!visiting.add(id)) return m.generation.coerceAtLeast(1) // cycle guard
            val parentGens = listOfNotNull(m.fatherId, m.motherId)
                .filter { it in byId && it != id }
                .map { genOf(it) }
            val gen = when {
                parentGens.isNotEmpty() -> parentGens.max() + 1
                else -> {
                    val spouse = m.spouseId?.let(byId::get)
                    val spouseHasParents = spouse != null &&
                        listOfNotNull(spouse.fatherId, spouse.motherId).any { it in byId && it != spouse.id }
                    if (spouse != null && spouseHasParents && spouse.id !in visiting) genOf(spouse.id)
                    else m.generation.coerceAtLeast(1)
                }
            }
            visiting.remove(id)
            result[id] = gen
            return gen
        }

        members.forEach { genOf(it.id) }
        return result
    }

    /** Returns [members] with generations replaced by the derived values. */
    fun withDerivedGenerations(members: List<FamilyMember>): List<FamilyMember> {
        val gens = resolve(members)
        return members.map { m -> gens[m.id]?.takeIf { it != m.generation }?.let { m.copy(generation = it) } ?: m }
    }
}

data class Relationship(
    /** e.g. "paternal grandfather", "first cousin once removed", "sister-in-law". */
    val english: String,
    /** Urdu/Hindustani kinship term where one exists, e.g. "Dada", "Phuphi", "Mamuzad bhai". */
    val local: String?,
    /** Plain-language chain, e.g. "Maya → Robert (father) → Arthur (father)". */
    val path: String
)

object RelationshipFinder {

    private enum class Sex { M, F, U }

    private fun FamilyMember.sex(): Sex = when (gender.lowercase()) {
        "male" -> Sex.M
        "female" -> Sex.F
        else -> Sex.U
    }

    private fun pick(sex: Sex, male: String, female: String, neutral: String) =
        when (sex) { Sex.M -> male; Sex.F -> female; Sex.U -> neutral }

    /**
     * For [id], every ancestor mapped to the shortest path *from [id] up to that ancestor*
     * (excluding [id], including the ancestor).
     */
    private fun ancestorPaths(id: Long, byId: Map<Long, FamilyMember>): Map<Long, List<Long>> {
        val paths = HashMap<Long, List<Long>>()
        paths[id] = emptyList()
        val queue = ArrayDeque(listOf(id))
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val m = byId[cur] ?: continue
            for (p in listOfNotNull(m.fatherId, m.motherId)) {
                if (p !in byId || p in paths) continue
                paths[p] = paths.getValue(cur) + p
                queue.addLast(p)
            }
        }
        return paths
    }

    /** Describes what [a] is to [b] ("A is B's …"). Returns null if no link is recorded. */
    fun describe(a: FamilyMember, b: FamilyMember, members: List<FamilyMember>): Relationship? {
        if (a.id == b.id) return Relationship("same person", null, a.fullName)
        val byId = members.associateBy { it.id }

        blood(a, b, byId)?.let { return it }

        // Direct marriage
        if (a.spouseId == b.id || b.spouseId == a.id) {
            return Relationship(
                pick(a.sex(), "husband", "wife", "spouse"),
                pick(a.sex(), "Shohar", "Biwi", "Shareek-e-hayat"),
                "${a.fullName} ⚭ ${b.fullName}"
            )
        }

        // A is a blood relative of B's spouse (B's in-laws, from B's side)
        val bSpouse = b.spouseId?.let(byId::get)
        if (bSpouse != null) {
            val viaSpouse = bloodSteps(a, bSpouse, byId)
            if (viaSpouse != null) {
                inLawOfSpouse(a, b, bSpouse, viaSpouse, byId)?.let { return it }
                val r = blood(a, bSpouse, byId)!!
                return Relationship("${r.english} of ${pick(b.sex(), "wife", "husband", "spouse")}", null,
                    "${r.path} ⚭ ${b.fullName}")
            }
        }

        // A is married to a blood relative of B
        val aSpouse = a.spouseId?.let(byId::get)
        if (aSpouse != null) {
            val steps = bloodSteps(aSpouse, b, byId)
            if (steps != null) {
                spouseOfRelative(a, aSpouse, b, steps, byId)?.let { return it }
                val r = blood(aSpouse, b, byId)!!
                return Relationship("spouse of ${b.fullName.firstName()}'s ${r.english}", null,
                    "${a.fullName} ⚭ ${r.path}")
            }
        }
        return null
    }

    private data class Steps(
        val up: Int, // generations from A up to the common ancestor
        val down: Int, // generations from B up to the common ancestor
        val aPath: List<Long>,
        val bPath: List<Long>,
        val ancestor: Long
    )

    private fun bloodSteps(a: FamilyMember, b: FamilyMember, byId: Map<Long, FamilyMember>): Steps? {
        val pa = ancestorPaths(a.id, byId)
        val pb = ancestorPaths(b.id, byId)
        val common = pa.keys.intersect(pb.keys)
        if (common.isEmpty()) return null
        val best = common.minWith(compareBy({ pa.getValue(it).size + pb.getValue(it).size }, { it }))
        return Steps(pa.getValue(best).size, pb.getValue(best).size, pa.getValue(best), pb.getValue(best), best)
    }

    private fun String.firstName() = trim().substringBefore(' ')

    private fun ordinal(n: Int) = when (n) {
        1 -> "first"; 2 -> "second"; 3 -> "third"; 4 -> "fourth"; 5 -> "fifth"; else -> "${n}th"
    }

    private fun greats(n: Int) = "great-".repeat(n.coerceAtLeast(0))

    private fun blood(a: FamilyMember, b: FamilyMember, byId: Map<Long, FamilyMember>): Relationship? {
        val s = bloodSteps(a, b, byId) ?: return null
        val name = { id: Long -> byId[id]?.fullName?.firstName() ?: "?" }
        val chain = buildString {
            append(b.fullName.firstName())
            s.bPath.forEach { append(" → ").append(name(it)) }
            s.aPath.reversed().drop(1).forEach { append(" → ").append(name(it)) }
            if (s.up > 0) append(" → ").append(a.fullName.firstName())
        }
        val sex = a.sex()
        // B's first step up tells us paternal vs maternal side.
        val bParent = s.bPath.firstOrNull()?.let(byId::get)
        val bSidePaternal = bParent != null && b.fatherId == bParent.id
        val side = if (bParent == null) "" else if (bSidePaternal) "paternal " else "maternal "

        return when {
            // A is B's ancestor
            s.up == 0 -> {
                val d = s.down
                val english = when (d) {
                    1 -> pick(sex, "father", "mother", "parent")
                    2 -> side + pick(sex, "grandfather", "grandmother", "grandparent")
                    else -> side + greats(d - 2) + pick(sex, "grandfather", "grandmother", "grandparent")
                }
                val local = when (d) {
                    1 -> pick(sex, "Abba / Walid", "Ammi / Walida", "Walidain")
                    2 -> if (bSidePaternal) pick(sex, "Dada", "Dadi", "Dada/Dadi") else pick(sex, "Nana", "Nani", "Nana/Nani")
                    3 -> if (bSidePaternal) pick(sex, "Par-dada", "Par-dadi", "Par-dada/dadi") else pick(sex, "Par-nana", "Par-nani", "Par-nana/nani")
                    else -> null
                }
                Relationship(english, local, chain)
            }
            // A is B's descendant
            s.down == 0 -> {
                val u = s.up
                // aPath = [A's parent, …, B]; for grandchildren, A's parent is B's son or daughter.
                val viaSon = s.aPath.firstOrNull()?.let(byId::get)?.sex() == Sex.M
                val english = when (u) {
                    1 -> pick(sex, "son", "daughter", "child")
                    2 -> pick(sex, "grandson", "granddaughter", "grandchild")
                    else -> greats(u - 2) + pick(sex, "grandson", "granddaughter", "grandchild")
                }
                val local = when (u) {
                    1 -> pick(sex, "Beta", "Beti", "Aulad")
                    2 -> if (viaSon) pick(sex, "Pota", "Poti", "Pota/Poti") else pick(sex, "Nawasa", "Nawasi", "Nawasa/Nawasi")
                    else -> null
                }
                Relationship(english, local, chain)
            }
            // Siblings
            s.up == 1 && s.down == 1 -> {
                val full = a.fatherId != null && a.fatherId == b.fatherId && a.motherId != null && a.motherId == b.motherId
                val english = (if (full) "" else "half-") + pick(sex, "brother", "sister", "sibling")
                Relationship(english, pick(sex, "Bhai", "Behan", "Bhai/Behan"), chain)
            }
            // A is B's aunt/uncle (A is sibling of B's ancestor)
            s.up == 1 -> {
                val d = s.down
                val base = pick(sex, "uncle", "aunt", "aunt/uncle")
                val english = if (d == 2) side + base else side + greats(d - 3) + "grand-" + base
                val local = if (d == 2 && bParent != null) {
                    if (bSidePaternal) {
                        val elder = isOlder(a, bParent)
                        pick(sex, if (elder == true) "Taya" else if (elder == false) "Chacha" else "Chacha / Taya", "Phuphi", "Chacha / Phuphi")
                    } else pick(sex, "Mamu", "Khala", "Mamu / Khala")
                } else null
                Relationship(english, local, chain)
            }
            // A is B's niece/nephew (B is sibling of A's ancestor)
            s.down == 1 -> {
                val u = s.up
                val base = pick(sex, "nephew", "niece", "nibling")
                val english = if (u == 2) base else greats(u - 3) + "grand-" + base
                // A's ancestor who is B's sibling: aPath[u-2]
                val link = s.aPath.getOrNull(u - 2)?.let(byId::get)
                val local = if (u == 2 && link != null) {
                    if (link.sex() == Sex.M) pick(sex, "Bhatija", "Bhatiji", "Bhatija/Bhatiji")
                    else pick(sex, "Bhanja", "Bhanji", "Bhanja/Bhanji")
                } else null
                Relationship(english, local, chain)
            }
            // Cousins
            else -> {
                val degree = minOf(s.up, s.down) - 1
                val removed = kotlin.math.abs(s.up - s.down)
                val english = buildString {
                    append(ordinal(degree)).append(" cousin")
                    when (removed) {
                        0 -> Unit
                        1 -> append(" once removed")
                        2 -> append(" twice removed")
                        else -> append(" $removed times removed")
                    }
                }
                val local = if (s.up == 2 && s.down == 2 && bParent != null) {
                    // A's parent is the sibling of B's parent.
                    val aParentLink = s.aPath.firstOrNull()?.let(byId::get)
                    val prefix = when {
                        aParentLink == null -> null
                        bSidePaternal && aParentLink.sex() == Sex.M -> "Chachazad"
                        bSidePaternal && aParentLink.sex() == Sex.F -> "Phuphizad"
                        !bSidePaternal && aParentLink.sex() == Sex.M -> "Mamuzad"
                        !bSidePaternal && aParentLink.sex() == Sex.F -> "Khalazad"
                        else -> null
                    }
                    prefix?.let { "$it " + pick(sex, "bhai", "behan", "cousin") }
                } else null
                Relationship(english, local, chain)
            }
        }
    }

    /** A is a blood relative of [bSpouse]; describe A relative to B (B's in-laws). */
    private fun inLawOfSpouse(
        a: FamilyMember, b: FamilyMember, bSpouse: FamilyMember, s: Steps, byId: Map<Long, FamilyMember>
    ): Relationship? {
        val sex = a.sex()
        val path = "${b.fullName.firstName()} ⚭ ${bSpouse.fullName.firstName()} → ${a.fullName.firstName()}"
        return when {
            s.up == 0 && s.down == 1 -> Relationship(
                pick(sex, "father-in-law", "mother-in-law", "parent-in-law"),
                pick(sex, "Sasur", "Saas", "Saas/Sasur"), path
            )
            s.up == 1 && s.down == 1 -> {
                val local = when (bSpouse.sex()) {
                    // B's husband's sibling
                    Sex.M -> if (a.sex() == Sex.F) "Nand" else when (isOlder(a, bSpouse)) {
                        true -> "Jeth"; false -> "Devar"; null -> "Devar / Jeth"
                    }
                    // B's wife's sibling
                    Sex.F -> pick(sex, "Sala", "Sali", "Sala/Sali")
                    Sex.U -> null
                }
                Relationship(pick(sex, "brother-in-law", "sister-in-law", "sibling-in-law"), local, path)
            }
            s.up == 1 && s.down == 0 -> Relationship(
                pick(sex, "stepson", "stepdaughter", "stepchild"), null, path
            )
            else -> null
        }
    }

    /** A is married to [aSpouse], who is a blood relative of B. */
    private fun spouseOfRelative(
        a: FamilyMember, aSpouse: FamilyMember, b: FamilyMember, s: Steps, byId: Map<Long, FamilyMember>
    ): Relationship? {
        val sex = a.sex()
        val path = "${b.fullName.firstName()} → ${aSpouse.fullName.firstName()} ⚭ ${a.fullName.firstName()}"
        val bParent = s.bPath.firstOrNull()?.let(byId::get)
        val paternal = bParent != null && b.fatherId == bParent.id
        return when {
            // spouse is B's sibling
            s.up == 1 && s.down == 1 -> Relationship(
                pick(sex, "brother-in-law", "sister-in-law", "sibling-in-law"),
                if (sex == Sex.F) "Bhabhi" else if (sex == Sex.M) "Behnoi" else null, path
            )
            // spouse is B's child
            s.up == 1 && s.down == 0 -> Relationship(
                pick(sex, "son-in-law", "daughter-in-law", "child-in-law"),
                pick(sex, "Damad", "Bahu", "Damad/Bahu"), path
            )
            // spouse is B's parent (and A is not)
            s.up == 0 && s.down == 1 -> Relationship(
                pick(sex, "stepfather", "stepmother", "step-parent"),
                when (sex) { Sex.M -> "Sautela walid"; Sex.F -> "Sauteli walida"; Sex.U -> null }, path
            )
            // spouse is B's aunt/uncle
            s.up == 1 && s.down == 2 -> {
                val local = if (paternal) {
                    // Father's brother's wife = Chachi/Tai; father's sister's husband = Phupha
                    if (aSpouse.sex() == Sex.M) {
                        when (bParent?.let { isOlder(aSpouse, it) }) { true -> "Tai"; false -> "Chachi"; else -> "Chachi / Tai" }
                    } else "Phupha"
                } else {
                    if (aSpouse.sex() == Sex.M) "Mumani" else "Khalu"
                }
                Relationship(side(paternal) + pick(sex, "uncle", "aunt", "aunt/uncle") + " (by marriage)", local, path)
            }
            else -> null
        }
    }

    private fun side(paternal: Boolean) = if (paternal) "paternal " else "maternal "

    /** true if [x] was born before [y]; null if either date is unknown. */
    private fun isOlder(x: FamilyMember, y: FamilyMember): Boolean? {
        val dx = DateUtils.parse(x.dob) ?: x.birthYearOrNull()?.let { DateUtils.Ymd(it, 7, 1) } ?: return null
        val dy = DateUtils.parse(y.dob) ?: y.birthYearOrNull()?.let { DateUtils.Ymd(it, 7, 1) } ?: return null
        val c = DateUtils.compare(dx, dy)
        return if (c == 0) null else c < 0
    }
}

data class UpcomingEvent(
    val member: FamilyMember,
    val kind: Kind,
    val daysUntil: Int,
    /** Month and day of the event this year (or next year if it already passed). */
    val date: DateUtils.Ymd,
    /** Age they will turn (birthdays) or years since passing (anniversaries). */
    val years: Int
) {
    enum class Kind { BIRTHDAY, DEATH_ANNIVERSARY }
}

object UpcomingDates {

    /** Birthdays of living relatives and death anniversaries within the next [withinDays] days. */
    fun compute(members: List<FamilyMember>, today: DateUtils.Ymd, withinDays: Int = 30): List<UpcomingEvent> {
        val events = mutableListOf<UpcomingEvent>()
        members.forEach { m ->
            if (!m.isDeceased) {
                DateUtils.parse(m.dob)?.let { birth ->
                    next(birth, today)?.let { (date, days) ->
                        if (days <= withinDays) events += UpcomingEvent(m, UpcomingEvent.Kind.BIRTHDAY, days, date, date.year - birth.year)
                    }
                }
            } else {
                DateUtils.parse(m.dateOfDeath)?.let { death ->
                    next(death, today)?.let { (date, days) ->
                        val years = date.year - death.year
                        if (days <= withinDays && years > 0) {
                            events += UpcomingEvent(m, UpcomingEvent.Kind.DEATH_ANNIVERSARY, days, date, years)
                        }
                    }
                }
            }
        }
        return events.sortedWith(compareBy({ it.daysUntil }, { it.member.fullName }))
    }

    /** Next occurrence of [event]'s month/day on or after [today], and days until it. Feb 29 → Feb 28. */
    private fun next(event: DateUtils.Ymd, today: DateUtils.Ymd): Pair<DateUtils.Ymd, Int>? {
        fun onYear(y: Int): DateUtils.Ymd {
            val leap = (y % 4 == 0 && y % 100 != 0) || y % 400 == 0
            val day = if (event.month == 2 && event.day == 29 && !leap) 28 else event.day
            return DateUtils.Ymd(y, event.month, day)
        }
        var candidate = onYear(today.year)
        if (DateUtils.compare(candidate, today) < 0) candidate = onYear(today.year + 1)
        return candidate to daysBetween(today, candidate)
    }

    private fun epochDay(d: DateUtils.Ymd): Long {
        // Days since 1970-01-01 (proleptic Gregorian), same algorithm as java.time.LocalDate.toEpochDay.
        val y = d.year.toLong()
        val m = d.month.toLong()
        var total = 365 * y
        total += if (y >= 0) (y + 3) / 4 - (y + 99) / 100 + (y + 399) / 400 else -(y / -4 - y / -100 + y / -400)
        total += (367 * m - 362) / 12
        total += d.day - 1
        if (m > 2) {
            total--
            val leap = (y % 4 == 0L && y % 100 != 0L) || y % 400 == 0L
            if (!leap) total--
        }
        return total - 719528
    }

    fun daysBetween(from: DateUtils.Ymd, to: DateUtils.Ymd): Int = (epochDay(to) - epochDay(from)).toInt()
}
