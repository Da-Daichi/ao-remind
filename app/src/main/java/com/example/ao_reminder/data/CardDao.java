package com.example.ao_reminder.data;

import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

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
}
