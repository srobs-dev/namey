package io.github.srobs_dev.namey

import org.junit.Assert.assertEquals
import org.junit.Test

class DonationTest {
    @Test
    fun linksStartWithTheWalletScheme() {
        assertEquals("lightning:${Donation.LIGHTNING.address}", Donation.LIGHTNING.uri)
        assertEquals("bitcoin:${Donation.BITCOIN.address}", Donation.BITCOIN.uri)
    }
}
