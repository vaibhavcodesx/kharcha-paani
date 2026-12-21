package com.vaibhav.kharchapaani.domain

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The web edition's forty sentences (written without looking at its reader), read by the phone's
 * port of it, plus the owner's own example of several expenses in one breath.
 */
@RunWith(RobolectricTestRunner::class) // org.json
@Config(sdk = [36])
class MultiExpenseParserTest {

    private data class Read(val amount: Double, val payer: String?, val sharers: List<String>)

    private fun read(text: String, friends: List<String>): List<Read> =
        MultiExpenseParser.parse(text, friends, now = 1_800_000_000_000L).map {
            // The fixtures write "me" for me and null for unclear; the app writes null and "".
            val payer = when (it.payer) {
                null -> "me"
                "" -> null
                else -> it.payer
            }
            // The fixtures list a friend's name wherever one shares.
            Read(it.amount, payer, it.splitWithPersonNames.sorted())
        }

    @Test
    fun `the ordinary sentences read exactly`() {
        val cases = JSONArray(javaClass.getResource("/multi_expense_phrases.json")!!.readText())
        val wrong = mutableListOf<String>()
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            if (case.optBoolean("hard")) continue
            val friends = case.getJSONArray("friends").let { list -> (0 until list.length()).map(list::getString) }
            val expected = case.getJSONArray("expected").let { list ->
                (0 until list.length()).map { n ->
                    val entry = list.getJSONObject(n)
                    val sharers = entry.getJSONArray("splitWith")
                    Read(
                        entry.getDouble("amount"),
                        if (entry.isNull("payer")) null else entry.getString("payer"),
                        (0 until sharers.length()).map(sharers::getString).sorted(),
                    )
                }
            }
            val got = read(case.getString("text"), friends)
            if (got != expected) wrong += "${case.getString("id")}: expected $expected but read $got"
        }
        assertEquals("", wrong.joinToString("\n"))
    }

    @Test
    fun `the owner's example is two expenses, and we means the same company`() {
        val got = read(
            "I went with Aryan and Meena to this restaurant. Aryan paid ₹500. " +
                "Then we went back to the hostel in an auto, and I paid ₹50",
            listOf("Aryan"),
        )

        assertEquals(
            listOf(
                Read(500.0, "Aryan", listOf("Aryan", "Meena")),
                Read(50.0, "me", listOf("Aryan", "Meena")),
            ),
            got,
        )
    }

    @Test
    fun `one expense stays one, whatever else has numbers in it`() {
        assertEquals(1, read("2 coffees 300", emptyList()).size)
        assertEquals(1, read("dinner 1200 with Rohan paid by gpay", listOf("Rohan")).size)
        assertEquals(1, read("hum 4 log the, lunch 1200", emptyList()).size)
        assertEquals(1, read("auto at 5:30 80", emptyList()).size)
    }

    @Test
    fun `money paid back is not an expense`() {
        val got = read("chai 40, Aryan paid me back 200", listOf("Aryan"))

        assertEquals(listOf(40.0), got.map { it.amount })
    }

    @Test
    fun `a later part keeps the earlier day until it names another`() {
        val now = 1_800_000_000_000L
        val day = 24L * 60 * 60 * 1000
        val dates = MultiExpenseParser.parse("parso movie 600, phir popcorn 250, aaj chai 30", now = now).map { it.date }

        assertEquals(listOf(now - 2 * day, now - 2 * day, now), dates)
    }
}
