package ua.kpi.comsys.vthreads;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Сувора валідація пошукового запиту. */
final class QueryValidator {

    private static final Pattern IATA_CODE = Pattern.compile("[A-Z]{3}");

    private QueryValidator() {
    }

    /**
     * Перевіряє запит: IATA-коди у верхньому регістрі, різні пункти,
     * дата від сьогодні до сьогодні плюс один рік включно.
     *
     * @throws IllegalArgumentException якщо запит некоректний
     */
    static void validate(SearchQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("query cannot be null");
        }
        requireIataCode(query.origin(), "origin");
        requireIataCode(query.destination(), "destination");
        if (query.origin().equals(query.destination())) {
            throw new IllegalArgumentException("destination must differ from origin");
        }
        if (query.date() == null) {
            throw new IllegalArgumentException("date cannot be null");
        }
        LocalDate today = LocalDate.now();
        if (query.date().isBefore(today) || query.date().isAfter(today.plusYears(1))) {
            throw new IllegalArgumentException("date must be within one year from today");
        }
    }

    private static void requireIataCode(String code, String field) {
        if (code == null || !IATA_CODE.matcher(code).matches()) {
            throw new IllegalArgumentException(field + " must be a 3-letter uppercase IATA code");
        }
    }
}