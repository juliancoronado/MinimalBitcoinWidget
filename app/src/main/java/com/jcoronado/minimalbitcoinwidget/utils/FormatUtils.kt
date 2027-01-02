package com.jcoronado.minimalbitcoinwidget.utils
import java.util.Currency
import java.text.NumberFormat
import java.text.DecimalFormat
import java.util.Locale

data class FormattedPrice(
    val symbol: String,
    val price: String,
    val symbolAtStart: Boolean
)

object FormatUtils {

    /**
     * Splits price and currency symbol, respecting local formatting rules
     * but prioritizing the "Native" symbol (e.g. "$" for MXN instead of "MXN").
     */
    fun formatPriceSeparated(price: Double, currencyCode: String): FormattedPrice {
        val currency = try {
            Currency.getInstance(currencyCode.uppercase(Locale.ROOT))
        } catch (_: Exception) {
            Currency.getInstance("USD") // default / fallback
        }

        // iterate available locales to find one where this currency is the default
        val nativeSymbol = getNativeSymbol(currency)

        // setup the Formatter based on User's DISPLAY Locale (for dots/commas)
        val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault())

        // make the formatter to use our "Native" symbol
        if (formatter is DecimalFormat) {
            val symbols = formatter.decimalFormatSymbols
            symbols.currencySymbol = nativeSymbol
            formatter.decimalFormatSymbols = symbols

            // fix spacing (standard Currency format often adds non-breaking spaces)
            val fractionDigits = if (currency.defaultFractionDigits >= 0) {
                currency.defaultFractionDigits
            } else {
                2
            }
            formatter.minimumFractionDigits = fractionDigits
            formatter.maximumFractionDigits = fractionDigits
        }

        val fullFormattedString = formatter.format(price)

        // determine symbol position and separate
        val isSymbolAtStart = fullFormattedString.trim().startsWith(nativeSymbol)

        // extract the price by removing the symbol from the string
        val priceOnly = fullFormattedString.replace(nativeSymbol, "").trim()

        return FormattedPrice(
            symbol = nativeSymbol,
            price = priceOnly,
            symbolAtStart = isSymbolAtStart
        )
    }

    /**
     * Formats price with native currency symbol and proper locale placement.
     */
    fun formatPrice(price: Double, currencyCode: String): String {
        val formatted = formatPriceSeparated(price, currencyCode)
        return if (formatted.symbolAtStart) {
            "${formatted.symbol}${formatted.price}"
        } else {
            "${formatted.price} ${formatted.symbol}"
        }
    }

    private fun getNativeSymbol(currency: Currency): String {
        val textSymbol = currency.getSymbol(Locale.getDefault()) // default fallback

        // if the default symbol is the same as the code (e.g. "MXN"),
        // it means we are getting a disambiguated international code.
        // we want to find the symbol (e.g. "$").
        if (textSymbol == currency.currencyCode) {
            val availableLocales = Locale.getAvailableLocales()
            for (locale in availableLocales) {
                try {
                    // check if this locale's currency is the one we are looking for
                    if (Currency.getInstance(locale) == currency) {
                        // return symbol as displayed in THAT locale.
                        return currency.getSymbol(locale)
                    }
                } catch (_: Exception) {
                    // some locales are not supported by Currency.getInstance(), ignore error
                }
            }
        }
        return textSymbol
    }

    fun formatChange(change: Double): String {
        val formatter = NumberFormat.getPercentInstance(Locale.getDefault()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return " ${formatter.format(change / 100)}"
    }

    /**
     * Formats price in a compact abbreviated form (e.g. "$96.4k", "¥14.9M", "89,1k €")
     * suitable for tight 1×1 micro-widgets and long currency strings inside expressive shapes,
     * preserving the native currency symbol, locale decimal separator, and prefix/suffix placement.
     */
    fun formatCompactPriceSeparated(price: Double, currencyCode: String): FormattedPrice {
        val currency = try {
            Currency.getInstance(currencyCode.uppercase(Locale.ROOT))
        } catch (_: Exception) {
            Currency.getInstance("USD")
        }

        val nativeSymbol = getNativeSymbol(currency)

        // Probe locale symbol placement using standard currency format
        val probeFormatter = NumberFormat.getCurrencyInstance(Locale.getDefault())
        if (probeFormatter is DecimalFormat) {
            val symbols = probeFormatter.decimalFormatSymbols
            symbols.currencySymbol = nativeSymbol
            probeFormatter.decimalFormatSymbols = symbols
        }
        val isSymbolAtStart = probeFormatter.format(1.0).trim().startsWith(nativeSymbol)

        val absPrice = kotlin.math.abs(price)
        val sign = if (price < 0) "-" else ""
        val numberFormatter = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            isGroupingUsed = false
        }

        val compactNumber = when {
            absPrice >= 1_000_000_000.0 -> {
                val scaled = absPrice / 1_000_000_000.0
                val decimals = if (scaled >= 100.0) 0 else 1
                numberFormatter.minimumFractionDigits = decimals
                numberFormatter.maximumFractionDigits = decimals
                "${sign}${numberFormatter.format(scaled)}B"
            }
            absPrice >= 1_000_000.0 -> {
                val scaled = absPrice / 1_000_000.0
                val decimals = if (scaled >= 100.0) 0 else 1
                numberFormatter.minimumFractionDigits = decimals
                numberFormatter.maximumFractionDigits = decimals
                "${sign}${numberFormatter.format(scaled)}M"
            }
            absPrice >= 100_000.0 -> {
                val scaled = absPrice / 1_000.0
                numberFormatter.minimumFractionDigits = 0
                numberFormatter.maximumFractionDigits = 0
                "${sign}${numberFormatter.format(scaled)}k"
            }
            absPrice >= 1_000.0 -> {
                val scaled = absPrice / 1_000.0
                numberFormatter.minimumFractionDigits = 1
                numberFormatter.maximumFractionDigits = 1
                "${sign}${numberFormatter.format(scaled)}k"
            }
            else -> {
                val decimals = if (absPrice >= 100.0 || currency.defaultFractionDigits == 0) 0 else 1
                numberFormatter.minimumFractionDigits = decimals
                numberFormatter.maximumFractionDigits = decimals
                "${sign}${numberFormatter.format(absPrice)}"
            }
        }

        return FormattedPrice(
            symbol = nativeSymbol,
            price = compactNumber,
            symbolAtStart = isSymbolAtStart
        )
    }

    /**
     * Formats percentage change concisely for 1×1 micro-widgets (e.g. "2.4%", "12%", "0.0%").
     * Sign is conveyed by the adjacent trend icon/color, keeping the string ultra-short.
     */
    fun formatCompactChange(change: Double): String {
        val absChange = kotlin.math.abs(change)
        val numberFormatter = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            isGroupingUsed = false
            val decimals = if (absChange >= 10.0) 0 else 1
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return "${numberFormatter.format(absChange)}%"
    }
}