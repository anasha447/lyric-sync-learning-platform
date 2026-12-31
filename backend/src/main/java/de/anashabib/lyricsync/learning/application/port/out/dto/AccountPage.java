package de.anashabib.lyricsync.learning.application.port.out.dto;

import java.util.List;

public record AccountPage(List<AccountOverview> items, int page, int size, long totalItems) {
}
