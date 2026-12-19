package com.example.ao_reminder.notification;

import android.app.Notification;
import android.content.Context;
import android.service.notification.StatusBarNotification;

import androidx.core.app.NotificationManagerCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.GrantPermissionRule;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.example.ao_reminder.data.CardDao;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** NotificationScheduler が WorkManager に予約を登録・置換・キャンセルする動作を確認する */
@RunWith(AndroidJUnit4.class)
public class NotificationSchedulerTest {
    @org.junit.Rule
    public GrantPermissionRule notificationPermissionRule =
            GrantPermissionRule.grant(android.Manifest.permission.POST_NOTIFICATIONS);

    private Context context;
    private WorkManager workManager;
    private long cardId;
    private String workName;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation()
                .getTargetContext()
                .getApplicationContext();
        workManager = WorkManager.getInstance(context);
        cardId = System.currentTimeMillis();
        workName = "review-notification-" + cardId;
    }

    @After
    public void cleanUp() throws Exception {
        if (workManager != null) {
            workManager.cancelUniqueWork(workName)
                    .getResult()
                    .get(10, TimeUnit.SECONDS);
            NotificationManagerCompat.from(context)
                    .cancel("review-" + cardId, 0);
        }
    }

    @Test
    public void scheduleEnqueuesOneTimeWorkForTheCard() throws Exception {
        String title = "予約テスト記事";
        long dueAtMillis = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24);

        NotificationScheduler.schedule(context, cardId, dueAtMillis, title);

        List<WorkInfo> workInfos = workManager
                .getWorkInfosForUniqueWork(workName)
                .get(10, TimeUnit.SECONDS);

        WorkInfo enqueuedWork = findEnqueuedWork(workInfos);
        assertEquals(WorkInfo.State.ENQUEUED, enqueuedWork.getState());
        assertTrue(enqueuedWork.getTags()
                .contains(ReviewNotificationWorker.class.getName()));
    }

    @Test
    public void scheduleIgnoresInvalidCardIdAndDueAt() throws Exception {
        long validDueAt = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24);

        NotificationScheduler.schedule(context, 0L, validDueAt, "不正ID");
        NotificationScheduler.schedule(context, -1L, validDueAt, "負のID");
        NotificationScheduler.schedule(context, cardId, 0L, "予定時刻0");
        NotificationScheduler.schedule(context, cardId, -100L, "負の予定時刻");

        assertEquals(0, countEnqueued(workManager
                .getWorkInfosForUniqueWork("review-notification-0")
                .get(10, TimeUnit.SECONDS)));
        assertEquals(0, countEnqueued(workManager
                .getWorkInfosForUniqueWork("review-notification--1")
                .get(10, TimeUnit.SECONDS)));
        assertEquals(0, countEnqueued(workManager
                .getWorkInfosForUniqueWork(workName)
                .get(10, TimeUnit.SECONDS)));
    }

    @Test
    public void schedulingSameCardReplacesThePreviousWork() throws Exception {
        long firstDueAt = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24);
        long updatedDueAt = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(48);

        NotificationScheduler.schedule(context, cardId, firstDueAt, "古いタイトル");
        WorkInfo firstWork = findEnqueuedWork(workManager
                .getWorkInfosForUniqueWork(workName)
                .get(10, TimeUnit.SECONDS));

        NotificationScheduler.schedule(context, cardId, updatedDueAt, "新しいタイトル");

        List<WorkInfo> workInfos = workManager
                .getWorkInfosForUniqueWork(workName)
                .get(10, TimeUnit.SECONDS);
        WorkInfo currentWork = findEnqueuedWork(workInfos);

        assertNotEquals(firstWork.getId(), currentWork.getId());
        assertEquals(1, countEnqueued(workInfos));
        assertTrue(currentWork.getTags()
                .contains(ReviewNotificationWorker.class.getName()));
    }

    @Test
    public void cancelRemovesTheCardWorkFromTheEnqueuedState() throws Exception {
        long dueAtMillis = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24);
        NotificationScheduler.schedule(context, cardId, dueAtMillis, "キャンセルテスト記事");

        findEnqueuedWork(workManager
                .getWorkInfosForUniqueWork(workName)
                .get(10, TimeUnit.SECONDS));

        NotificationScheduler.cancel(context, cardId);

        List<WorkInfo> workInfos = workManager
                .getWorkInfosForUniqueWork(workName)
                .get(10, TimeUnit.SECONDS);

        for (WorkInfo workInfo : workInfos) {
            assertFalse(workInfo.getState() == WorkInfo.State.ENQUEUED
                    || workInfo.getState() == WorkInfo.State.RUNNING);
        }
    }

    @Test
    public void pastDueScheduleRunsWorkerAndDisplaysArticleTitle() throws Exception {
        String title = "Scheduler と Worker の連携テスト";
        long pastDueAtMillis = System.currentTimeMillis() - TimeUnit.MINUTES.toMillis(1);

        NotificationScheduler.schedule(context, cardId, pastDueAtMillis, title);

        long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(10);
        WorkInfo completedWork = null;
        while (System.currentTimeMillis() < deadline) {
            List<WorkInfo> workInfos = workManager
                    .getWorkInfosForUniqueWork(workName)
                    .get(2, TimeUnit.SECONDS);
            for (WorkInfo workInfo : workInfos) {
                if (workInfo.getState() == WorkInfo.State.SUCCEEDED) {
                    completedWork = workInfo;
                    break;
                }
            }
            if (completedWork != null) {
                break;
            }
            Thread.sleep(50);
        }

        assertNotNull("予約した Worker が正常終了していません", completedWork);
        StatusBarNotification postedNotification =
                findPostedNotification(cardId);
        assertNotNull("予定時刻を過ぎたカードの通知が投稿されていません", postedNotification);
        assertEquals(
                title,
                postedNotification.getNotification().extras
                        .getCharSequence(Notification.EXTRA_TEXT)
        );
    }

    @Test
    public void resyncAllEnqueuesValidCardsAndIgnoresInvalidEntries() throws Exception {
        long secondCardId = cardId + 1L;
        long pastCardId = cardId + 3L;
        String secondWorkName = "review-notification-" + secondCardId;
        String pastWorkName = "review-notification-" + pastCardId;
        long futureDue1 = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24);
        long futureDue2 = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(48);
        long pastDue = System.currentTimeMillis() - TimeUnit.MINUTES.toMillis(1);

        try {
            NotificationScheduler.resyncAll(
                    null,
                    Collections.singletonList(
                            new CardDao.CardNotificationInfo(cardId, futureDue1, "nullコンテキスト")
                    )
            );
            NotificationScheduler.resyncAll(context, null);
            NotificationScheduler.resyncAll(
                    context,
                    Arrays.asList(
                            new CardDao.CardNotificationInfo(cardId, futureDue1, "再同期記事1"),
                            null,
                            new CardDao.CardNotificationInfo(0L, futureDue1, "不正ID"),
                            new CardDao.CardNotificationInfo(cardId + 2L, 0L, "予定時刻なし"),
                            new CardDao.CardNotificationInfo(pastCardId, pastDue, "期限切れ記事"),
                            new CardDao.CardNotificationInfo(secondCardId, futureDue2, "再同期記事2")
                    )
            );

            WorkInfo firstWork = findEnqueuedWork(workManager
                    .getWorkInfosForUniqueWork(workName)
                    .get(10, TimeUnit.SECONDS));
            WorkInfo secondWork = findEnqueuedWork(workManager
                    .getWorkInfosForUniqueWork(secondWorkName)
                    .get(10, TimeUnit.SECONDS));
            List<WorkInfo> pastWorkInfos = workManager
                    .getWorkInfosForUniqueWork(pastWorkName)
                    .get(10, TimeUnit.SECONDS);

            assertTrue(firstWork.getTags().contains(ReviewNotificationWorker.class.getName()));
            assertTrue(secondWork.getTags().contains(ReviewNotificationWorker.class.getName()));
            assertTrue(pastWorkInfos.isEmpty());
        } finally {
            workManager.cancelUniqueWork(secondWorkName)
                    .getResult()
                    .get(10, TimeUnit.SECONDS);
            workManager.cancelUniqueWork(pastWorkName)
                    .getResult()
                    .get(10, TimeUnit.SECONDS);
            NotificationManagerCompat.from(context)
                    .cancel("review-" + pastCardId, 0);
        }
    }

    private StatusBarNotification findPostedNotification(long notificationCardId) {
        for (StatusBarNotification notification :
                context.getSystemService(android.app.NotificationManager.class)
                        .getActiveNotifications()) {
            if (("review-" + notificationCardId).equals(notification.getTag())
                    && notification.getId() == 0) {
                return notification;
            }
        }
        return null;
    }

    private static WorkInfo findEnqueuedWork(List<WorkInfo> workInfos) {
        for (WorkInfo workInfo : workInfos) {
            if (workInfo.getState() == WorkInfo.State.ENQUEUED) {
                return workInfo;
            }
        }
        throw new AssertionError("ENQUEUED 状態の予約が見つかりません");
    }

    private static int countEnqueued(List<WorkInfo> workInfos) {
        return (int) workInfos.stream()
                .filter(workInfo -> workInfo.getState() == WorkInfo.State.ENQUEUED)
                .count();
    }
}
