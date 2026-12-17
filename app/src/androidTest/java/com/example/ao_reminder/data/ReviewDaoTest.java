package com.example.ao_reminder.data;

import android.content.Context;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

/** 復習保存、ID不一致の拒否、トランザクションのロールバックを確認するテスト */
@RunWith(AndroidJUnit4.class)
public class ReviewDaoTest {
    private AppDatabase database;
    private ArticleDao articleDao;
    private CardDao cardDao;
    private ReviewDao reviewDao;

    @Before
    public void createDatabase() {
        Context context =
                InstrumentationRegistry.getInstrumentation().getTargetContext();

        database = Room.inMemoryDatabaseBuilder(
                context,
                AppDatabase.class
        ).allowMainThreadQueries().build();

        articleDao = database.articleDao();
        cardDao = database.cardDao();
        reviewDao = database.reviewDao();
    }

    @After
    public void closeDatabase() {
        if (database != null) {
            database.close();
        }
    }

    // 1回の復習保存でカードが更新され、対応する履歴が追加されることを確認する
    @Test
    public void saveReviewUpdatesCardAndAddsReviewLog() {
        CardEntity originalCard = insertNewCard();
        long now = System.currentTimeMillis();

        originalCard.state = CardEntity.CardState.REVIEW;
        originalCard.step = null;
        originalCard.stability = 2.5;
        originalCard.difficulty = 4.0;
        originalCard.dueAt = now + 86_400_000L;
        originalCard.lastReviewAt = now;
        originalCard.reps = 1;
        originalCard.scheduledDays = 1L;

        ReviewLogEntity reviewLog = new ReviewLogEntity(
                originalCard.cardID,
                ReviewLogEntity.Rating.GOOD,
                CardEntity.CardState.NEW,
                now,
                0L,
                1L,
                1_500L
        );

        reviewDao.saveReview(originalCard, reviewLog);

        CardEntity savedCard = cardDao.getCardById(originalCard.cardID);
        List<ReviewLogEntity> logs =
                reviewDao.getLogsForCard(originalCard.cardID);

        assertNotNull(savedCard);
        assertEquals(CardEntity.CardState.REVIEW, savedCard.state);
        assertEquals(2.5, savedCard.stability, 0.0);
        assertEquals(1, savedCard.reps);

        assertEquals(1, logs.size());
        assertEquals(originalCard.cardID, logs.get(0).cardID);
        assertEquals(ReviewLogEntity.Rating.GOOD, logs.get(0).rating);
        assertEquals(CardEntity.CardState.NEW, logs.get(0).state);
        assertEquals(1_500L, logs.get(0).timeRequiredMs);
    }

    // CardとReviewLogのIDが異なる場合、更新・履歴追加のどちらも行わないことを確認する
    @Test
    public void mismatchedCardIdsDoNotChangeCardOrAddLog() {
        CardEntity originalCard = insertNewCard();
        originalCard.state = CardEntity.CardState.REVIEW;
        originalCard.step = null;

        ReviewLogEntity mismatchedLog = new ReviewLogEntity(
                originalCard.cardID + 1L,
                ReviewLogEntity.Rating.GOOD,
                CardEntity.CardState.NEW,
                System.currentTimeMillis(),
                0L,
                1L,
                1_000L
        );

        boolean rejected = false;
        try {
            reviewDao.saveReview(originalCard, mismatchedLog);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }

        assertTrue("異なるcardIDは拒否される必要があります", rejected);
        CardEntity unchangedCard = cardDao.getCardById(originalCard.cardID);
        assertNotNull(unchangedCard);

        assertEquals(
                CardEntity.CardState.NEW,
                unchangedCard.state
        );
        assertTrue(reviewDao.getLogsForCard(originalCard.cardID).isEmpty());
    }

    // 履歴の挿入に失敗した場合、先に行ったカード更新も取り消されることを確認する
    @Test
    public void failedReviewLogInsertRollsBackCardUpdate() {
        CardEntity originalCard = insertNewCard();
        originalCard.state = CardEntity.CardState.REVIEW;
        originalCard.step = null;
        originalCard.stability = 3.0;

        ReviewLogEntity invalidLog = new ReviewLogEntity(
                originalCard.cardID,
                ReviewLogEntity.Rating.GOOD,
                CardEntity.CardState.NEW,
                System.currentTimeMillis(),
                0L,
                1L,
                1_000L
        );
        invalidLog.rating = null;

        boolean insertFailed = false;
        try {
            reviewDao.saveReview(originalCard, invalidLog);
        } catch (RuntimeException expected) {
            insertFailed = true;
        }

        assertTrue("無効なReviewLogは保存に失敗する必要があります", insertFailed);
        CardEntity cardAfterFailure =
                cardDao.getCardById(originalCard.cardID);
        assertNotNull(cardAfterFailure);

        assertEquals(CardEntity.CardState.NEW, cardAfterFailure.state);
        assertNull(cardAfterFailure.stability);
        assertNull(cardAfterFailure.difficulty);
        assertTrue(reviewDao.getLogsForCard(originalCard.cardID).isEmpty());
    }

    // テスト用の記事と初期状態のカードを作り、保存後のカードを返す
    private CardEntity insertNewCard() {
        long articleId = articleDao.insertArticle(new ArticleEntity(
                "user-1",
                "復習テスト記事",
                "https://example.com/review",
                null,
                null,
                System.currentTimeMillis()
        ));

        long now = System.currentTimeMillis();
        CardEntity newCard = new CardEntity(
                articleId,
                CardEntity.CardState.NEW,
                0,
                null,
                null,
                now,
                now,
                0,
                0,
                0L,
                0L
        );

        long cardId = cardDao.insertCard(newCard);
        return cardDao.getCardById(cardId);
    }

    @Test
    public void saveReviewThrowsWhenCardDoesNotExist() {
        CardEntity card = insertNewCard();
        long originalCardId = card.cardID;
        card.cardID = -1L;

        ReviewLogEntity log = new ReviewLogEntity(
                card.cardID,
                ReviewLogEntity.Rating.GOOD,
                CardEntity.CardState.NEW,
                System.currentTimeMillis(),
                0L,
                0L,
                0L
        );

        assertThrows(IllegalStateException.class, () -> reviewDao.saveReview(card, log));

        assertTrue(reviewDao.getLogsForCard(card.cardID).isEmpty());
        assertTrue(reviewDao.getLogsForCard(originalCardId).isEmpty());
    }
}
