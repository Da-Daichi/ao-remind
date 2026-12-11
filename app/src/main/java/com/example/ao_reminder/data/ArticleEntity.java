package com.example.ao_reminder.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ColumnInfo;
import androidx.room.PrimaryKey;

/**記事の情報を保存するEntity**/
@Entity(tableName = "articles")
public class ArticleEntity {
    // 記事を一意に識別する主キー。Roomが値を自動採番する
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "article_id")
    public long articleID;

    // この記事を所有するユーザーのID
    @NonNull
    @ColumnInfo(name = "uid")
    public String uid;

    @NonNull
    @ColumnInfo(name = "title")
    public String title;

    @NonNull
    @ColumnInfo(name = "url")
    public String url;

    // 記事を登録した日時（Unix epochのミリ秒で保存）。
    @ColumnInfo(name = "created_at")
    public long createdAt;

    // 最後に閲覧した日時（Unix epochのミリ秒）。未閲覧ならnull
    @Nullable
    @ColumnInfo(name = "last_viewed_at")
    public Long lastViewedAt;

    // AI要約。まだ要約がない記事ではnull
    @Nullable
    @ColumnInfo(name = "ai_summary")
    public String aiSummary;



    public ArticleEntity(@NonNull String uid, @NonNull String title, @NonNull String url, @Nullable String aiSummary, @Nullable Long lastViewedAt, long createdAt) {
        this.uid = uid;
        this.title = title;
        this.url = url;
        this.aiSummary = aiSummary;
        this.lastViewedAt = lastViewedAt;
        this.createdAt = createdAt;
    }
}