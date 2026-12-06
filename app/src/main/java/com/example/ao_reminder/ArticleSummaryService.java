package com.example.ao_reminder;

import java.net.URI;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ArticleSummaryService {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final GeminiApiClient geminiApiClient;

    public ArticleSummaryService() {
        geminiApiClient = new GeminiApiClient();
    }

    public interface SummaryCallback {
        void onSuccess(String summary);
        void onError(String error);
    }

    // URLを受け取り、記事を要約する
    public void summarize(String url, SummaryCallback callback) {

        executor.execute(() -> {
            try {
                if (!isValidUrl(url)) {
                    throw new Exception(
                            "正しいHTTPS形式のURLを入力してください。"
                    );
                }

                String summary =
                        geminiApiClient.summarize(url);

                callback.onSuccess(summary);

            } catch (Exception e) {

                callback.onError(
                        e.getMessage() != null
                                ? e.getMessage()
                                : "要約処理中にエラーが発生しました。"
                );
            }
        });
    }

    // URLの形式を確認
    private boolean isValidUrl(String url) {
        try {
            URI uri = URI.create(url);

            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getHost().contains(".");

        } catch (Exception e) {
            return false;
        }
    }

    public void shutdown() {
        executor.shutdown();
    }
}
