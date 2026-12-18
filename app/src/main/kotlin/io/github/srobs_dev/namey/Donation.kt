package io.github.srobs_dev.namey

/** Where people can send a gift. Fill in the same addresses as in README.md before a release. */
enum class Donation(val address: String, private val scheme: String) {
    LIGHTNING("srobs-dev@cake.cash", "lightning"),
    BITCOIN("bc1qu7gmw8e6c7qzx50sgrs8uj53ynw85xhsg83y46", "bitcoin"),
    ;

    /** Wallets open this link and read it from the QR code. */
    val uri: String get() = "$scheme:$address"
}
