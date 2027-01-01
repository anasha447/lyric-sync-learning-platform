package de.anashabib.lyricsync.catalog.adapter.out.persistence;

import de.anashabib.lyricsync.catalog.application.port.in.dto.CategoryCount;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongPage;
import de.anashabib.lyricsync.catalog.application.port.in.dto.SongSummary;
import de.anashabib.lyricsync.catalog.application.port.out.CategoryRepositoryPort;
import de.anashabib.lyricsync.catalog.domain.model.Category;
import de.anashabib.lyricsync.catalog.domain.model.Slug;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class CategoryPersistenceAdapter implements CategoryRepositoryPort {

    private static final String SELECT = "SELECT c.id, c.slug, c.name FROM catalog.category c ";

    private final JdbcClient jdbc;

    @Override
    public List<CategoryCount> findAll(int minPublished) {
        return jdbc.sql("""
                        SELECT c.id, c.slug, c.name, count(s.id) AS songs,
                               count(s.id) FILTER (WHERE s.status = 'PUBLISHED') AS published
                        FROM catalog.category c
                        LEFT JOIN catalog.song_category sc ON sc.category_id = c.id
                        LEFT JOIN catalog.song s ON s.id = sc.song_id
                        GROUP BY c.id
                        HAVING count(s.id) FILTER (WHERE s.status = 'PUBLISHED') >= ?
                        ORDER BY lower(c.name)
                        """).param(minPublished)
                .query((row, number) -> new CategoryCount(category(row, number), row.getInt("songs"), row.getInt("published")))
                .list();
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return jdbc.sql(SELECT + "WHERE c.id = ?").param(id).query(CategoryPersistenceAdapter::category).optional();
    }

    @Override
    public Optional<Category> findBySlug(Slug slug) {
        return jdbc.sql(SELECT + "WHERE c.slug = ?").param(slug.value()).query(CategoryPersistenceAdapter::category).optional();
    }

    @Override
    public Optional<Category> findByName(String name) {
        return jdbc.sql(SELECT + "WHERE lower(c.name) = lower(?)").param(name).query(CategoryPersistenceAdapter::category).optional();
    }

    @Override
    public void add(Category category) {
        jdbc.sql("INSERT INTO catalog.category (id, slug, name) VALUES (?, ?, ?)")
                .params(category.id(), category.slug().value(), category.name()).update();
    }

    @Override
    public void rename(UUID id, String name) {
        jdbc.sql("UPDATE catalog.category SET name = ? WHERE id = ?").params(name, id).update();
    }

    @Override
    public void delete(UUID id) {
        jdbc.sql("DELETE FROM catalog.category WHERE id = ?").param(id).update();
    }

    @Override
    public List<Category> findBySong(UUID songId) {
        return jdbc.sql(SELECT + "JOIN catalog.song_category sc ON sc.category_id = c.id WHERE sc.song_id = ? ORDER BY lower(c.name)")
                .param(songId).query(CategoryPersistenceAdapter::category).list();
    }

    @Override
    public void replace(UUID songId, Set<UUID> categoryIds) {
        jdbc.sql("DELETE FROM catalog.song_category WHERE song_id = ?").param(songId).update();
        categoryIds.forEach(id -> // three at most
                jdbc.sql("INSERT INTO catalog.song_category (song_id, category_id) VALUES (?, ?)").params(songId, id).update());
    }

    @Override
    public SongPage<SongSummary> findSongs(UUID categoryId, int page, int size) {
        String published = """
                FROM catalog.song_category sc
                JOIN catalog.song s ON s.id = sc.song_id
                JOIN catalog.artist a ON a.id = s.artist_id
                WHERE sc.category_id = ? AND s.status = 'PUBLISHED'
                """;
        List<SongSummary> songs = jdbc.sql("SELECT s.id, s.slug, s.title, a.name AS artist, s.cefr_level, s.duration_ms, s.cover_key "
                        + published + "ORDER BY s.published_at DESC, s.slug LIMIT ? OFFSET ?")
                .params(categoryId, size, (long) page * size).query(SongSummaryRows::read).list();
        long total = jdbc.sql("SELECT count(*) " + published).param(categoryId).query(Long.class).single();
        return new SongPage<>(songs, page, size, total);
    }

    private static Category category(ResultSet row, int number) throws SQLException {
        return new Category(row.getObject("id", UUID.class), new Slug(row.getString("slug")), row.getString("name"));
    }
}
