package com.example.ao_reminder.review;
import java.util.Objects;
import java.util.function.Supplier;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;

public class ReviewService {
    private final ReviewRepository repository;
    private final ReminderScheduler scheduler;

    public ReviewService(ReviewRepository repository){
        this(repository, null);
    }

    public ReviewService(ReviewRepository repository,
                         ReminderScheduler scheduler) {
        this.repository = Objects.requireNonNull(
                repository,
                "repositoryは必須です"
        );
        this.scheduler = scheduler;
    }

    public CardAndReviewLog review(long articleId, Rating rating) {
        if (articleId <= 0) {
            throw new IllegalArgumentException(
                    "articleIdは正の値として入力してください"
            );
        }

        if (rating == null) {
            throw new IllegalArgumentException(
                    "ratingを指定してください"
            );
        }

        CardAndReviewLog result = repository.runInTransaction(() -> {
            Card card = repository.findCardByArticleId(articleId);
            if (card == null) {
                card = repository.createInitialCard(articleId);
            }

            CardAndReviewLog reviewResult = ReviewCalculator.review(card, rating);
            repository.saveReview(articleId, reviewResult);
            return reviewResult;
        });

        // DB 保存が成功したあとで、次回復習時刻の通知を予約する
        if (scheduler != null && result.card().getDue() != null) {
            String articleTitle = repository.findArticleTitleById(articleId);
            scheduler.schedule(
                    result.card().getCardId(),
                    result.card().getDue().toEpochMilli(),
                    articleTitle
            );
        }

        return result;
    }

    public interface ReviewRepository {
        <T> T runInTransaction(Supplier<T> operation);
        Card findCardByArticleId(long articleId);
        Card createInitialCard(long articleId);
        void saveReview(long articleId, CardAndReviewLog result);
        default String findArticleTitleById(long articleId){
            return null;
        }
    }

    public interface ReminderScheduler{
        void schedule(long cardId, long dueAtMillis, String articleTitle);
    }

}
