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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** 記事の追加、取得、要約更新、最終閲覧日時更新を確認するテストです。 */
@RunWith(AndroidJUnit4.class)
public class ArticleDaoTest {
    private AppDatabase database;
    private ArticleDao articleDao;

    // 各テスト専用の一時DBを作り、他のテストとデータを共有しないようにする
    @Before
    public void createDatabase() {
        Context context =
                InstrumentationRegistry.getInstrumentation().getTargetContext();

        database = Room.inMemoryDatabaseBuilder(
                context,
                AppDatabase.class
        ).allowMainThreadQueries().build();

        articleDao = database.articleDao();
    }

    // テスト終了後にDBを閉じる
    @After
    public void closeDatabase() {
        if (database != null) {
            database.close();
        }
    }

    // 記事を保存して読み戻し、更新対象ユーザーも含めて正しく処理されることを確認する。
    @Test
    public void articleCanBeInsertedReadAndUpdated() {
        ArticleEntity article = new ArticleEntity(
                "user-1",
                "Room入門",
                "https://example.com/room",
                null,
                null,
                1_000L
        );

        long insertedId = articleDao.insertArticle(article);

        assertTrue(insertedId > 0);

        List<ArticleEntity> userArticles =
                articleDao.getArticlesForUser("user-1");

        assertEquals(1, userArticles.size());

        ArticleEntity savedArticle = userArticles.get(0);
        assertEquals(insertedId, savedArticle.articleID);
        assertEquals("Room入門", savedArticle.title);
        assertEquals(1_000L, savedArticle.createdAt);
        assertNull(savedArticle.aiSummary);
        assertNull(savedArticle.lastViewedAt);

        assertTrue(articleDao.getArticlesForUser("user-2").isEmpty());

        int summaryUpdatedRows = articleDao.updateAiSummary(
                savedArticle.articleID,
                "user-1",
                "Roomの説明"
        );
        int viewedAtUpdatedRows = articleDao.updateLastViewedAt(
                savedArticle.articleID,
                "user-1",
                2_000L
        );

        assertEquals(1, summaryUpdatedRows);
        assertEquals(1, viewedAtUpdatedRows);

        int wrongUserUpdatedRows = articleDao.updateAiSummary(
                savedArticle.articleID,
                "user-2",
                "別ユーザーの要約"
        );
        assertEquals(0, wrongUserUpdatedRows);

        ArticleEntity updatedArticle =
                articleDao.getArticlesForUser("user-1").get(0);

        assertEquals("Roomの説明", updatedArticle.aiSummary);
        assertEquals(Long.valueOf(2_000L), updatedArticle.lastViewedAt);
    }
}
