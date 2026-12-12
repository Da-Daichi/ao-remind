package ui.review;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import io.github.openspacedrepetition.Rating;

public class ReviewViewModel extends ViewModel {
    private final MutableLiveData<Article> article =
            new MutableLiveData<>();

    private final MutableLiveData<Rating> rating =
            new MutableLiveData<>();

    private final MutableLiveData<Boolean> summaryVisible =
            new MutableLiveData<>(false);

    public LiveData<Article> getArticle() {
        return article;
    }

    public LiveData<Rating> getRating() {
        return rating;
    }

    public LiveData<Boolean> getSummaryVisible() {
        return summaryVisible;
    }

    public void changeArticle(Article input) {
        article.setValue(input);

        rating.setValue(null);
        summaryVisible.setValue(false);
    }

    public void changeRating(Rating input) {
        rating.setValue(input);
    }

    public void changeSummaryVisible(boolean visible) {
        summaryVisible.setValue(visible);
    }
}
