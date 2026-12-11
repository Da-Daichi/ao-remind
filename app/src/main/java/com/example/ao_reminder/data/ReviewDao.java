package com.example.ao_reminder.data;

import androidx.annotation.NonNull;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;
import java.util.List;

/** 復習時のカード更新と履歴の読み書きを定義するDAO */
@Dao
public abstract class ReviewDao {
    // 主キーが一致するカードを更新し、更新した行数を返す
    @Update
    public abstract int updateCard(CardEntity card);

    // 復習履歴を1件追加し、自動採番された履歴IDを返す
    @Insert
    public abstract long insertReviewLog(ReviewLogEntity reviewLog);

    // カード更新と復習履歴の追加を1つのトランザクションで行う。どちらかで例外が発生すると、両方の変更が取り消される
    @Transaction
    public void saveReview(@NonNull CardEntity card, @NonNull ReviewLogEntity reviewLog)
    {
         if (card.cardID != reviewLog.cardID)
         {
             throw new IllegalArgumentException(
                     "CardとReviewLogのcardIDが一致しません"
             );
         }

         int updatedRows = updateCard(card);
         if (updatedRows != 1)
        {
            throw new IllegalStateException(
                    "Cardを1件更新できませんでした。更新件数： " + updatedRows
            );
        }

        insertReviewLog(reviewLog);
    }

    // 指定カードの復習履歴を復習日時の新しい順に取得する
    @Query(
            "SELECT * FROM review_logs " +
            "WHERE card_id = :cardId " +
            "ORDER BY reviewed_at DESC "
    )
    public abstract List<ReviewLogEntity> getLogsForCard(long cardId);
}
