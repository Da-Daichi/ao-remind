package com.example.ao_reminder.review;

import org.junit.Test;
import java.time.Instant;
import java.util.function.Supplier;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.State;
import static org.junit.Assert.*;

public class ReviewServiceTest {
    @Test
    public void firstReviewCreatesCardAndSavesResult() {
        TestRepository repository = new TestRepository();
        ReviewService service = new ReviewService(repository);

        CardAndReviewLog result =
                service.review(12L, Rating.GOOD);

        assertEquals(12L, repository.loadedArticleId);
        assertEquals(12L, repository.savedArticleId);
        assertSame(result, repository.savedResult);

        assertEquals(TestRepository.INITIAL_CARD_ID, result.card().getCardId());
        assertEquals(Rating.GOOD, result.reviewLog().rating());
        assertEquals(
                result.card().getCardId(),
                result.reviewLog().cardId()
        );
        assertEquals(Integer.valueOf(1), result.card().getStep());
        assertNotNull(result.card().getLastReview());
    }

    @Test
    public void nextReviewContinuesSavedLearningStep() {
        TestRepository repository = new TestRepository();
        repository.card = Card.builder()
                .cardId(42)
                .state(State.LEARNING)
                .step(1)
                .stability(2.0)
                .difficulty(5.0)
                .lastReview(Instant.now().minusSeconds(600))
                .build();

        ReviewService service = new ReviewService(repository);

        CardAndReviewLog result =
                service.review(12L, Rating.GOOD);

        assertEquals(42, result.card().getCardId());
        assertEquals(State.REVIEW, result.card().getState());
        assertNull(result.card().getStep());
        assertSame(result, repository.savedResult);
    }

    @Test
    public void loadFailureDoesNotCreateOrSaveNewCard() {
        TestRepository repository = new TestRepository();
        repository.loadFailure =
                new IllegalStateException("取得失敗");

        ReviewService service = new ReviewService(repository);

        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                () -> service.review(12L, Rating.GOOD)
        );

        assertSame(repository.loadFailure, failure);
        assertEquals(0, repository.saveCalls);
    }

    @Test
    public void saveFailureIsReportedToCaller() {
        TestRepository repository = new TestRepository();
        repository.saveFailure =
                new IllegalStateException("保存失敗");

        ReviewService service = new ReviewService(repository);

        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                () -> service.review(12L, Rating.GOOD)
        );

        assertSame(repository.saveFailure, failure);
        assertEquals(1, repository.saveCalls);
        assertNull(repository.savedResult);
    }

    @Test
    public void invalidInputDoesNotAccessRepository() {
        TestRepository repository = new TestRepository();
        ReviewService service = new ReviewService(repository);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.review(0L, Rating.GOOD)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> service.review(-1L, Rating.GOOD)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> service.review(12L, null)
        );

        assertEquals(0, repository.loadCalls);
        assertEquals(0, repository.saveCalls);
    }

    @Test
    public void reviewSchedulesReminderWithCardDueAndArticleTitle() {
        TestRepository repository = new TestRepository();
        repository.articleTitle = "復習通知テスト記事";
        TestReminderScheduler scheduler = new TestReminderScheduler();
        ReviewService service = new ReviewService(repository, scheduler);

        CardAndReviewLog result = service.review(12L, Rating.GOOD);

        assertEquals(1, scheduler.scheduleCalls);
        assertEquals(result.card().getCardId(), scheduler.scheduledCardId);
        assertEquals(
                result.card().getDue().toEpochMilli(),
                scheduler.scheduledDueAtMillis
        );
        assertEquals("復習通知テスト記事", scheduler.scheduledArticleTitle);
    }

    @Test
    public void saveFailureDoesNotScheduleReminder() {
        TestRepository repository = new TestRepository();
        repository.articleTitle = "保存失敗テスト記事";
        repository.saveFailure = new IllegalStateException("保存失敗");
        TestReminderScheduler scheduler = new TestReminderScheduler();
        ReviewService service = new ReviewService(repository, scheduler);

        assertThrows(
                IllegalStateException.class,
                () -> service.review(12L, Rating.GOOD)
        );

        assertEquals(0, scheduler.scheduleCalls);
    }

    //DB未実装のため、仮で設定している。
    private static class TestRepository
            implements ReviewService.ReviewRepository {

        private static final int INITIAL_CARD_ID = 100;

        Card card;
        String articleTitle;
        long loadedArticleId;
        long savedArticleId;
        int loadCalls;
        int saveCalls;

        CardAndReviewLog savedResult;

        RuntimeException loadFailure;
        RuntimeException saveFailure;

        @Override
        public Card findCardByArticleId(long articleId) {
            loadCalls++;
            loadedArticleId = articleId;

            if (loadFailure != null) {
                throw loadFailure;
            }
            return card;
        }

        @Override
        public <T> T runInTransaction(Supplier<T> operation) {
            return operation.get();
        }

        @Override
        public Card createInitialCard(long articleId) {
            return Card.builder().cardId(INITIAL_CARD_ID).build();
        }

        @Override
        public void saveReview(
                long articleId,
                CardAndReviewLog result
        ) {
            saveCalls++;

            if (saveFailure != null) {
                throw saveFailure;
            }

            savedArticleId = articleId;
            savedResult = result;
            card = result.card();
        }

        @Override
        public String findArticleTitleById(long articleId) {
            return articleTitle;
        }
    }

    private static class TestReminderScheduler
            implements ReviewService.ReminderScheduler {

        int scheduleCalls;
        long scheduledCardId;
        long scheduledDueAtMillis;
        String scheduledArticleTitle;

        @Override
        public void schedule(
                long cardId,
                long dueAtMillis,
                String articleTitle
        ) {
            scheduleCalls++;
            scheduledCardId = cardId;
            scheduledDueAtMillis = dueAtMillis;
            scheduledArticleTitle = articleTitle;
        }
    }
}
