package de.anashabib.lyricsync.identity.application.port.in.dto;

import de.anashabib.lyricsync.identity.domain.model.AccountOverview;

import java.util.List;

/** @param page counted from 0 */
public record AccountPage(List<AccountOverview> items, int page, int size, long totalItems) {
}
