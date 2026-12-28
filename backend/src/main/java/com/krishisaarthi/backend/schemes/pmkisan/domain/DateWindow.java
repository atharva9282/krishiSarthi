package com.krishisaarthi.backend.schemes.pmkisan.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Inclusive observed bounds. An absent bound is unknown, not an infinite interval. */
public record DateWindow(Optional<LocalDate> from, Optional<LocalDate> to) {
    public DateWindow {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isPresent() && to.isPresent() && to.get().isBefore(from.get())) {
            throw new IllegalArgumentException("End precedes start");
        }
    }

    public static DateWindow unknown() { return new DateWindow(Optional.empty(), Optional.empty()); }

    public Relation at(LocalDate date) {
        Objects.requireNonNull(date, "date");
        if (from.filter(date::isBefore).isPresent() || to.filter(date::isAfter).isPresent()) {
            return Relation.OUTSIDE;
        }
        return from.isPresent() && to.isPresent() ? Relation.WITHIN : Relation.UNKNOWN;
    }

    public enum Relation { WITHIN, OUTSIDE, UNKNOWN }
}
