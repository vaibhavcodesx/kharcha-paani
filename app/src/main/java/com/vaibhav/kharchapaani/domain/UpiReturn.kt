package com.vaibhav.kharchapaani.domain

/**
 * What happens around a trip to a UPI app. The app can't see whether the money went, so it asks once
 * on the way back, and only "Yes" records anything.
 */
enum class UpiReturn {
    Idle, Opened, Away, Asking;

    /** A UPI app was opened from the pay button. */
    fun opened() = Opened

    /** This app left the screen. Closing the app chooser never gets this far, so nothing is asked. */
    fun hidden() = if (this == Opened) Away else this

    fun returned() = if (this == Away) Asking else this

    fun answered() = Idle

    enum class Answer { Yes, No, Later;
        val records: Boolean get() = this == Yes
    }
}
