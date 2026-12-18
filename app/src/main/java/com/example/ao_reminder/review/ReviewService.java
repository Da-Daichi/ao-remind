package com.example.ao_reminder.review;
import java.util.Objects;
import java.util.function.Supplier;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;

public class ReviewService {
    private final ReviewRepository repository;

    public ReviewService(ReviewRepository repository) {
        this.repository = Objects.requireNonNull(
                repository,
                "repositoryは必須です"
        );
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

        return repository.runInTransaction(() -> {
            Card card = repository.findCardByArticleId(articleId);
            if (card == null) {
                card = repository.createInitialCard(articleId);
            }

            CardAndReviewLog result = ReviewCalculator.review(card, rating);
            repository.saveReview(articleId, result);
            return result;
        });
    }

    public interface ReviewRepository {
        <T> T runInTransaction(Supplier<T> operation);
        Card findCardByArticleId(long articleId);
        Card createInitialCard(long articleId);
        void saveReview(long articleId, CardAndReviewLog result);
    }
}
