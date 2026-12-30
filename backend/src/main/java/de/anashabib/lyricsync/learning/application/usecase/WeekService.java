package de.anashabib.lyricsync.learning.application.usecase;

import de.anashabib.lyricsync.learning.application.port.in.WeekUseCase;
import de.anashabib.lyricsync.learning.application.port.in.dto.Week;
import de.anashabib.lyricsync.learning.application.port.in.dto.Week.Day;
import de.anashabib.lyricsync.learning.application.port.in.dto.Week.Summary;
import de.anashabib.lyricsync.learning.application.port.in.dto.Week.Today;
import de.anashabib.lyricsync.learning.application.port.out.ActivityStore;
import de.anashabib.lyricsync.learning.application.port.out.ActivityStore.Answers;
import de.anashabib.lyricsync.learning.application.port.out.LearnerStore;
import de.anashabib.lyricsync.learning.domain.model.DailyGoal;
import de.anashabib.lyricsync.learning.domain.model.Learner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
class WeekService implements WeekUseCase {

    private final LearnerStore learners;
    private final ActivityStore activity;

    @Override
    public Week get(UUID accountId) {
        Instant now = Instant.now();
        learners.add(Learner.create(accountId, now));
        Learner learner = learners.get(accountId);
        LocalDate today = learner.dayOf(now);
        LocalDate firstDay = learner.dayOf(learner.createdAt());
        LocalDate start = today.minusDays(DailyGoal.DAYS_SHOWN - 1);
        DailyGoal goal = new DailyGoal(firstDay, activity.songDays(accountId, start, today), activity.reviewedWords(accountId, start, today));

        return new Week(
                new Today(goal.isDone(today), goal.songDays().contains(today), goal.wordsOn(today), DailyGoal.WORDS),
                goal.lastDays(today).stream().map(day -> new Day(day.date(), day.state())).toList(),
                activity.learnedWords(accountId),
                DailyGoal.lastPeriod(firstDay, today).map(period -> summary(accountId, period)).orElse(null));
    }

    private Summary summary(UUID accountId, DailyGoal.Period period) {
        Answers answers = activity.answers(accountId, period.start(), period.end());
        return answers.known() + answers.notYet() == 0 ? null
                : new Summary(period.start(), period.end(), answers.known(), answers.notYet());
    }
}
