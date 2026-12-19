package com.example.ao_reminder.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/** 記事テーブルへの読み書きを定義するDAO */
@Dao
public abstract class ArticleDao {
    // 記事を1件追加し、自動採番された主キーを返す
    @Insert
    public abstract long insertArticle(@NonNull ArticleEntity article);

    @Query("SELECT * FROM articles ORDER BY created_at DESC, article_id DESC")
    public abstract LiveData<List<ArticleEntity>> observeArticles();

    // 指定ユーザーの記事を登録日時の新しい順に取得する
    @Query("SELECT * FROM articles WHERE uid = :uid ORDER BY created_at DESC")
    public abstract List<ArticleEntity> getArticlesForUser(@NonNull String uid);

    // 指定した記事の要約だけを更新する。uidも条件に含め、所有者を確認する
    @Query("UPDATE articles SET ai_summary = :summary " +
            "WHERE article_id = :articleId AND uid = :uid")
    public abstract int updateAiSummary(
            long articleId,
            @NonNull String uid,
            @Nullable String summary
    );

    // 指定した記事の最終閲覧日時だけを更新する。戻り値は更新行数
    @Query("UPDATE articles SET last_viewed_at = :lastViewedAt " +
            "WHERE article_id = :articleId AND uid = :uid")
    public abstract int updateLastViewedAt(
            long articleId,
            @NonNull String uid,
            long lastViewedAt
    );

    @Query("SELECT EXISTS (SELECT 1 FROM articles WHERE article_id = :articleId)")
    public abstract boolean existsById(long articleId);

    @Nullable
    @Query("SELECT title FROM articles WHERE article_id = :articleId")
    public abstract String getTitleById(long articleId);

    @Nullable
    @Query(
            "SELECT a.* FROM articles AS a " +
                    "LEFT JOIN cards AS c ON c.article_id = a.article_id " +
                    "WHERE c.card_id IS NULL OR c.due_at <= :nowMillis " +
                    "ORDER BY CASE WHEN c.card_id IS NULL THEN 1 ELSE 0 END, " +
                    "c.due_at ASC, a.created_at ASC, a.article_id ASC " +
                    "LIMIT 1"
    )
    public abstract ArticleEntity findNextArticleForReview(long nowMillis);
}
