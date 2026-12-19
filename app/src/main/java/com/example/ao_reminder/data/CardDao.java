package com.example.ao_reminder.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/** カードテーブルへの読み書きを定義するDAO */
@Dao
public abstract class CardDao {
    // カードを1件追加し、自動採番されたカードIDを返す
    @Insert
    public abstract long insertCard(CardEntity card);

    // IDに一致するカードを取得する。該当するカードがなければnullを返す
    @Nullable
    @Query("SELECT * FROM cards WHERE card_id = :cardId")
    public abstract CardEntity getCardById(long cardId);

    @Nullable
    @Query("SELECT * FROM cards WHERE article_id = :articleId")
    public abstract CardEntity getCardByArticleId(long articleId);

    // 指定ユーザーの復習予定があるカードと記事タイトルを取得する（通知再同期用）
    @Query(
            "SELECT c.card_id, c.due_at, a.title " +
            "FROM cards c " +
            "INNER JOIN articles a ON c.article_id = a.article_id " +
            "WHERE a.uid = :uid AND c.due_at > 0 " +
            "ORDER BY c.due_at ASC"
    )
    public abstract List<CardNotificationInfo> getScheduledNotificationsForUser(
            @NonNull String uid
    );

    // 通知再同期に必要な 3 項目だけをまとめるクラス
    public static class CardNotificationInfo {
        @ColumnInfo(name = "card_id")
        public final long cardId;

        @ColumnInfo(name = "due_at")
        public final long dueAt;

        @ColumnInfo(name = "title")
        public final String articleTitle;

        public CardNotificationInfo(
                long cardId,
                long dueAt,
                String articleTitle
        ) {
            this.cardId = cardId;
            this.dueAt = dueAt;
            this.articleTitle = articleTitle;
        }
    }
}
