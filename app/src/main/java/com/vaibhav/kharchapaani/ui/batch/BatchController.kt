package com.vaibhav.kharchapaani.ui.batch

import com.vaibhav.kharchapaani.data.db.entity.GroupEntity
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import com.vaibhav.kharchapaani.domain.BatchEntry
import com.vaibhav.kharchapaani.domain.SplitTargets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The several-expenses sheet: what's on it, and what's being done with it. */
data class BatchState(
    val cards: List<BatchEntry>,
    /** Shown above the cards: what was heard, or why this is the phone's own reading. */
    val notice: String? = null,
    /** The phone's reading is showing and the AI's is on its way. */
    val improving: Boolean = false,
    /** The person has changed or removed a card, so a late AI reading leaves them all alone. */
    val edited: Boolean = false,
    /** A name is being added as a friend; Save waits for it. */
    val addingFriend: Boolean = false,
)

/**
 * Holds the cards between reading a message and saving them. Reading and saving are the caller's
 * (MainViewModel); this only keeps the sheet's state, so it can be tested on its own.
 */
class BatchController {
    private val _state = MutableStateFlow<BatchState?>(null)
    /** null while the sheet is closed. */
    val state: StateFlow<BatchState?> = _state.asStateFlow()

    fun open(cards: List<BatchEntry>, notice: String? = null, improving: Boolean = false) {
        _state.value = BatchState(cards, notice, improving)
    }

    fun close() {
        _state.value = null
    }

    /** The AI's reading is in: it replaces the phone's, unless the person got there first. */
    fun improve(cards: List<BatchEntry>) {
        _state.update { current ->
            when {
                current == null -> null
                current.edited -> current.copy(improving = false)
                else -> current.copy(cards = cards, improving = false)
            }
        }
    }

    fun stopImproving(notice: String? = null) {
        _state.update { it?.copy(improving = false, notice = notice ?: it.notice) }
    }

    /** Save was tapped: the cards on screen are the ones to keep. */
    fun hold() {
        _state.update { it?.copy(improving = false, edited = true) }
    }

    fun change(card: BatchEntry) {
        _state.update { current ->
            current?.copy(cards = current.cards.map { if (it.key == card.key) card else it }, edited = true)
        }
    }

    fun remove(key: Int) {
        _state.update { current ->
            val left = current?.cards?.filterNot { it.key == key }.orEmpty()
            if (current == null || left.isEmpty()) null else current.copy(cards = left, edited = true)
        }
    }

    fun addingFriend(adding: Boolean) {
        _state.update { it?.copy(addingFriend = adding) }
    }

    /**
     * [name] is now a friend with [personId]: every card that was waiting on that name gets them,
     * as payer where it was the payer's name and as a sharer otherwise.
     */
    fun friendAdded(name: String, person: PersonEntity, groups: List<GroupEntity>) {
        _state.update { current ->
            current?.copy(
                edited = true,
                addingFriend = false,
                cards = current.cards.map { card ->
                    if (name !in card.unknownNames) {
                        card
                    } else {
                        val shares = SplitTargets.resolve(card.note, listOf(name), listOf(person), groups).personIds
                        val paid = card.payerId == null
                        card.copy(
                            payerId = if (paid) person.id else card.payerId,
                            participantIds = if (paid && card.participantIds == setOf(-1L)) card.participantIds else card.participantIds + shares + person.id,
                            unknownNames = card.unknownNames - name,
                        )
                    }
                },
            )
        }
    }
}
