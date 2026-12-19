package com.example.ao_reminder.notification;

import android.content.Context;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.ao_reminder.data.CardDao;

import java.util.List;
import java.util.concurrent.TimeUnit;


/**
 * 復習予定時刻に合わせて WorkManager の通知処理を予約・キャンセルするクラス
 */
public final class NotificationScheduler {
    /**
     * static メソッドだけを提供するクラスのため、インスタンス化を禁止する
     */
    private NotificationScheduler() {}

    /**
     * 指定カードの復習通知を、復習予定時刻に合わせて一度だけ予約する
     * 同じカードの予約がすでにあれば、新しい予約で置き換える
     *
     * @param context WorkManager を取得するための Android コンテキスト
     * @param cardId 通知対象カードの ID。予約名と Worker の入力データに使う
     * @param dueAtMillis 復習予定時刻を表す Unix epoch ミリ秒
     * @param articleTitle 通知本文として Worker に渡す記事タイトル
     */
    public static void schedule(
     Context context,
     long cardId,
     long dueAtMillis,
     String articleTitle
    ) {
        if (context == null || cardId <= 0 || dueAtMillis <= 0) {
            return;
        }
        enqueue(context, cardId, dueAtMillis, articleTitle, ExistingWorkPolicy.REPLACE);
    }

        /**
         * 指定カードに対して予約済みの通知処理をキャンセルする
         *
         * @param context WorkManager を取得するための Android コンテキスト
         * @param cardId キャンセル対象のカード ID。予約時と同じ名前の生成に使う
         */
        public static void cancel(Context context, long cardId) {
            if (context == null || cardId <= 0) {
                return;
            }
            WorkManager.getInstance(context)
                    .cancelUniqueWork(uniqueWorkName(cardId));
        }

        /**
         * DB から取得した既存カード一覧のうち、まだ予定時刻を過ぎていない通知だけをまとめて再予約する。
         * すでに予定時刻を過ぎたカードは再通知を防ぐためスキップし、既存の未実行予約は KEEP で維持する。
         *
         * @param context WorkManager を取得するための Android コンテキスト
         * @param cards 再同期するカード一覧
         */
        public static void resyncAll(
                Context context,
                List<CardDao.CardNotificationInfo> cards
        ) {
            if (context == null || cards == null) {
                return;
            }
            long nowMillis = System.currentTimeMillis();
            for (CardDao.CardNotificationInfo card : cards) {
                if (card != null && card.cardId > 0 && card.dueAt > nowMillis) {
                    enqueue(
                            context,
                            card.cardId,
                            card.dueAt,
                            card.articleTitle,
                            ExistingWorkPolicy.KEEP
                    );
                }
            }
        }

        private static void enqueue(
                Context context,
                long cardId,
                long dueAtMillis,
                String articleTitle,
                ExistingWorkPolicy policy
        ) {
            // 予定時刻と現在時刻の差を取り、WorkManager に渡す遅延時間（ミリ秒）を求める
            // 予定時刻がすでに過ぎている場合は、負の遅延にならないよう 0 にする
            long delayMillis = Math.max(
                    0L,
                    dueAtMillis - System.currentTimeMillis()
            );

            // Worker が実行時に必要とするカード ID と記事タイトルを入力データにまとめる
            Data input = new Data.Builder()
                    .putLong(ReviewNotificationWorker
                            .KEY_CARD_ID, cardId)
                    .putString(ReviewNotificationWorker
                            .KEY_ARTICLE_TITLE, articleTitle)
                    .build();

            // 指定時間後に一度だけ ReviewNotificationWorker を実行する依頼を作る
            OneTimeWorkRequest request =
                    new OneTimeWorkRequest.Builder(ReviewNotificationWorker.class)
                            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                            .setInputData(input)
                            .build();

            // カードごとに一意な名前で登録する
            WorkManager.getInstance(context).enqueueUniqueWork(
                    uniqueWorkName(cardId),
                    policy,
                    request
            );
        }

        /**
         * カード ID から、そのカード専用の WorkManager 予約名を作る。
         * 予約とキャンセルの両方で同じ名前を使うことで対象を一致させる。
         */
        private static String uniqueWorkName(long cardId){
        // 例: cardId が 42 なら "review-notification-42" を返す
        return "review-notification-" + cardId;
        }


}
