package ui.review;

import android.util.Log;

import androidx.annotation.MainThread;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.ao_reminder.data.ArticleDao;
import com.example.ao_reminder.data.ArticleEntity;

import java.net.URI;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ArticleEditViewModel extends ViewModel {
    private static final String LOCAL_ARTICLE_UID = "local";

    public enum SaveState {
        IDLE, SAVING, SAVED, FAILED
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MutableLiveData<SaveState> saveState = new MutableLiveData<>(SaveState.IDLE);

    private final MutableLiveData<String> url = new MutableLiveData<>("");

    private final MutableLiveData<String> urlError = new MutableLiveData<>();

    public LiveData<String> getUrl() {
        return url;
    }

    public LiveData<String> getUrlError() { return urlError; }

    public void changeUrl(String input) {
        url.setValue(input);
    }

    public boolean validateInput() {
        String error = validateUrl(url.getValue());
        urlError.setValue(error);
        return error == null;
    }

    public LiveData<SaveState> getSaveState() {
        return saveState;
    }

    @MainThread
    public void saveArticle(ArticleDao articleDao, String title, String summary) {
        SaveState current = saveState.getValue();
        if (current == SaveState.SAVING || current == SaveState.SAVED || !validateInput()) {
            return;
        }

        ArticleEntity article = new ArticleEntity(
                LOCAL_ARTICLE_UID,
                title,
                url.getValue().trim(),
                summary.trim().isEmpty() ? null : summary,
                null,
                System.currentTimeMillis()
        );

        saveState.setValue(SaveState.SAVING);
        executor.execute(() -> {
            try {
                articleDao.insertArticle(article);
                saveState.postValue(SaveState.SAVED);
            } catch (RuntimeException exception) {
                Log.e("ArticleEditViewModel", "Failed to save article", exception);
                saveState.postValue(SaveState.FAILED);
            }
        });
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
    }

    static String validateUrl(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "URLを入力してください。";
        }

        try {
            URI uri = URI.create(input);

            if ("https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null) {
                return null;
            }
        } catch (IllegalArgumentException e) {
        }
        return "正しいHTTPS形式のURLを入力してください。";
    }
}
