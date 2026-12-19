package com.example.ao_reminder;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.ao_reminder.data.AppDatabase;
import com.example.ao_reminder.data.ArticleEntity;
import com.example.ao_reminder.notification.NotificationScheduler;
import com.example.ao_reminder.review.ReviewService;
import com.example.ao_reminder.review.RoomReviewRepository;

import java.text.DateFormat;
import java.util.Date;

import io.github.openspacedrepetition.Rating;
import ui.review.ReviewViewModel;

public class ReviewActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_review);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        Context appContext = getApplicationContext();
        AppDatabase database = AppDatabase.getDatabase(appContext);
        ViewModelProvider.Factory factory = new ViewModelProvider.Factory() {
            @NonNull
            @Override
            public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
                return modelClass.cast(new ReviewViewModel(
                        database.articleDao(),
                        new ReviewService(
                                new RoomReviewRepository(database),
                                (cardId, dueAtMillis, articleTitle) ->
                                        NotificationScheduler.schedule(
                                                appContext,
                                                cardId,
                                                dueAtMillis,
                                                articleTitle
                                        )
                        )
                ));
            }
        };

        ReviewViewModel viewModel = new ViewModelProvider(this, factory)
                .get(ReviewViewModel.class);

        TextView title = findViewById(R.id.review_article_title);
        TextView summary = findViewById(R.id.review_summary);
        TextView nextReviewAt = findViewById(R.id.next_review_at);
        View openArticle = findViewById(R.id.open_article_button);
        View showSummary = findViewById(R.id.show_summary_button);
        View nextArticle = findViewById(R.id.next_article_button);

        View again = findViewById(R.id.rate_again_button);
        View hard = findViewById(R.id.rate_hard_button);
        View good = findViewById(R.id.rate_good_button);
        View easy = findViewById(R.id.rate_easy_button);

        again.setOnClickListener(view -> viewModel.submitRating(Rating.AGAIN));
        hard.setOnClickListener(view -> viewModel.submitRating(Rating.HARD));
        good.setOnClickListener(view -> viewModel.submitRating(Rating.GOOD));
        easy.setOnClickListener(view -> viewModel.submitRating(Rating.EASY));

        findViewById(R.id.back_to_list_button).setOnClickListener(view -> finish());
        nextArticle.setOnClickListener(view -> viewModel.loadNextArticle());
        showSummary.setOnClickListener(view -> summary.setVisibility(
                summary.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE
        ));
        openArticle.setOnClickListener(view -> {
            ReviewViewModel.UiState state = viewModel.getState().getValue();
            if (state != null && state.article() != null) {
                openArticleUrl(state.article().url);
            }
        });

        viewModel.getState().observe(this, state -> {
            ArticleEntity article = state.article();
            if (article != null) {
                title.setText(article.title);
                if (state.error() != null) {
                    Toast.makeText(this, state.error(), Toast.LENGTH_SHORT).show();
                }
            } else if (state.error() != null) {
                title.setText(state.error());
            } else {
                title.setText(state.busy() ? "読み込み中…" : "復習対象の記事はありません。");
            }

            openArticle.setVisibility(article == null ? View.GONE : View.VISIBLE);
            String summaryText = article == null ? null : article.aiSummary;
            boolean hasSummary = summaryText != null && !summaryText.trim().isEmpty();
            summary.setText(summaryText);
            showSummary.setVisibility(hasSummary ? View.VISIBLE : View.GONE);
            if (!hasSummary) {
                summary.setVisibility(View.GONE);
            }

            boolean canRate = state.canRate();
            again.setEnabled(canRate);
            hard.setEnabled(canRate);
            good.setEnabled(canRate);
            easy.setEnabled(canRate);

            Long dueAt = state.nextReviewAtMillis();
            nextReviewAt.setVisibility(dueAt == null ? View.GONE : View.VISIBLE);
            nextArticle.setVisibility(dueAt == null ? View.GONE : View.VISIBLE);
            if (dueAt != null) {
                String formatted = DateFormat.getDateTimeInstance().format(new Date(dueAt));
                nextReviewAt.setText(getString(R.string.next_review_at_format, formatted));
            }
        });

        if (viewModel.getState().getValue() == null) {
            viewModel.loadNextArticle();
        }
    }

    private void openArticleUrl(String url) {
        Uri uri = Uri.parse(url);
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null) {
            Toast.makeText(this, "記事URLを開けません。", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "記事を開けるアプリがありません。", Toast.LENGTH_SHORT).show();
        }
    }
}
