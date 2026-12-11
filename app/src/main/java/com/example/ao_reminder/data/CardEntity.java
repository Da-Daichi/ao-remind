package com.example.ao_reminder.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 記事に対応するFSRSカードの現在状態を保存する
 */
@Entity(
        tableName = "cards",
        foreignKeys = {
                @ForeignKey(
                        entity = ArticleEntity.class,
                        parentColumns = {"article_id"},
                        childColumns = {"article_id"},
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index(value = {"article_id"},unique = true)
        }
)


public class CardEntity {

    // カードを一意に識別する主キー
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "card_id")
    public long cardID;

    // このカードの元になった記事のID。参照先の記事が削除されるとカードも削除される
    @ColumnInfo(name = "article_id")
    public long articleID;

    // FSRSにおけるカードの学習段階
    public enum CardState{
        NEW, LEARNING, REVIEW, RELEARNING
    }

    @NonNull
    @ColumnInfo(name = "state")
    public CardState state;

    // 記憶の安定性を表すFSRSの値
    @ColumnInfo(name = "stability")
    public double stability;

    // カードの難しさを表すFSRSの値
    @ColumnInfo(name = "difficulty")
    public double difficulty;

    // 次回復習する予定日時（Unix epochのミリ秒）
    @ColumnInfo(name = "due_at")
    public long dueAt;

    // 前回復習した日時（Unix epochのミリ秒）
    @ColumnInfo(name = "last_review_at")
    public long lastReviewAt;

    @ColumnInfo(name = "reps")
    public int reps;

    @ColumnInfo(name = "lapses")
    public int lapses;

    // 前回の復習から経過した日数
    @ColumnInfo(name = "elapsed_days")
    public long elapsedDays;

    // 前回の復習時に予定されていた間隔の日数
    @ColumnInfo(name = "scheduled_days")
    public long scheduledDays;



    public CardEntity(long articleID, @NonNull CardState state, double stability, double difficulty, long dueAt, long lastReviewAt, int reps, int lapses, long elapsedDays, long scheduledDays) {
        this.articleID = articleID;
        this.state = state;
        this.stability = stability;
        this.difficulty = difficulty;
        this.dueAt = dueAt;
        this.lastReviewAt = lastReviewAt;
        this.reps = reps;
        this.lapses = lapses;
        this.elapsedDays = elapsedDays;
        this.scheduledDays = scheduledDays;
    }

}
