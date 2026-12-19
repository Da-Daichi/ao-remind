package com.example.ao_reminder;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.ao_reminder.data.AppDatabase;
import com.example.ao_reminder.data.ArticleDao;

import ui.review.ArticleEditViewModel;

public class ArticleEditActivity extends AppCompatActivity {
    public static class ApiKeySession extends ViewModel {
        private String apiKey;
    }

    private ApiKeySession apiKeySession;
    private ArticleSummaryViewModel summaryViewModel;
    private ArticleEditViewModel editViewModel;
    private ArticleDao articleDao;
    private EditText articleTitle;
    private EditText articleUrl;
    private EditText articleSummary;
    private View summarizeButton;
    private View saveButton;
    private View summaryProgress;
    private TextView summaryError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_article_edit);

        articleTitle = findViewById(R.id.article_title);
        articleUrl = findViewById(R.id.article_url);
        articleSummary = findViewById(R.id.article_summary);
        summarizeButton = findViewById(R.id.summarize_button);
        saveButton = findViewById(R.id.save_article_button);
        summaryProgress = findViewById(R.id.summary_progress);
        summaryError = findViewById(R.id.summary_error);

        articleDao = AppDatabase.getDatabase(getApplicationContext()).articleDao();
        ViewModelProvider provider = new ViewModelProvider(this);
        editViewModel = provider.get(ArticleEditViewModel.class);
        apiKeySession = provider.get(ApiKeySession.class);
        if (apiKeySession.apiKey != null) {
            bindSummaryViewModel();
        }

        summarizeButton.setOnClickListener(view -> requestSummary());
        saveButton.setOnClickListener(view -> saveArticle());

        editViewModel.getUrlError().observe(this, articleUrl::setError);
        editViewModel.getSaveState().observe(this, state -> {
            updateInputs();
            if (state == ArticleEditViewModel.SaveState.SAVED) {
                finish();
            } else if (state == ArticleEditViewModel.SaveState.FAILED) {
                Toast.makeText(this, R.string.article_save_error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveArticle() {
        String title = articleTitle.getText().toString().trim();
        if (title.isEmpty()) {
            articleTitle.setError(getString(R.string.article_title_required));
            return;
        }

        articleTitle.setError(null);
        editViewModel.changeUrl(articleUrl.getText().toString().trim());
        editViewModel.saveArticle(articleDao, title, articleSummary.getText().toString());
    }

    private void updateInputs() {
        boolean summarizing = summaryViewModel != null
                && Boolean.TRUE.equals(summaryViewModel.getIsLoading().getValue());
        ArticleEditViewModel.SaveState saveState = editViewModel.getSaveState().getValue();
        boolean saving = saveState == ArticleEditViewModel.SaveState.SAVING
                || saveState == ArticleEditViewModel.SaveState.SAVED;
        boolean canEdit = !summarizing && !saving;
        articleTitle.setEnabled(!saving);
        articleUrl.setEnabled(canEdit);
        articleSummary.setEnabled(canEdit);
        summarizeButton.setEnabled(canEdit);
        saveButton.setEnabled(canEdit);
        summaryProgress.setVisibility(summarizing ? View.VISIBLE : View.GONE);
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

        summaryViewModel.getIsLoading().observe(this, loading -> updateInputs());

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
