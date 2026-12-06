package com.example.ao_reminder;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void testArticleSummary() throws InterruptedException {

        ArticleSummaryService service = new ArticleSummaryService();

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> result = new AtomicReference<>();
        AtomicReference<String> error = new AtomicReference<>();

        String url =
                "https://en.wikipedia.org/wiki/Artificial_intelligence";

        service.summarize(url, new ArticleSummaryService.SummaryCallback() {

            @Override
            public void onSuccess(String summary) {
                result.set(summary);
                latch.countDown();
            }

            @Override
            public void onError(String message) {
                error.set(message);
                latch.countDown();
            }
        });

        try {
            // API通信の最大待機時間150秒より長く設定
            boolean completed = latch.await(180, TimeUnit.SECONDS);

            assertTrue("要約処理がタイムアウトしました。", completed);
            assertNull("APIエラー: " + error.get(), error.get());
            assertNotNull("要約結果がありません。", result.get());
            assertFalse(result.get().trim().isEmpty());

            System.out.println("要約結果:\n" + result.get());

        } finally {
            service.shutdown();
        }
    }
}
