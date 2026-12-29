package com.hospital.domain.value;

import com.hospital.contract.Contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

/**
 * Immutable currency-aware {@code Money} value object storing exact minor units (paise/cents)
 * as a {@code long}.
 *
 * <p><b>Why {@code double} is forbidden for hospital fares:</b> Binary IEEE-754 floating point
 * cannot represent base-10 fractions such as {@code 0.10} or {@code 0.20} exactly, leading to
 * accumulation drift across consultation bills and tax allocations. Storing paise as {@code long}
 * guarantees exact integer arithmetic and lossless remainder allocation.
 *
 * <p><b>Class Invariants (stated before fields):</b>
 * <ol>
 *   <li>Single-field: {@code minorUnits >= 0} (hospital fees and bills cannot be negative).</li>
 *   <li>Single-field: {@code currency != null} (every monetary amount carries an explicit ISO-4217 currency).</li>
 *   <li>Operational: {@code plus}, {@code minus}, {@code times}, and {@code allocate} preserve currency
 *       and conserve every paisa without creating or destroying minor units.</li>
 * </ol>
 */
public final class Money implements Comparable<Money> {

    private static final Currency INR = Currency.getInstance("INR");
    private static final Currency USD = Currency.getInstance("USD");

    private final long minorUnits;
    private final Currency currency;

    private Money(long minorUnits, Currency currency) {
        Contracts.require(minorUnits >= 0, "Money minorUnits (paise) cannot be negative: " + minorUnits);
        this.currency = Contracts.requireNonNull(currency, "currency");
        this.minorUnits = minorUnits;
        verifyInvariant();
    }

    public static Money ofMinor(long minorUnits, Currency currency) {
        return new Money(minorUnits, currency);
    }

    public static Money of(String majorUnitsDecimal, String currencyCode) {
        Contracts.requireNonBlank(majorUnitsDecimal, "amount");
        Contracts.requireNonBlank(currencyCode, "currencyCode");
        Currency curr = Currency.getInstance(currencyCode);
        return fromDecimalString(majorUnitsDecimal, curr);
    }

    public static Money inrPaise(long paise) {
        return new Money(paise, INR);
    }

    public static Money inr(long rupees) {
        Contracts.require(rupees >= 0, "Rupees cannot be negative: " + rupees);
        return new Money(Math.multiplyExact(rupees, 100L), INR);
    }

    public static Money inr(String rupeesDecimal) {
        return fromDecimalString(rupeesDecimal, INR);
    }

    public static Money usd(long dollars) {
        Contracts.require(dollars >= 0, "Dollars cannot be negative: " + dollars);
        return new Money(Math.multiplyExact(dollars, 100L), USD);
    }

    public static Money usdCents(long cents) {
        return new Money(cents, USD);
    }

    public static Money zero(Currency currency) {
        return new Money(0L, currency);
    }

    private static Money fromDecimalString(String decimalText, Currency currency) {
        Contracts.requireNonBlank(decimalText, "amount");
        Contracts.requireNonNull(currency, "currency");
        int fractionDigits = Math.max(currency.getDefaultFractionDigits(), 2);
        BigDecimal parsed = new BigDecimal(decimalText.trim());
        BigDecimal minorScaled = parsed.movePointRight(fractionDigits)
                .setScale(0, RoundingMode.HALF_EVEN);
        return new Money(minorScaled.longValueExact(), currency);
    }

    public long getMinorUnits() {
        return minorUnits;
    }

    public BigDecimal getAmount() {
        int fractionDigits = Math.max(currency.getDefaultFractionDigits(), 2);
        return BigDecimal.valueOf(minorUnits, fractionDigits);
    }

    public Currency getCurrency() {
        return currency;
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        Money result = new Money(Math.addExact(this.minorUnits, other.minorUnits), this.currency);
        Contracts.ensure(result.minorUnits >= this.minorUnits, "Sum must be >= operand");
        return result;
    }

    public Money minus(Money other) {
        requireSameCurrency(other);
        Contracts.require(this.minorUnits >= other.minorUnits,
                "Subtraction cannot yield negative Money: " + this + " - " + other);
        Money result = new Money(Math.subtractExact(this.minorUnits, other.minorUnits), this.currency);
        Contracts.ensure(result.minorUnits <= this.minorUnits, "Difference must be <= operand");
        return result;
    }

    public Money times(long multiplier) {
        Contracts.require(multiplier >= 0, "Multiplier cannot be negative: " + multiplier);
        return new Money(Math.multiplyExact(this.minorUnits, multiplier), this.currency);
    }

    public Money times(BigDecimal factor) {
        Contracts.requireNonNull(factor, "factor");
        Contracts.require(factor.compareTo(BigDecimal.ZERO) >= 0,
                "Factor cannot be negative: " + factor);
        long scaled = BigDecimal.valueOf(this.minorUnits)
                .multiply(factor)
                .setScale(0, RoundingMode.HALF_EVEN)
                .longValueExact();
        Money result = new Money(scaled, this.currency);
        Contracts.ensure(result.currency.equals(this.currency), "Currency must be preserved");
        return result;
    }

    public Money percentage(BigDecimal percent) {
        Contracts.requireNonNull(percent, "percent");
        Contracts.require(percent.compareTo(BigDecimal.ZERO) >= 0
                        && percent.compareTo(BigDecimal.valueOf(100)) <= 0,
                "Percentage must be between 0 and 100: " + percent);
        BigDecimal fraction = percent.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_EVEN);
        return times(fraction);
    }

    /**
     * Lossless penny-exact allocation across {@code parts} equal shares.
     * Remainder paise are distributed 1 paisa at a time to the earliest shares so the
     * sum of all returned shares equals {@code this} identically.
     */
    public List<Money> allocate(int parts) {
        Contracts.require(parts > 0, "Allocation parts must be > 0: " + parts);
        long baseShare = this.minorUnits / parts;
        long remainder = this.minorUnits % parts;

        List<Money> shares = new ArrayList<>(parts);
        for (int i = 0; i < parts; i++) {
            long shareMinor = baseShare + (i < remainder ? 1L : 0L);
            shares.add(new Money(shareMinor, this.currency));
        }

        long sumMinor = shares.stream().mapToLong(Money::getMinorUnits).sum();
        Contracts.ensure(sumMinor == this.minorUnits, "Allocation must conserve all minor units");
        return List.copyOf(shares);
    }

    /**
     * Lossless allocation by integer weights (e.g., hospital/doctor revenue split ratios).
     */
    public List<Money> allocate(int... ratios) {
        Contracts.requireNonNull(ratios, "ratios");
        Contracts.require(ratios.length > 0, "At least one ratio is required");
        long totalRatio = 0L;
        for (int ratio : ratios) {
            Contracts.require(ratio >= 0, "Allocation ratio cannot be negative: " + ratio);
            totalRatio = Math.addExact(totalRatio, ratio);
        }
        Contracts.require(totalRatio > 0, "Sum of allocation ratios must be > 0");

        List<Money> results = new ArrayList<>(ratios.length);
        long remainder = this.minorUnits;
        for (int ratio : ratios) {
            long share = (this.minorUnits * ratio) / totalRatio;
            results.add(new Money(share, this.currency));
            remainder -= share;
        }
        for (int i = 0; i < remainder; i++) {
            Money current = results.get(i);
            results.set(i, new Money(current.minorUnits + 1L, this.currency));
        }

        long sumMinor = results.stream().mapToLong(Money::getMinorUnits).sum();
        Contracts.ensure(sumMinor == this.minorUnits, "Weighted allocation must conserve all minor units");
        return List.copyOf(results);
    }

    public boolean isZero() {
        return minorUnits == 0L;
    }

    public boolean isGreaterThan(Money other) {
        requireSameCurrency(other);
        return this.minorUnits > other.minorUnits;
    }

    private void requireSameCurrency(Money other) {
        Contracts.requireNonNull(other, "other");
        Contracts.require(this.currency.equals(other.currency),
                "Currency mismatch: " + this.currency + " vs " + other.currency);
    }

    private void verifyInvariant() {
        Contracts.invariant(minorUnits >= 0, "Money minorUnits must remain non-negative");
        Contracts.invariant(currency != null, "Money currency must remain non-null");
    }

    @Override
    public int compareTo(Money other) {
        requireSameCurrency(other);
        return Long.compare(this.minorUnits, other.minorUnits);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Money other)) return false;
        return minorUnits == other.minorUnits && currency.equals(other.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(minorUnits, currency);
    }

    @Override
    public String toString() {
        return currency.getCurrencyCode() + " " + getAmount().toPlainString();
    }
}
