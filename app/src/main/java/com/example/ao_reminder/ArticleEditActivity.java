package com.example.ao_reminder;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;


import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

public class ArticleEditActivity extends AppCompatActivity {
    public static class ApiKeySession extends ViewModel {
        private String apiKey;
    }

    private ApiKeySession apiKeySession;
    private ArticleSummaryViewModel summaryViewModel;
    private EditText articleUrl;
    private EditText articleSummary;
    private View summarizeButton;
    private View summaryProgress;
    private TextView summaryError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_article_edit);

        articleUrl = findViewById(R.id.article_url);
        articleSummary = findViewById(R.id.article_summary);
        summarizeButton = findViewById(R.id.summarize_button);
        summaryProgress = findViewById(R.id.summary_progress);
        summaryError = findViewById(R.id.summary_error);

        apiKeySession = new ViewModelProvider(this).get(ApiKeySession.class);
        if (apiKeySession.apiKey != null) {
            bindSummaryViewModel();
        }

        summarizeButton.setOnClickListener(view -> requestSummary());
    }

    private void requestSummary() {
        String url = articleUrl.getText().toString().trim();
        if (url.isEmpty()) {
            articleUrl.setError("記事URLを入力してください。");
            return;
        }

        if (summaryViewModel == null) {
            showApiKeyDialog();
            return;
        }

        summaryViewModel.changeArticleUrl(url);
        summaryViewModel.summarizeArticle();
    }

    private void showApiKeyDialog() {
        View content = getLayoutInflater()
                .inflate(R.layout.dialog_gemini_api_key, null);
        EditText keyInput = content.findViewById(R.id.gemini_api_key);
        keyInput.setSaveEnabled(false);

        androidx.appcompat.app.AlertDialog dialog =
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                        .setView(content)
                        .create();

        content.findViewById(R.id.submit_api_key_button).setOnClickListener(view -> {
            String apiKey = keyInput.getText().toString().trim();
            if (apiKey.isEmpty()) {
                keyInput.setError("Gemini APIキーを入力してください。");
                return;
            }

            apiKeySession.apiKey = apiKey;
            bindSummaryViewModel();
            dialog.dismiss();
            requestSummary();
        });

        dialog.show();
    }

    private void bindSummaryViewModel() {
        ArticleSummaryViewModelFactory factory =
                new ArticleSummaryViewModelFactory(apiKeySession.apiKey);
        summaryViewModel = new ViewModelProvider(this, factory)
                .get(ArticleSummaryViewModel.class);

        summaryViewModel.getIsLoading().observe(this, loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            summarizeButton.setEnabled(!busy);
            articleUrl.setEnabled(!busy);
            articleSummary.setEnabled(!busy);
            summaryProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        });

        summaryViewModel.getSummary().observe(this, result -> {
            String currentUrl = articleUrl.getText().toString().trim();
            if (result != null && !result.isEmpty()
                    && currentUrl.equals(summaryViewModel.getArticleUrl().getValue())) {
                articleSummary.setText(result);
            }
        });

        summaryViewModel.getErrorMessage().observe(this, error -> {
            summaryError.setText(error);
            summaryError.setVisibility(error == null ? View.GONE : View.VISIBLE);
        });
    }
}