package com.example.ao_reminder;

import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

public class ArticleSummaryService {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final GeminiApiClient geminiApiClient;
    private final ArticleBodyExtractor articleBodyExtractor =
            new ArticleBodyExtractor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private final AtomicBoolean isShutdown =
            new AtomicBoolean(false);

    public ArticleSummaryService(String apiKey) {
        geminiApiClient = new GeminiApiClient(apiKey);
    }

    public interface SummaryCallback {
        void onSuccess(String summary);

        void onError(String error);
    }

    // URLを受け取り、記事を要約する

    private void submitSummary(SummaryTask task, SummaryCallback callback) {

        if (callback == null) {
            throw new IllegalArgumentException(
                    "コールバックが指定されていません。"
            );
        }

        if (isShutdown.get()) {
            postError(
                    callback,
                    "サービスはすでに終了しています。"
            );
            return;
        }

        try {
            executor.execute(() -> {

                try {
                    String summary = task.run();
                    mainHandler.post(() -> callback.onSuccess(summary));

                } catch (IllegalArgumentException e) {

                    postError(callback, e.getMessage());

                } catch (GeminiApiClient.UrlFetchException e) {

                    postError(callback, e.getMessage());

                } catch (GeminiApiClient.GeminiApiException e) {

                    postError(callback, e.getMessage());

                } catch (GeminiApiClient.ResponseFormatException e) {

                    postError(callback, e.getMessage());

                } catch (IOException e) {

                    postError(
                            callback,
                            "通信エラーが発生しました: " + e.getMessage()
                    );
                }
            });

        } catch (RejectedExecutionException e) {

            postError(
                    callback,
                    "要約処理を開始できませんでした。"
            );
        }
    }

    // エラーコールバックをメインスレッドで実行する
    private void postError(
            SummaryCallback callback,
            String message
    ) {
        mainHandler.post(() ->
                callback.onError(
                        message != null
                                ? message
                                : "予期しないエラーが発生しました。"
                )
        );
    }

    // URL形式を確認する
    private static String validateUrl(String url) {

        if (url == null || url.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "記事URLを入力してください。"
            );
        }

        String trimmedUrl = url.trim();

        try {
            URI uri = new URI(trimmedUrl);

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getHost().trim().isEmpty()
                    || uri.getRawUserInfo() != null) {

                throw new IllegalArgumentException(
                        "HTTPS形式の有効なURLを入力してください。"
                );
            }

            return trimmedUrl;

        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(
                    "URLの形式が正しくありません。",
                    e
            );
        }
    }

    // 非同期処理を終了する
    public void shutdown() {

        if (isShutdown.compareAndSet(false, true)) {
            executor.shutdown();
        }
    }
    @FunctionalInterface
    private interface SummaryTask {
        String run() throws IOException;
    }

    public void summarize(String url, SummaryCallback callback) {
        submitSummary(
                () -> geminiApiClient.summarize(validateUrl(url)),
                callback
        );
    }

    public void summarizeWithFallback(String url, SummaryCallback callback) {
        submitSummary(() -> {
            String validatedUrl = validateUrl(url);
            String text = fetchArticleText(validatedUrl);
            if (text != null) {
                return geminiApiClient.summarizeText(text);
            }

            return geminiApiClient.summarize(validatedUrl);
        }, callback);
    }

    private String fetchArticleText(String url) {
        try {
            return articleBodyExtractor.fetchSummarizableText(url);
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }
}
