package ui.review;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class ArticleEditViewModel extends ViewModel {
    private final MutableLiveData<String> url = new MutableLiveData<>("");

    public LiveData<String> getUrl() {
        return url;
    }

    public void changeUrl(String input) {
        url.setValue(input);
    }
}