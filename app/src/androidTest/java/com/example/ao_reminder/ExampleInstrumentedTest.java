package com.example.ao_reminder;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.os.Bundle;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void testArticleSummaryWithGemini() throws InterruptedException {

        // テスト実行時に渡されたAPIキーと記事URLを取得する
        Bundle arguments =
                InstrumentationRegistry.getArguments();

        String apiKey = arguments.getString("geminiApiKey");
        String articleUrl = arguments.getString("articleUrl");

        assertNotNull("Gemini APIキーが指定されていません。", apiKey);
        assertFalse("Gemini APIキーが空です。", apiKey.trim().isEmpty());

        assertNotNull("記事URLが指定されていません。", articleUrl);
        assertFalse("記事URLが空です。", articleUrl.trim().isEmpty());

        ArticleSummaryService service =
                new ArticleSummaryService(apiKey);

        CountDownLatch latch = new CountDownLatch(1);

        AtomicReference<String> summary =
                new AtomicReference<>();

        AtomicReference<String> error =
                new AtomicReference<>();

        try {
            service.summarize(articleUrl, new ArticleSummaryService.SummaryCallback() {

                @Override
                public void onSuccess(String result) {
                    summary.set(result);
                    latch.countDown();
                }

                @Override
                public void onError(String message) {
                    error.set(message);
                    latch.countDown();
                }
            });

            // 最大720秒待機する
            boolean completed = latch.await(720, TimeUnit.SECONDS);

            assertTrue(
                    "要約処理がタイムアウトしました。",
                    completed
            );

            assertTrue(
                    "Gemini APIで要約に失敗しました: " + error.get(),
                    error.get() == null
            );

            assertNotNull("要約結果がnullです。", summary.get());

            assertFalse(
                    "要約結果が空です。",
                    summary.get().trim().isEmpty()
            );

        } finally {
            service.shutdown();
        }
    }
}
