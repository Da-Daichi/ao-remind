package com.example.ao_reminder.data;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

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

/** カードの保存・読み戻しと、外部キーおよび一意制約を確認するテスト */
@RunWith(AndroidJUnit4.class)
public class CardDaoTest {
    private AppDatabase database;
    private ArticleDao articleDao;
    private CardDao cardDao;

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
    }

    @After
    public void closeDatabase() {
        if (database != null) {
            database.close();
        }
    }

    // 保存したカードのID、記事ID、FSRS状態を読み戻せることを確認する
    @Test
    public void cardCanBeInsertedAndReadBack() {
        long articleId = insertArticle();
        CardEntity card = createNewCard(articleId);

        long cardId = cardDao.insertCard(card);

        CardEntity savedCard = cardDao.getCardById(cardId);
        assertNotNull(savedCard);

        assertEquals(Integer.valueOf(0), savedCard.step);

        assertEquals(cardId, savedCard.cardID);
        assertEquals(articleId, savedCard.articleID);
        assertEquals(CardEntity.CardState.NEW, savedCard.state);
        assertNull(savedCard.stability);
        assertNull(savedCard.difficulty);
        assertEquals(0, savedCard.reps);
        assertEquals(0, savedCard.lapses);

    }

    // 存在しない記事IDを参照するカードは外部キー制約で拒否されることを確認する
    @Test(expected = SQLiteConstraintException.class)
    public void cardCannotReferenceMissingArticle() {
        cardDao.insertCard(createNewCard(999L));
    }

    // article_idの一意制約により、1記事に2件目のカードを作れないことを確認する
    @Test(expected = SQLiteConstraintException.class)
    public void articleCannotHaveMoreThanOneCard() {
        long articleId = insertArticle();

        cardDao.insertCard(createNewCard(articleId));
        cardDao.insertCard(createNewCard(articleId));
    }

    // 指定ユーザーの due_at > 0 のカードだけを due_at 昇順で取得できることを確認する
    @Test
    public void getScheduledNotificationsForUserReturnsOnlyTargetUsersDueCardsInOrder() {
        long now = System.currentTimeMillis();
        long laterArticleId = insertArticleForUser("user-1", "あとの復習記事");
        long earlierArticleId = insertArticleForUser("user-1", "さきの復習記事");
        long noDueArticleId = insertArticleForUser("user-1", "予定なし記事");
        long otherUserArticleId = insertArticleForUser("user-2", "別ユーザーの記事");

        long laterCardId = cardDao.insertCard(createCardWithDue(laterArticleId, now + 20_000L));
        long earlierCardId = cardDao.insertCard(createCardWithDue(earlierArticleId, now + 10_000L));
        cardDao.insertCard(createCardWithDue(noDueArticleId, 0L));
        cardDao.insertCard(createCardWithDue(otherUserArticleId, now + 5_000L));

        List<CardDao.CardNotificationInfo> results =
                cardDao.getScheduledNotificationsForUser("user-1");

        assertEquals(2, results.size());
        assertEquals(earlierCardId, results.get(0).cardId);
        assertEquals(now + 10_000L, results.get(0).dueAt);
        assertEquals("さきの復習記事", results.get(0).articleTitle);
        assertEquals(laterCardId, results.get(1).cardId);
        assertEquals(now + 20_000L, results.get(1).dueAt);
        assertEquals("あとの復習記事", results.get(1).articleTitle);
    }

    private long insertArticle() {
        return insertArticleForUser("user-1", "テスト記事");
    }

    private long insertArticleForUser(String uid, String title) {
        return articleDao.insertArticle(new ArticleEntity(
                uid,
                title,
                "https://example.com/article",
                null,
                null,
                System.currentTimeMillis()
        ));
    }

    private CardEntity createCardWithDue(long articleId, long dueAt) {
        return new CardEntity(
                articleId,
                CardEntity.CardState.REVIEW,
                null,
                2.0,
                5.0,
                dueAt,
                System.currentTimeMillis(),
                1,
                0,
                1L,
                1L
        );
    }

    private CardEntity createNewCard(long articleId) {
        long now = System.currentTimeMillis();
        return new CardEntity(
                articleId,
                CardEntity.CardState.NEW ,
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
    }
}
