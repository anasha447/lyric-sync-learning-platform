package de.anashabib.lyricsync.learning.application.port.out;

import de.anashabib.lyricsync.learning.application.port.out.dto.LearnerFacts;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Reads for the admin. Each method needs the same few queries for one learner and for thousands. */
public interface LearnerOverviewReader {

    /** Of these accounts, in one query. An account without a learner yet is missing. */
    Map<UUID, NameAndLevel> namesOf(Collection<UUID> accountIds);

    LearnerFacts factsOf(UUID accountId);

    /** A level nobody chose is missing. */
    Map<String, Integer> countPerLevel();

    /** A reason nobody gave is missing. Learners with several reasons count for each. */
    Map<String, Integer> countPerReason();

    /** Both are null until the learner gives them. */
    record NameAndLevel(String displayName, String level) {
    }
}
