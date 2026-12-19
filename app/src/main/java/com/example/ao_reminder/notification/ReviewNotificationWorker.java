package com.example.ao_reminder.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.ao_reminder.MainActivity;
import com.example.ao_reminder.ReviewActivity;

/**
 * WorkManager によってバックグラウンドで起動され、復習通知を作成して表示する Worker
 * 予約時に NotificationScheduler から渡された入力データを扱う
 */
public class ReviewNotificationWorker extends Worker {
    /** WorkManager の入力データからカード ID を取り出すためのキー　*/
    static final String KEY_CARD_ID = "card_id";
    /** WorkManager の入力データから記事タイトルを取り出すためのキー */
    static final String KEY_ARTICLE_TITLE = "article_title";
    /** 記事タイトルが未設定・空白のみのときに表示する代替本文 */
    static final String DEFAULT_ARTICLE_TITLE = "タイトルの入力忘れ";

    /** Android の通知チャンネルを識別する ID。Builder とチャンネル登録で共通して使う */
    private static final String CHANNEL_ID = "review_reminders";

    /**
     * WorkManager が Worker を生成するときに呼び出すコンストラクタ。
     *
     * @param context Worker が利用する Android コンテキスト
     * @param parameters WorkManager が渡す実行設定と入力データへのアクセス情報
     */
    public ReviewNotificationWorker(
            Context context,
            WorkerParameters parameters
    ){
        super(context,parameters);
    }

    /**
     * WorkManager がこの仕事を実行するときに呼び出す処理
     * 入力値と通知権限を確認し、通知を投稿した結果を WorkManager に返す
     *
     * @return 仕事の成功または失敗を表す WorkManager の結果
     */
    @NonNull
    @Override
    public Result doWork() {
        // 予約時に渡されたカード ID。入力がなければ不正値として -1 を扱う
        long cardId = getInputData().getLong(KEY_CARD_ID, -1L);
        // 通知本文に表示する記事タイトル。未設定や空白のみの場合は代替文言を使う
        String rawArticleTitle = getInputData().getString(KEY_ARTICLE_TITLE);
        String articleTitle =
                (rawArticleTitle == null || rawArticleTitle.trim().isEmpty())
                        ? DEFAULT_ARTICLE_TITLE
                        : rawArticleTitle.trim();
        // 正の ID がない場合は通知対象を特定できないため、この仕事を失敗として終了する
        if (cardId <= 0) {
            return Result.failure();
        }

        // Activity の寿命に依存しない、アプリ全体で使う Context を取得する
        Context context = getApplicationContext();
        // Android 8.0 以降で通知を投稿できるよう、チャンネルを登録する
        createNotificationChannel(context);

        // Android 13 以降では通知権限が必要なため、許可されていなければ投稿せず終了する
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {
            return Result.success();
        }

        // 通知タップ時に記事一覧→復習画面のスタックで復習画面を開く PendingIntent を作る
        PendingIntent contentIntent = createReviewPendingIntent(context, cardId);

        // 通知の小アイコン、タイトル、本文、優先度、タップ遷移、タップ後の自動消去を設定する Builder
        NotificationCompat.Builder notification =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_popup_reminder)
                        .setContentTitle("次の記事を復習しましょう！")
                        .setContentText(articleTitle)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setDefaults(NotificationCompat.DEFAULT_ALL)
                        .setOnlyAlertOnce(true)
                        .setContentIntent(contentIntent)
                        .setAutoCancel(true);

        // Builder の設定を Notification に完成させ、カードごとの識別子で Android に投稿する
        NotificationManagerCompat.from(context)
                .notify("review-" + cardId, 0, notification.build());


        return Result.success();
    }

    /**
     * 通知タップ時に復習画面を開き、戻る操作で一覧画面へ戻れる PendingIntent を生成する
     */
    private static PendingIntent createReviewPendingIntent(Context context, long cardId) {
        Intent mainIntent = new Intent(context, MainActivity.class);
        Intent reviewIntent = new Intent(context, ReviewActivity.class);
        return TaskStackBuilder.create(context)
                .addNextIntent(mainIntent)
                .addNextIntent(reviewIntent)
                .getPendingIntent(
                        Long.hashCode(cardId),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
    }

    /**
     * Android 8.0 以降で必要な復習通知チャンネルを作成・登録する
     */
    private static void createNotificationChannel(Context context) {
        // 通知チャンネル API は Android 8.0（API 26）以降で利用できる
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        // 設定アプリに表示する名前と、ヘッドアップ表示用の重要度（HIGH）を持つチャンネル情報を作成
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "復習のリマインド",
                NotificationManager.IMPORTANCE_HIGH
        );

        // Android の通知チャンネルを登録するシステムサービスを取得する
        NotificationManager manager =
                context.getSystemService(NotificationManager.class);

        // サービスを取得できた場合に、作成したチャンネル情報を Android に登録する
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }
}


