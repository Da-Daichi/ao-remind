package com.example.ao_reminder;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void testHttpUrlIsRejected() throws InterruptedException {

        ArticleSummaryService service =
                new ArticleSummaryService("dummy-test-key");

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> errorMessage = new AtomicReference<>();
        AtomicReference<String> successMessage = new AtomicReference<>();

        try {
            service.summarize(
                    "http://example.com",
                    new ArticleSummaryService.SummaryCallback() {

                        @Override
                        public void onSuccess(String summary) {
                            successMessage.set(summary);
                            latch.countDown();
                        }

                        @Override
                        public void onError(String error) {
                            errorMessage.set(error);
                            latch.countDown();
                        }
                    }
            );

            assertTrue(
                    "5秒以内にコールバックが返りませんでした",
                    latch.await(5, TimeUnit.SECONDS)
            );

            assertNull(
                    "不正なURLなのに成功しました",
                    successMessage.get()
            );

            assertNotNull(
                    "エラーメッセージが返されませんでした",
                    errorMessage.get()
            );

        } finally {
            service.shutdown();
        }
    }

    @Test
    public void testInvalidUrlIsRejected() throws InterruptedException {

        ArticleSummaryService service =
                new ArticleSummaryService("dummy-test-key");

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> errorMessage = new AtomicReference<>();
        AtomicReference<String> successMessage = new AtomicReference<>();

        try {
            service.summarize(
                    "invalid-url",
                    new ArticleSummaryService.SummaryCallback() {

                        @Override
                        public void onSuccess(String summary) {
                            successMessage.set(summary);
                            latch.countDown();
                        }

                        @Override
                        public void onError(String error) {
                            errorMessage.set(error);
                            latch.countDown();
                        }
                    }
            );

            assertTrue(
                    "5秒以内にコールバックが返りませんでした",
                    latch.await(5, TimeUnit.SECONDS)
            );

            assertNull(
                    "不正なURLなのに成功しました",
                    successMessage.get()
            );

            assertNotNull(
                    "エラーメッセージが返されませんでした",
                    errorMessage.get()
            );

        } finally {
            service.shutdown();
        }
    }
}
