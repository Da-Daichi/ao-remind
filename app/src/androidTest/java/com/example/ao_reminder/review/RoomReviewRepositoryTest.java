package com.example.ao_reminder.review;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.ao_reminder.data.AppDatabase;
import com.example.ao_reminder.data.ArticleEntity;
import com.example.ao_reminder.data.CardEntity;
import com.example.ao_reminder.data.ReviewLogEntity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.NoSuchElementException;

import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.State;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

@RunWith(AndroidJUnit4.class)
public class RoomReviewRepositoryTest {
    private static final String USER_ID = "user-1";

    private AppDatabase database;
    private RoomReviewRepository repository;
    private ReviewService service;

    @Before
    public void setUp() {
        Context context =
                InstrumentationRegistry.getInstrumentation().getTargetContext();

        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .build();
        repository = new RoomReviewRepository(database);
        service = new ReviewService(repository);
    }

    @After
    public void tearDown() {
        if (database != null) {
            database.close();
        }
    }

    @Test(expected = NoSuchElementException.class)
    public void findCardByArticleId_articleMissing_throwsNoSuchElementException() {
        repository.findCardByArticleId(1L);
    }

    @Test
    public void findCardByArticleId_articleExistsWithoutCard_returnsNull() {
        long articleId = insertTestArticle();

        assertNull(repository.findCardByArticleId(articleId));
    }

    @Test
    public void review_secondGoodRating_updatesSameCardAndAddsReviewLog() {
        long articleId = insertTestArticle();

        CardAndReviewLog firstResult = service.review(articleId, Rating.GOOD);

        Card firstCard = repository.findCardByArticleId(articleId);
        assertNotNull(firstCard);
        assertEquals(firstCard.getCardId(), firstResult.card().getCardId());
        assertEquals(firstCard.getCardId(), firstResult.reviewLog().cardId());
        assertEquals(State.LEARNING, firstCard.getState());
        assertEquals(Integer.valueOf(1), firstCard.getStep());

        int cardId = firstCard.getCardId();
        List<ReviewLogEntity> firstLogs = database.reviewDao().getLogsForCard(cardId);
        assertEquals(1, firstLogs.size());
        assertEquals(CardEntity.CardState.NEW, firstLogs.get(0).state);

        service.review(articleId, Rating.GOOD);

        Card secondCard = repository.findCardByArticleId(articleId);
        assertNotNull(secondCard);
        assertEquals(cardId, secondCard.getCardId());
        assertEquals(State.REVIEW, secondCard.getState());
        assertNull(secondCard.getStep());

        CardEntity savedCard = database.cardDao().getCardByArticleId(articleId);
        assertNotNull(savedCard);
        assertEquals(cardId, savedCard.cardID);
        assertEquals(articleId, savedCard.articleID);
        assertEquals(2, savedCard.reps);

        List<ReviewLogEntity> logs = database.reviewDao().getLogsForCard(cardId);
        assertEquals(2, logs.size());
        assertTrue(logs.stream().anyMatch(log -> log.state == CardEntity.CardState.LEARNING));

        for (ReviewLogEntity log : logs) {
            assertEquals(ReviewLogEntity.Rating.GOOD, log.rating);
        }
    }

    @Test
    public void review_firstReviewLogInsertFails_rollsBackCardInsert() {
        long articleId = insertTestArticle();

        database.getOpenHelper().getWritableDatabase().execSQL(
                "CREATE TRIGGER reject_review_log_insert " +
                        "BEFORE INSERT ON review_logs " +
                        "BEGIN SELECT RAISE(ABORT, 'test: reject review log'); END"
        );

        assertThrows(
                SQLiteConstraintException.class,
                () -> service.review(articleId, Rating.GOOD)
        );

        assertNull(database.cardDao().getCardByArticleId(articleId));
    }

    @Test
    public void findCardByArticleId_onlyAnotherArticleHasCard_returnsNull() {
        long articleWithCardId = insertTestArticle();
        long articleWithoutCardId = insertTestArticle();

        service.review(articleWithCardId, Rating.GOOD);
        assertNotNull(repository.findCardByArticleId(articleWithCardId));

        assertNull(repository.findCardByArticleId(articleWithoutCardId));
    }

    @Test
    public void saveReview_articleMissing_throwsNoSuchElementException() {
        long missingArticleId = 1L;
        CardAndReviewLog result =
                ReviewCalculator.review(Card.builder().build(), Rating.GOOD);

        assertThrows(
                NoSuchElementException.class,
                () -> repository.saveReview(missingArticleId, result)
        );
    }

    @Test
    public void review_withReminderScheduler_schedulesSavedCardAndArticleTitle() {
        long articleId = insertTestArticle();
        long[] scheduledCardId = new long[1];
        long[] scheduledDueAt = new long[1];
        String[] scheduledTitle = new String[1];

        ReviewService serviceWithScheduler = new ReviewService(
                repository,
                (cardId, dueAtMillis, articleTitle) -> {
                    scheduledCardId[0] = cardId;
                    scheduledDueAt[0] = dueAtMillis;
                    scheduledTitle[0] = articleTitle;
                }
        );

        CardAndReviewLog result = serviceWithScheduler.review(articleId, Rating.GOOD);

        assertEquals(result.card().getCardId(), scheduledCardId[0]);
        assertEquals(result.card().getDue().toEpochMilli(), scheduledDueAt[0]);
        assertEquals("テスト記事", scheduledTitle[0]);
    }

    private long insertTestArticle() {
        return database.articleDao().insertArticle(new ArticleEntity(
                USER_ID,
                "テスト記事",
                "https://example.com/article",
                null,
                null,
                System.currentTimeMillis()
        ));
    }
}