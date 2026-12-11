package com.example.ao_reminder.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 1回分の復習結果を記録する。カード1件に対して履歴は複数件保存できる
 */
@Entity(tableName = "review_logs",
        foreignKeys= {
        @ForeignKey(
                entity = CardEntity.class,
                parentColumns = {"card_id"},
                childColumns = {"card_id"},
                onDelete = ForeignKey.CASCADE
        )
},
        indices = {
        @Index(value = {"card_id"})

        }

)


public class ReviewLogEntity{
    // ユーザーがどの程度思い出せたかを示す評価
    public enum Rating{
        AGAIN, HARD, GOOD, EASY
    }

    // 履歴を一意に識別する主キー
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "review_log_id")
    public long reviewLogID;

    // この履歴が属するカードのID。カード削除時は履歴も削除される
    @ColumnInfo(name = "card_id")
    public long cardID;

    @NonNull
    @ColumnInfo(name = "rating")
    public Rating rating;

    @NonNull
    @ColumnInfo(name = "state")
    public CardEntity.CardState state;

    // 実際に復習した日時（Unix epochのミリ秒）
    @ColumnInfo(name = "reviewed_at")
    public long reviewedAt;

    // この復習までに経過した日数
    @ColumnInfo(name = "elapsed_days")
    public long elapsedDays;

    // 今回の復習前に予定されていた間隔の日数
    @ColumnInfo(name = "scheduled_days")
    public long scheduledDays;

    // 今回の復習にかかった時間（ミリ秒）
    @ColumnInfo(name = "time_required_ms")
    public long timeRequiredMs;

    public ReviewLogEntity(long cardID, @NonNull Rating rating, @NonNull CardEntity.CardState state, long reviewedAt, long elapsedDays, long scheduledDays, long timeRequiredMs) {
        this.cardID = cardID;
        this.rating = rating;
        this.state = state;
        this.reviewedAt = reviewedAt;
        this.elapsedDays = elapsedDays;
        this.scheduledDays = scheduledDays;
        this.timeRequiredMs = timeRequiredMs;
    }
}