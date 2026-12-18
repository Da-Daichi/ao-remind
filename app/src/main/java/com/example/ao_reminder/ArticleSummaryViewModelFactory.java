package com.example.ao_reminder;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

public class ArticleSummaryViewModelFactory
        implements ViewModelProvider.Factory {

    private final String apiKey;

    public ArticleSummaryViewModelFactory(String apiKey) {
        this.apiKey = apiKey;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(
            @NonNull Class<T> modelClass
    ) {
        if (modelClass.isAssignableFrom(
                ArticleSummaryViewModel.class)) {

            ArticleSummaryService service =
                    new ArticleSummaryService(apiKey);

            return modelClass.cast(
                    new ArticleSummaryViewModel(service)
            );
        }

        throw new IllegalArgumentException(
                "Unknown ViewModel class"
        );
    }
}
