package com.example.ao_reminder.review;
import java.util.Objects;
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

        Card card = choiceArticle(articleId);

        if (card == null) {
            card = firstLearning();
        }

        CardAndReviewLog result =
                ReviewCalculator.review(card, rating);

        repository.saveReview(articleId, result);
        return result;
    }

    private Card choiceArticle(long articleId) {
        return repository.findCardByArticleId(articleId);
    }

    private Card firstLearning() {
        return Card.builder().build();
    }

    public interface ReviewRepository {
        Card findCardByArticleId(long articleId);
        void saveReview(long articleId, CardAndReviewLog result);
    }
}
