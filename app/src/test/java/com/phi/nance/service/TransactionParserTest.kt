package com.phi.nance.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionParserTest {

    // ── Issue #149 expected behaviour cases ───────────────────────────────────

    @Test
    fun `credit card spend is parsed as expense with clean merchant`() {
        val result = TransactionParser.parse(
            "Rs.500.00 spent on your HDFC Bank Credit Card at Amazon on 31-12-26"
        )
        assertNotNull(result)
        assertEquals(500.0, result!!.amount, 0.01)
        assertEquals("₹", result.currency)
        assertTrue(result.isExpense)
        assertEquals("Amazon", result.merchant)
    }

    @Test
    fun `upi debit mentioning payee credited is parsed as expense`() {
        val result = TransactionParser.parse(
            "Your a/c XX1234 debited by Rs 250.00 and VPA canteen@ybl credited. UPI Ref 1234"
        )
        assertNotNull(result)
        assertEquals(250.0, result!!.amount, 0.01)
        assertEquals("₹", result.currency)
        assertTrue(result.isExpense)
    }

    @Test
    fun `available balance before debit is ignored in favor of txn amount`() {
        val result = TransactionParser.parse(
            "Avl Bal Rs 45,000.00. Rs 300 debited for UPI txn"
        )
        assertNotNull(result)
        assertEquals(300.0, result!!.amount, 0.01)
        assertEquals("₹", result.currency)
        assertTrue(result.isExpense)
    }

    @Test
    fun `personal chat mentioning amount is ignored`() {
        val result = TransactionParser.parse(
            "Hey can you send me ₹200 tomorrow?"
        )
        assertNull(result)
    }

    @Test
    fun `promotional discount message is ignored`() {
        val result = TransactionParser.parse(
            "Get flat Rs 100 off on your next order! Shop now"
        )
        assertNull(result)
    }

    @Test
    fun `declined transaction is ignored`() {
        val result = TransactionParser.parse(
            "Txn of Rs 999 at Flipkart was declined"
        )
        assertNull(result)
    }

    @Test
    fun `upcoming debit reminder is ignored`() {
        val result = TransactionParser.parse(
            "Rs 649 will be debited from your account on 05-01-27 for Netflix"
        )
        assertNull(result)
    }

    @Test
    fun `refund message is parsed as income`() {
        val result = TransactionParser.parse(
            "Rs 150 refunded to your a/c XX1234"
        )
        assertNotNull(result)
        assertEquals(150.0, result!!.amount, 0.01)
        assertEquals("₹", result.currency)
        assertFalse(result.isExpense)
    }

    // ── Additional edge cases ─────────────────────────────────────────────────

    @Test
    fun `otp message with transaction amount is still ignored`() {
        val result = TransactionParser.parse(
            "Your OTP is 482910 for txn of Rs 500 at Swiggy"
        )
        assertNull(result)
    }

    @Test
    fun `credit card spend with trailing credit limit picks spend amount`() {
        val result = TransactionParser.parse(
            "Rs 1,200 spent on Credit Card at Zomato. Avl Credit Limit Rs 80,000"
        )
        assertNotNull(result)
        assertEquals(1200.0, result!!.amount, 0.01)
        assertEquals("₹", result.currency)
        assertTrue(result.isExpense)
        assertEquals("Zomato", result.merchant)
    }

    @Test
    fun `direct bank account credit is parsed as income`() {
        val result = TransactionParser.parse(
            "Your a/c XX9999 is credited with Rs 10,000 on 31-12-26"
        )
        assertNotNull(result)
        assertEquals(10000.0, result!!.amount, 0.01)
        assertEquals("₹", result.currency)
        assertFalse(result.isExpense)
    }

    @Test
    fun `merchant name strips trailing date and upi reference`() {
        val result = TransactionParser.parse(
            "Paid Rs 450 to Swiggy on 31-12-26. UPI Ref 987654"
        )
        assertNotNull(result)
        assertEquals(450.0, result!!.amount, 0.01)
        assertEquals("₹", result.currency)
        assertTrue(result.isExpense)
        assertEquals("Swiggy", result.merchant)
    }

    @Test
    fun `cashback message is parsed as income`() {
        val result = TransactionParser.parse(
            "You received cashback of Rs 75 in your wallet on 31-12-26"
        )
        assertNotNull(result)
        assertEquals(75.0, result!!.amount, 0.01)
        assertEquals("₹", result.currency)
        assertFalse(result.isExpense)
    }

    @Test
    fun `failed transaction message is ignored`() {
        val result = TransactionParser.parse(
            "Payment of Rs 1,500 to Electricity Board failed due to insufficient balance"
        )
        assertNull(result)
    }
}
