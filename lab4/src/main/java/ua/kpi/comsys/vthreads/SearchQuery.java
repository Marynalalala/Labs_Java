package ua.kpi.comsys.vthreads;

import java.time.LocalDate;

/** Запит на пошук авіаперельотів і готелів. */
public record SearchQuery(String origin, String destination, LocalDate date) {
}