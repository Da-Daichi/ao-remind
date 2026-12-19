package com.example.ao_reminder;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class ArticleSummaryViewModel extends ViewModel {

    // 記事URL
    private final MutableLiveData<String> articleUrl =
            new MutableLiveData<>("");

    // AI要約結果
    private final MutableLiveData<String> summary =
            new MutableLiveData<>("");

    // 要約処理中かどうか
    private final MutableLiveData<Boolean> isLoading =
            new MutableLiveData<>(false);

    // エラーメッセージ
    private final MutableLiveData<String> errorMessage =
            new MutableLiveData<>();

    // 要約処理サービス
    private final ArticleSummaryService summaryService;

    public ArticleSummaryViewModel(ArticleSummaryService summaryService) {
        if (summaryService == null) {
            throw new IllegalArgumentException(
                    "ArticleSummaryServiceが必要です。"
            );
        }
        this.summaryService = summaryService;
    }

    public LiveData<String> getArticleUrl() {
        return articleUrl;
    }

    public LiveData<String> getSummary() {
        return summary;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    // 入力されたURLを保持する
    public void changeArticleUrl(String url) {
        articleUrl.setValue(url);
    }

    public void summarizeArticle() {
        if (Boolean.TRUE.equals(isLoading.getValue())) {
            return;
        }

        String url = articleUrl.getValue();
        if (url == null || url.trim().isEmpty()) {
            errorMessage.setValue("記事URLを入力してください。");
            return;
        }

        isLoading.setValue(true);
        errorMessage.setValue(null);
        summary.setValue("");
        summaryService.summarizeWithFallback(url, summaryCallback);
    }

    private final ArticleSummaryService.SummaryCallback summaryCallback =
            new ArticleSummaryService.SummaryCallback() {
                @Override
                public void onSuccess(String result) {
                    summary.setValue(result);
                    isLoading.setValue(false);
                }

                @Override
                public void onError(String error) {
                    errorMessage.setValue(error);
                    isLoading.setValue(false);
                }
            };

    @Override
    protected void onCleared() {
        super.onCleared();
        summaryService.shutdown();
    }
}
