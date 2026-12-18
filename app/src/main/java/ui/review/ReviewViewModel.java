package ui.review;

import android.util.Log;

import androidx.annotation.MainThread;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.ao_reminder.data.ArticleDao;
import com.example.ao_reminder.data.ArticleEntity;
import com.example.ao_reminder.review.ReviewService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;

public class ReviewViewModel extends ViewModel {
    private static final String TAG = "ReviewViewModel";

    public record UiState(
            ArticleEntity article,
            boolean busy,
            Long nextReviewAtMillis,
            String error
    ) {
        public boolean canRate() {
            return article != null && !busy && nextReviewAtMillis == null;
        }
    }

    private final ArticleDao articleDao;
    private final ReviewService reviewService;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MutableLiveData<UiState> state = new MutableLiveData<>();

    public ReviewViewModel(ArticleDao articleDao, ReviewService reviewService) {
        this.articleDao = articleDao;
        this.reviewService = reviewService;
    }

    public LiveData<UiState> getState() {
        return state;
    }

    @MainThread
    public void loadNextArticle() {
        UiState current = state.getValue();
        if (current != null && current.busy()) {
            return;
        }

        state.setValue(new UiState(null, true, null, null));
        executor.execute(() -> {
            try {
                ArticleEntity article =
                        articleDao.findNextArticleForReview(System.currentTimeMillis());
                state.postValue(new UiState(article, false, null, null));
            } catch (RuntimeException exception) {
                Log.e(TAG, "Failed to load review article", exception);
                state.postValue(new UiState(
                        null, false, null, "復習対象の記事を取得できませんでした。"
                ));
            }
        });
    }

    @MainThread
    public void submitRating(Rating rating) {
        UiState current = state.getValue();
        if (current == null || !current.canRate()) {
            return;
        }

        ArticleEntity article = current.article();
        state.setValue(new UiState(article, true, null, null));

        executor.execute(() -> {
            try {
                CardAndReviewLog result = reviewService.review(article.articleID, rating);
                long dueAt = result.card().getDue().toEpochMilli();
                state.postValue(new UiState(article, false, dueAt, null));
            } catch (RuntimeException exception) {
                Log.e(TAG, "Failed to save review", exception);
                state.postValue(new UiState(
                        article, false, null, "復習結果を保存できませんでした。"
                ));
            }
        });
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
    }
}
