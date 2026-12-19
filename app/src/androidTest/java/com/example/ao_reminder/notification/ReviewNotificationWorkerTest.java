package com.example.ao_reminder.notification;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import android.service.notification.StatusBarNotification;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.rule.GrantPermissionRule;
import androidx.work.Data;
import androidx.work.ListenableWorker.Result;
import androidx.work.testing.TestWorkerBuilder;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.concurrent.Executor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assume.assumeTrue;

/** ReviewNotificationWorker の入力検証、チャンネル登録、通知投稿を確認する */
public class ReviewNotificationWorkerTest {
    @Rule
    public GrantPermissionRule notificationPermissionRule =
            GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS);

    private Context context;
    private long cardId;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        cardId = System.currentTimeMillis();
    }

    @After
    public void removeTestNotification() {
        if (context != null) {
            NotificationManagerCompat.from(context)
                    .cancel("review-" + cardId, 0);
        }
    }

    @Test
    public void missingCardIdReturnsFailure() {
        Data input = new Data.Builder()
                .putString(ReviewNotificationWorker.KEY_ARTICLE_TITLE, "入力検証記事")
                .build();

        ReviewNotificationWorker worker = createWorker(input);

        assertEquals(Result.failure(), worker.doWork());
    }

    @Test
    public void validInputCreatesChannelAndPostsArticleTitle() {
        String title = "通知表示テスト記事";
        Data input = new Data.Builder()
                .putLong(ReviewNotificationWorker.KEY_CARD_ID, cardId)
                .putString(ReviewNotificationWorker.KEY_ARTICLE_TITLE, title)
                .build();

        ReviewNotificationWorker worker = createWorker(input);

        assertEquals(Result.success(), worker.doWork());

        NotificationManager manager = context.getSystemService(NotificationManager.class);
        assertNotNull(manager);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel =
                    manager.getNotificationChannel("review_reminders");
            assertNotNull(channel);
            assertEquals("復習のリマインド", channel.getName());
            assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.getImportance());
        }

        boolean channelEnabled =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                        || manager.getNotificationChannel("review_reminders")
                        .getImportance() != NotificationManager.IMPORTANCE_NONE;
        boolean runtimePermissionGranted =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                        || ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED;
        assumeTrue(
                "通知権限、アプリ通知、またはチャンネルが無効のため投稿確認をスキップ",
                runtimePermissionGranted
                        && NotificationManagerCompat.from(context).areNotificationsEnabled()
                        && channelEnabled
        );

        StatusBarNotification postedNotification =
                findPostedNotification(manager.getActiveNotifications());
        assertNotNull(postedNotification);
        Notification notification = postedNotification.getNotification();
        assertEquals(title, notification.extras.getCharSequence(Notification.EXTRA_TEXT));
        assertNotNull(notification.contentIntent);
    }

    @Test
    public void missingArticleTitleUsesFallbackText() {
        Data input = new Data.Builder()
                .putLong(ReviewNotificationWorker.KEY_CARD_ID, cardId)
                .build();

        ReviewNotificationWorker worker = createWorker(input);

        assertEquals(Result.success(), worker.doWork());
        assertPostedFallbackNotification();
    }

    @Test
    public void blankArticleTitleUsesFallbackText() {
        Data input = new Data.Builder()
                .putLong(ReviewNotificationWorker.KEY_CARD_ID, cardId)
                .putString(ReviewNotificationWorker.KEY_ARTICLE_TITLE, "   ")
                .build();

        ReviewNotificationWorker worker = createWorker(input);

        assertEquals(Result.success(), worker.doWork());
        assertPostedFallbackNotification();
    }

    private void assertPostedFallbackNotification() {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        assertNotNull(manager);

        boolean channelEnabled =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                        || manager.getNotificationChannel("review_reminders")
                        .getImportance() != NotificationManager.IMPORTANCE_NONE;
        boolean runtimePermissionGranted =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                        || ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED;
        assumeTrue(
                "通知権限、アプリ通知、またはチャンネルが無効のため投稿確認をスキップ",
                runtimePermissionGranted
                        && NotificationManagerCompat.from(context).areNotificationsEnabled()
                        && channelEnabled
        );

        StatusBarNotification postedNotification = waitForPostedNotification(manager);
        assertNotNull(postedNotification);
        Notification notification = postedNotification.getNotification();
        assertEquals(
                ReviewNotificationWorker.DEFAULT_ARTICLE_TITLE,
                notification.extras.getCharSequence(Notification.EXTRA_TEXT)
        );
    }

    private StatusBarNotification waitForPostedNotification(NotificationManager manager) {
        long deadline = System.currentTimeMillis() + 2_000L;
        while (System.currentTimeMillis() < deadline) {
            StatusBarNotification postedNotification =
                    findPostedNotification(manager.getActiveNotifications());
            if (postedNotification != null) {
                return postedNotification;
            }
            try {
                Thread.sleep(25L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return findPostedNotification(manager.getActiveNotifications());
    }

    private ReviewNotificationWorker createWorker(Data input) {
        Executor directExecutor = Runnable::run;
        return (ReviewNotificationWorker) TestWorkerBuilder
                .from(context, ReviewNotificationWorker.class, directExecutor)
                .setInputData(input)
                .build();
    }

    private StatusBarNotification findPostedNotification(
            StatusBarNotification[] notifications
    ) {
        for (StatusBarNotification notification : notifications) {
            if (("review-" + cardId).equals(notification.getTag())
                    && notification.getId() == 0) {
                return notification;
            }
        }
        return null;
    }
}
