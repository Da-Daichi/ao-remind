package com.example.ao_reminder.ui.review;

import ui.review.ArticleEditViewModel;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.FutureTask;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class ArticleEditViewModelTest {
    @Test
    public void validateInputAcceptsHttpsUrlWithoutUserInfo() throws Exception {
        runOnMainThread(() -> {
            ArticleEditViewModel viewModel = new ArticleEditViewModel();
            viewModel.changeUrl("https://example.com/article");

            assertTrue(viewModel.validateInput());
            assertNull(viewModel.getUrlError().getValue());
        });
    }

    @Test
    public void validateInputRejectsHttpsUrlWithUserInfo() throws Exception {
        runOnMainThread(() -> {
            ArticleEditViewModel viewModel = new ArticleEditViewModel();
            viewModel.changeUrl("https://user:password@example.com/article");

            assertFalse(viewModel.validateInput());
            assertEquals(
                    "正しいHTTPS形式のURLを入力してください。",
                    viewModel.getUrlError().getValue()
            );
        });
    }

    private static void runOnMainThread(Runnable test) throws Exception {
        FutureTask<Void> task = new FutureTask<>(test, null);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(task);
        task.get();
    }
}
