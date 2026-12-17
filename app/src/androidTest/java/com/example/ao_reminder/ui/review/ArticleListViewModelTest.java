package com.example.ao_reminder.ui.review;

import ui.review.Article;
import ui.review.ArticleListViewModel;
import java.util.Collections;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.FutureTask;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class ArticleListViewModelTest {
    @Test
    public void changeArticlesAcceptsEmptyList() throws Exception {
        runOnMainThread(() -> {
            ArticleListViewModel viewModel = new ArticleListViewModel();
            Article article = new Article("記事", "https://example.com/article");
            viewModel.changeArticles(Collections.singletonList(article));
            assertEquals(Collections.singletonList(article), viewModel.getArticles().getValue());

            viewModel.changeArticles(Collections.emptyList());
            assertEquals(Collections.emptyList(), viewModel.getArticles().getValue());
        });
    }

    @Test
    public void changeArticlesRejectsNullWithClearMessage() throws Exception {
        runOnMainThread(() -> {
            ArticleListViewModel viewModel = new ArticleListViewModel();

            try {
                viewModel.changeArticles(null);
                fail("nullの場合は例外を発生させてください。");
            } catch (NullPointerException exception) {
                assertEquals("記事一覧は必須です。", exception.getMessage());
            }
        });
    }

    private static void runOnMainThread(Runnable test) throws Exception {
        FutureTask<Void> task = new FutureTask<>(test, null);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(task);
        task.get();
    }
}
