package ua.kpi.comsys.vthreads;

import java.math.BigDecimal;

/** Пропозиція одного провайдера. */
public record TravelOffer(String providerName, BigDecimal price, double rating, String details) {
}