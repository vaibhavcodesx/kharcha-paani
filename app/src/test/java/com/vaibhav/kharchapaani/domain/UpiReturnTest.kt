package com.vaibhav.kharchapaani.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class UpiReturnTest {
    @Test fun `asks only after the app was left for the payment and come back to`() {
        val opened = UpiReturn.Idle.opened()
        assertEquals("the chooser was closed", UpiReturn.Opened, opened.returned())
        assertEquals(UpiReturn.Asking, opened.hidden().returned())
        assertEquals("never opened a UPI app", UpiReturn.Idle, UpiReturn.Idle.hidden().returned())
        assertEquals("asked once", UpiReturn.Idle, UpiReturn.Asking.answered().hidden().returned())
    }

    @Test fun `only Yes records the payment`() {
        assertEquals(listOf(UpiReturn.Answer.Yes), UpiReturn.Answer.entries.filter { it.records })
    }
}
