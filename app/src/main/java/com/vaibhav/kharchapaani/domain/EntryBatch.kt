package com.vaibhav.kharchapaani.domain

import com.vaibhav.kharchapaani.data.db.entity.GroupEntity
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import com.vaibhav.kharchapaani.data.db.entity.SplitShareEntity
import com.vaibhav.kharchapaani.data.db.entity.TransactionEntity
import com.vaibhav.kharchapaani.data.model.ParsedTransactionResult
import com.vaibhav.kharchapaani.ui.format.Money
import java.util.Locale

/** "Me", as split shares and payers store it. */
private const val ME = -1L

/** One card on the several-expenses sheet, as the person will save it. */
data class BatchEntry(
    val key: Int,
    val type: String,
    val title: String,
    val amount: String,
    val category: String,
    val paymentMethod: String,
    val date: Long,
    val note: String,
    /** null until someone says who paid. */
    val payerId: Long?,
    /** Who shares it, [ME] included when I'm in it. */
    val participantIds: Set<Long>,
    val groupId: Long?,
    /** Names heard that match no friend, or more than one. */
    val unknownNames: List<String> = emptyList(),
)

/** Why a card can't be saved yet; the sheet turns these into words. */
enum class BatchProblem { Amount, Payer, People, PayerNotInGroup, PersonNotInGroup }

/** What one card writes to the ledger. */
data class EntryToSave(
    val transaction: TransactionEntity,
    val paidByPersonId: Long,
    val shares: List<SplitShareEntity>,
)

/**
 * Turns several read expenses into cards, and cards into rows. Splits from here are always equal:
 * anything finer is an edit of the saved expense. Everything is matched against this account's own
 * friends and groups on the phone ([SplitTargets]).
 */
object EntryBatch {

    fun cards(
        read: List<ParsedTransactionResult>,
        people: List<PersonEntity>,
        groups: List<GroupEntity>,
        /** Group id to its members' person ids. */
        members: Map<Long, Set<Long>>,
        categoryFor: (type: String, raw: String) -> String,
        paymentFor: (raw: String) -> String,
    ): List<BatchEntry> = read.take(MultiExpenseParser.MAX_ENTRIES).mapIndexed { index, parsed ->
        card(index, parsed, people, groups, members, categoryFor, paymentFor)
    }

    private fun card(
        key: Int,
        parsed: ParsedTransactionResult,
        people: List<PersonEntity>,
        groups: List<GroupEntity>,
        members: Map<Long, Set<Long>>,
        categoryFor: (String, String) -> String,
        paymentFor: (String) -> String,
    ): BatchEntry {
        val target = SplitTargets.resolve(parsed.note, parsed.splitWithPersonNames, people, groups)
        val unknown = (target.unknownNames + target.ambiguousNames).toMutableList()

        val payerName = parsed.payer?.trim()
        val payerId: Long? = when {
            payerName == null || payerName.lowercase(Locale.ROOT) in SELF -> ME
            payerName.isEmpty() -> null
            else -> SplitTargets.resolve("", listOf(payerName), people, emptyList()).let { found ->
                found.personIds.singleOrNull().also { if (it == null && payerName !in unknown) unknown += payerName }
            }
        }

        val participants = linkedSetOf(ME)
        participants += target.personIds
        // A group named with nobody else is the whole group.
        if (target.groupId != null && target.personIds.isEmpty() && unknown.isEmpty()) {
            participants += members[target.groupId].orEmpty()
        }
        // A friend who paid for a bill being shared is part of it.
        if (participants.size > 1 && payerId != null) participants += payerId

        val type = parsed.type
        return BatchEntry(
            key = key,
            type = type,
            title = parsed.merchant,
            amount = if (isSavableAmount(parsed.amount)) Money.input(parsed.amount) else "",
            category = categoryFor(type, parsed.category),
            paymentMethod = paymentFor(parsed.paymentMethod),
            date = parsed.date,
            note = parsed.note,
            payerId = if (type == "income") ME else payerId,
            participantIds = if (type == "income") setOf(ME) else participants,
            groupId = if (type == "income") null else target.groupId,
            unknownNames = unknown,
        )
    }

    private val SELF = setOf("", "me", "i", "myself", "self", "you")

    fun isSplit(entry: BatchEntry): Boolean =
        entry.type != "income" && (entry.payerId != ME || entry.participantIds != setOf(ME))

    fun problem(
        entry: BatchEntry,
        people: List<PersonEntity>,
        groups: List<GroupEntity>,
        members: Map<Long, Set<Long>>,
    ): BatchProblem? {
        val amount = Money.parseInput(entry.amount)
        if (amount == null || !isSavableAmount(amount)) return BatchProblem.Amount
        val payer = entry.payerId ?: return BatchProblem.Payer
        if (payer != ME && people.none { it.id == payer }) return BatchProblem.Payer
        if (entry.participantIds.isEmpty()) return BatchProblem.People
        if (entry.participantIds.any { id -> id != ME && people.none { it.id == id } }) return BatchProblem.People
        val group = groups.firstOrNull { it.id == entry.groupId }
        if (group != null && group.isShared) {
            val inGroup = members[group.id].orEmpty()
            if (payer != ME && payer !in inGroup) return BatchProblem.PayerNotInGroup
            // A friend with no account can come as my guest; someone with one has to be a member.
            val outsider = entry.participantIds.any { id ->
                id != ME && id !in inGroup && people.firstOrNull { it.id == id }?.profileId != null
            }
            if (outsider) return BatchProblem.PersonNotInGroup
        }
        return null
    }

    /** A split with someone on the app, outside a shared group, never reaches them (decision 1). */
    fun staysOnThisPhone(entry: BatchEntry, people: List<PersonEntity>, groups: List<GroupEntity>): Boolean {
        if (!isSplit(entry) || groups.any { it.id == entry.groupId && it.isShared }) return false
        val involved = entry.participantIds + listOfNotNull(entry.payerId)
        return people.any { it.id in involved && it.profileId != null }
    }

    /** [entry] must have no [problem]. */
    fun toSave(entry: BatchEntry, people: List<PersonEntity>, groups: List<GroupEntity>): EntryToSave {
        val total = requireNotNull(Money.parseInput(entry.amount)) { "a card without an amount can't be saved" }
        val payer = entry.payerId ?: ME
        val split = isSplit(entry)
        val shared = groups.any { it.id == entry.groupId && it.isShared }
        val shares = if (!split) {
            emptyList()
        } else {
            val ids = entry.participantIds.sortedBy { if (it == ME) 0 else 1 }
            val amounts = SplitRounding.equal(total, ids, payer)
            ids.map { id ->
                val amount = amounts.getValue(id)
                val percentage = 100.0 / ids.size
                val person = people.firstOrNull { it.id == id }
                if (shared && id != ME && person != null && person.profileId == null) {
                    // Stored under me, the host, as the single-entry sheet stores a guest.
                    SplitShareEntity(splitId = 0, personId = ME, shareAmount = amount, percentage = percentage, guestName = person.name, guestPersonId = id)
                } else {
                    SplitShareEntity(splitId = 0, personId = id, shareAmount = amount, percentage = percentage)
                }
            }
        }
        val title = entry.title.ifBlank { if (entry.type == "income") "Income" else entry.category }
        return EntryToSave(
            transaction = TransactionEntity(
                type = entry.type,
                amount = total,
                category = TextLimits.category(entry.category),
                merchant = TextLimits.merchant(title),
                paymentMethod = TextLimits.paymentMethod(entry.paymentMethod),
                date = entry.date,
                note = TextLimits.note(entry.note),
                groupId = entry.groupId,
                isSplit = split,
            ),
            paidByPersonId = payer,
            shares = shares,
        )
    }
}
