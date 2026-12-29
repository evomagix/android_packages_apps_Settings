/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom.spoof

import java.util.Locale

/**
 * Identifies installed banking, fintech, payment, and e-government identity apps
 * so users can enable Hide Dev/ADB + Hide Accessibility in a single tap.
 */
object BankingAppDetector {

    private val KNOWN_PACKAGES = setOf(
        // Spain & EU banks
        "com.bbva.bbvacontigo",
        "es.bancosantander.apps",
        "es.lacaixa.mobile.android.newwapicon",
        "com.imaginbank.app",
        "www.ingdirect.nativeframe",
        "net.inverline.bancosabadell.officelocator.android",
        "es.openbank.mobile",
        "com.bankinter.launcher",
        "es.evobanco.bancamovil",
        "es.ibercaja.ibercajaapp",
        "es.unicaja.univia",
        "es.kutxabank.android",
        "es.abanca.bancamovil",
        "es.cajamar.wefferent",
        "es.cajarural.ruralvia",
        "com.pibank.app",
        "es.myinvestor.app",
        "com.myinvestor.app",
        // European & Global Neo-banks / Fintech / Payments
        "com.revolut.revolut",
        "de.number26.android",
        "com.transferwise.android",
        "de.traderepublic.app",
        "com.bunq.android",
        "com.paypal.android.p2pmobile",
        "com.google.android.apps.walletnfcrel",
        "com.google.android.apps.nbu.paisa.user",
        "com.curve.app",
        "com.vivawallet.app",
        "com.klarna.android",
        "com.bnext.app",
        "com.verse.app",
        // Spain e-Government & ID
        "es.gob.clave",
        "es.gob.carpeta",
        "es.dgt.midgt",
        "es.aeat.app",
        "es.fnmt.certificado",
        // Global major banks & crypto
        "com.mercadopago.wallet",
        "com.nu.production",
        "com.chase.sig.android",
        "com.infonow.bofa",
        "com.citi.citimobile",
        "uk.co.hsbc.hsbcukmobilebanking",
        "com.barclays.android.barclaysmobilebanking",
        "co.uk.getmondo",
        "com.starlingbank.android",
        "com.lloydsbank.mobile",
        "com.natwest.mobile",
        "com.binance.dev",
        "com.coinbase.android",
        "com.kraken.invest.app",
        "com.bybit.app",
    )

    private val KEYWORDS = listOf(
        "bank", "banco", "banca", "caja", "bbva", "santander", "caixabank",
        "sabadell", "openbank", "bankinter", "ibercaja", "unicaja", "kutxabank",
        "abanca", "revolut", "fintech", "bizum", "paypal", "wallet", "myinvestor",
        "traderepublic", "number26", "ruralvia",
    )

    fun isBankingOrFintech(packageName: String, label: String = ""): Boolean {
        if (packageName in KNOWN_PACKAGES) return true
        val lowerPkg = packageName.lowercase(Locale.US)
        val lowerLabel = label.lowercase(Locale.US)
        return KEYWORDS.any { kw -> lowerPkg.contains(kw) || lowerLabel.contains(kw) }
    }
}
