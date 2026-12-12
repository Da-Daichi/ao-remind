package ui.review;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

public class ArticleListViewModel extends ViewModel {
    private final MutableLiveData<List<Article>> articles =
            new MutableLiveData<>(new ArrayList<>());

    public LiveData<List<Article>> getArticles() {
        return articles;
    }

    public void changeArticles(List<Article> input) {
        articles.setValue(new ArrayList<>(input));
    }
}
