package com.vaibhav.kharchapaani.domain

import com.vaibhav.kharchapaani.data.model.ParsedTransactionResult
import java.util.Locale

/**
 * One message with several expenses in it, read on the phone: "Aryan paid 500 at dinner with me and
 * Meena, then we took an auto and I paid 50". Ported from the web edition's `lib/parser.ts`, with
 * two additions: "we" in a later part means the people already named, and every name after "with"
 * is noticed, not only the first.
 *
 * Each part's amount, category, payment method and day come from [LocalHeuristicParser], so one
 * line reads the same whether it arrives alone or with others.
 */
object MultiExpenseParser {

    const val MAX_ENTRIES = 10

    /** A bare number below this is a count ("2 coffees"), not a second expense. */
    private const val SMALLEST_BARE_AMOUNT = 5.0

    /** Numbers that count something else: people, times, distances, dates. */
    private val NOT_MONEY = Regex(
        """\d+(?:\.\d+)?\s*(?:log|logon|people|persons?|friends?|dost|baje|am|pm|km|kms|min|mins|minutes?|ghante|hours?|days?|din|st|nd|rd|th|tarikh|jan|feb|mar|apr|may|jun|jul|aug|sept?|oct|nov|dec)\b|\d{1,2}:\d{2}""",
        RegexOption.IGNORE_CASE,
    )
    private val MARKED_AS_MONEY = Regex("""₹|\brs\b|\brs\.|\binr\b|rupees?|rupaye|rupay|rupya|/-""", RegexOption.IGNORE_CASE)
    private val GROUPING = Regex("""(?<=\d),(?=\d)""")
    private val CLAUSE_BREAK = Regex("""(?:[.!?;।](?!\d))+|\n+|,|(?=\b(?:phir|fir|then|uske baad|uske bad|after that)\b)""", RegexOption.IGNORE_CASE)
    private val AND = Regex("""\s+(?:and|aur|\+|&)\s+""", RegexOption.IGNORE_CASE)
    private val NEW_ITEM = Regex("""^(?:and\s+|aur\s+)?(?:phir|fir|then|also|after that|uske baad|uske bad|later|plus)\b""", RegexOption.IGNORE_CASE)

    private val REPAYMENT = Regex("""\b(?:wapas|vapas|waapas|lauta\w*|returned|repaid|paid\s+(?:me\s+|him\s+|her\s+|them\s+)?back|udhaar chuka\w*)\b|वापस|लौटा""")
    private val UNCLEAR_PAYER = Regex("""\b(?:kisne|who paid|dont remember who|not sure who)\b""")
    private val I_PAID = Regex("""\b(?:maine|mene|main ne)\b|\bi\s+(?:have\s+)?(?:paid|gave|spent|bought)\b|\bpaid\s+by\s+me\b""")
    private val THEY_PAID = Regex("""\b(?:usne|us ne|unhone|unhonne)\b|\b(?:he|she|they)\s+(?:has\s+|had\s+)?paid\b""")
    private val STRANGER_PAID = listOf(
        Regex("""\b([A-Z][a-z]{2,})\s+(?:ne\b|paid\b)"""),
        Regex("""\b[Pp]aid\s+by\s+([A-Z][a-z]{2,})"""),
    )
    private val SPLIT_WORDS = Regex("""\b(?:split|splitting|half|aadha|adha|baant|bant|share|shared|sharing|dono|saath|sath|with|between|among|divide|divided|equally)\b""")
    private val ALONE = Regex("""\b(?:sirf mera|sirf apn[aie]|only mine|just mine|only for me|just for me|not split|no split|split nahi|split nahin)\b""")
    private val TOGETHER = Regex("""\b(?:we|hum|humne|hamne|hum log|sab|sabne)\b""")
    private val TODAY = Regex("""\b(?:today|aaj|abhi)\b""")
    private const val NAME = """[A-Z][a-z]{2,}"""
    private val NAMES_AFTER_WITH = Regex("""\b(?:[Ss]plit(?:\s+it)?\s+with|[Ww]ith|[Bb]etween|[Aa]mong)\s+($NAME(?:\s*(?:,|and|aur|&)\s*$NAME)*)""")
    private val NAMES_BEFORE_SAATH = Regex("""\b($NAME(?:\s*(?:,|and|aur|&)\s*$NAME)*)\s+ke\s+(?:saath|sath)\b""")
    private val NAME_SEPARATOR = Regex("""\s*(?:,|\band\b|\baur\b|&)\s*""")

    private val NOT_NAMES = setOf(
        "maine", "mene", "main", "usne", "unhone", "isne", "humne", "hamne", "aapne", "tumne", "kisne", "he", "she", "they",
        "we", "it", "then", "and", "phir", "paid", "bill", "usse", "apne", "dosto", "dost", "friends", "friend", "family",
        "roommate", "roommates", "everyone", "sab", "the", "this", "that", "some", "all", "cash", "card", "upi", "gpay",
        "phonepe", "paytm", "swiggy", "zomato", "uber", "ola", "rapido", "amazon", "flipkart", "monday", "tuesday",
        "wednesday", "thursday", "friday", "saturday", "sunday", "today", "yesterday", "fees", "fee", "money", "amount",
        "payment", "emi", "total", "order", "already",
    )

    private val FILLER = (
        "split with gpay phonepe paytm upi cash card paid pay pays rs inr for to at the and lent a an of on in from by me my i we us " +
            "it was is had has have just also then ka ke ki ko se me mein par pe rupaye rupee rupees rupya kal aaj parso today " +
            "yesterday mila mili mile saath sath sau hazaar hazar thousand dedh dhai maine mene main usne unhone ne liye diya diye " +
            "di tha the thi hai hain hum dono half aadha poora pura phir fir ghar aane jaane kiya kiye kharcha kharch laga lage " +
            "gaya gaye spent bought gave equally between among after that uske baad went back this these our their some"
        ).split(" ").toSet()

    private val TITLE_WORDS = listOf(
        "dinner", "lunch", "breakfast", "chai", "coffee", "tea", "auto", "cab", "uber", "ola", "rapido", "metro", "bus",
        "train", "petrol", "canteen", "movie", "pizza", "burger", "momos", "dosa", "maggi", "biryani", "groceries",
        "recharge", "rent", "juice", "snacks", "medicine", "shopping", "restaurant", "hotel",
    )
    private val PLACES = listOf(
        "Domino's", "Swiggy", "Zomato", "Starbucks", "McDonald's", "KFC", "Subway", "Amazon", "Flipkart", "Blinkit",
        "Zepto", "Netflix", "Spotify", "PVR",
    )

    private fun normal(text: String) = text.lowercase(Locale.ROOT).replace("'", "").replace("’", "")

    private val wordPatterns = java.util.concurrent.ConcurrentHashMap<String, Regex>()

    private fun hasWord(text: String, word: String): Boolean =
        wordPatterns.getOrPut(word) { Regex("""(?<![\p{L}\p{N}])${Regex.escape(word)}(?![\p{L}\p{N}])""") }.containsMatchIn(text)

    /** The money in one clause, or null when its numbers are counts, times or dates. */
    private fun moneyIn(clause: String): Double? {
        val amount = AiParse.amountIn(NOT_MONEY.replace(clause, " ")) ?: return null
        return amount.takeIf { it >= SMALLEST_BARE_AMOUNT || MARKED_AS_MONEY.containsMatchIn(clause) }
    }

    /** "chai 40 and bus 80" is two expenses; "split with Aryan and Meera" is one. */
    private fun splitOnAnd(clause: String): List<String> {
        val parts = clause.split(AND)
        val result = mutableListOf(parts.first())
        for (part in parts.drop(1)) {
            if (moneyIn(result.last()) != null && moneyIn(part) != null) result += part
            else result[result.lastIndex] = "${result.last()} and $part"
        }
        return result
    }

    /** Pieces of the message, each holding one amount where the text allows it. */
    fun segments(text: String): List<String> {
        val clauses = GROUPING.replace(text, "").split(CLAUSE_BREAK)
            .flatMap(::splitOnAnd).map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<String>()
        var waiting = "" // words that belong to the next amount
        for (clause in clauses) {
            if (moneyIn(clause) != null) {
                result += if (waiting.isEmpty()) clause else "$waiting, $clause"
                waiting = ""
            } else if (result.isEmpty() || waiting.isNotEmpty() || NEW_ITEM.containsMatchIn(clause)) {
                waiting = if (waiting.isEmpty()) clause else "$waiting, $clause"
            } else {
                result[result.lastIndex] = "${result.last()}, $clause"
            }
        }
        if (waiting.isNotEmpty()) {
            if (result.isEmpty()) result += waiting else result[result.lastIndex] = "${result.last()}, $waiting"
        }
        return result
    }

    private fun mentioned(segment: String, friends: List<String>): List<String> {
        val line = normal(segment)
        return friends.filter { it.isNotBlank() && (hasWord(line, normal(it)) || hasWord(line, normal(it.substringBefore(' ')))) }
    }

    /** null: I paid. "": someone did, but the message doesn't say who. Otherwise their name. */
    private fun payerIn(segment: String, friends: List<String>, earlier: List<String>): String? {
        val line = normal(segment)
        if (UNCLEAR_PAYER.containsMatchIn(line)) return ""
        for (friend in friends) {
            for (name in listOf(normal(friend), normal(friend.substringBefore(' ')))) {
                if (name.isEmpty()) continue
                val n = Regex.escape(name)
                if (Regex("""\b$n\s+ne\b|\b$n\s+(?:has\s+|had\s+)?(?:paid|pays)\b|\b(?:paid|payment)\s+by\s+$n\b""").containsMatchIn(line)) {
                    return friend
                }
            }
        }
        if (I_PAID.containsMatchIn(line)) return null
        if (THEY_PAID.containsMatchIn(line)) {
            return mentioned(segment, friends).ifEmpty { earlier }.singleOrNull() ?: ""
        }
        for (pattern in STRANGER_PAID) {
            val name = pattern.find(segment)?.groupValues?.get(1)
            // "Rent paid 500" names no one: a word the app files under a category isn't a person.
            if (name != null && name.lowercase(Locale.ROOT) !in NOT_NAMES &&
                LocalHeuristicParser.parse(name).category == Categories.OTHER
            ) {
                return name
            }
        }
        return null
    }

    /** Names in a sharing position that aren't any friend's, so the person can add them. */
    private fun strangersIn(segment: String, friends: List<String>): List<String> {
        val known = friends.flatMap { listOf(normal(it), normal(it.substringBefore(' '))) }.toSet()
        return listOf(NAMES_AFTER_WITH, NAMES_BEFORE_SAATH)
            .flatMap { pattern -> pattern.findAll(segment).flatMap { it.groupValues[1].split(NAME_SEPARATOR) }.toList() }
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.lowercase(Locale.ROOT) !in NOT_NAMES && normal(it) !in known }
            .filter { name -> PLACES.none { normal(it) == normal(name) } }
            .distinct()
    }

    private fun sharersIn(segment: String, friends: List<String>, earlier: List<String>, company: List<String>): List<String> {
        val line = normal(segment)
        if (ALONE.containsMatchIn(line)) return emptyList()
        val wantsSplit = SPLIT_WORDS.containsMatchIn(line)
        val together = TOGETHER.containsMatchIn(line)
        // A friend paying for something that names nobody else and no split is paying for me alone.
        if (!wantsSplit) return if (together) company else emptyList()
        var others = mentioned(segment, friends)
        if (others.isEmpty() && (hasWord(line, "dono") || hasWord(line, "half")) && earlier.size == 1) others = earlier
        val named = (others + strangersIn(segment, friends)).distinct()
        return named.ifEmpty { if (together) company else emptyList() }
    }

    private fun titleIn(segment: String, names: List<String>, fallbackCategory: String): String {
        val line = normal(segment)
        PLACES.firstOrNull { hasWord(line, normal(it)) }?.let { return it }
        TITLE_WORDS.firstOrNull { hasWord(line, it) }?.let { return it.replaceFirstChar(Char::uppercaseChar) }
        val people = names.flatMap { normal(it).split(" ") }.toSet()
        val left = segment.split(Regex("""[^\p{L}\p{N}'’&]+"""))
            .filter { token -> token.isNotEmpty() && token.none(Char::isDigit) && normal(token) !in FILLER && normal(token) !in people }
        if (left.isNotEmpty()) return left.take(3).joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }
        return if (fallbackCategory == Categories.OTHER) "Expense" else fallbackCategory
    }

    /**
     * Every expense in [text], in the order said. A message with one amount gives one result, so a
     * caller decides between the single sheet and the list by the size. Money paid back between
     * friends is a repayment, not an expense, and is left out.
     */
    fun parse(text: String, friends: List<String> = emptyList(), now: Long = System.currentTimeMillis()): List<ParsedTransactionResult> {
        val earlier = mutableListOf<String>()
        var company = emptyList<String>()
        var carriedDate = now
        return segments(text.trim())
            .filterNot { REPAYMENT.containsMatchIn(normal(it)) }
            .take(MAX_ENTRIES)
            .map { segment ->
                val base = LocalHeuristicParser.parse(segment, friends, now = now)
                val payer = payerIn(segment, friends, earlier)
                val sharers = sharersIn(segment, friends, earlier, company)
                // "then ..." happened the same day as what came before it.
                if (base.date != now) carriedDate = base.date
                else if (TODAY.containsMatchIn(normal(segment))) carriedDate = now
                if (sharers.isNotEmpty()) company = sharers
                mentioned(segment, friends).forEach { if (it !in earlier) earlier += it }
                base.copy(
                    amount = moneyIn(segment) ?: 0.0,
                    merchant = titleIn(segment, friends + sharers + listOfNotNull(payer), base.category),
                    date = carriedDate,
                    note = segment,
                    splitWithPersonNames = sharers,
                    payer = payer,
                )
            }
    }
}
