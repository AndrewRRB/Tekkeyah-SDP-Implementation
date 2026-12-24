package com.tekkeyah.model.DTO;

/** Totals over every saved donation, plus the number of volunteers. Nothing about any one person. */
public record LedgerStatsResponse(double totalFunds, double foodKg, long donations, long volunteers) {
}
