package ui.review;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.net.URI;

public class ArticleEditViewModel extends ViewModel {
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
