package com.example.ao_reminder.review;

import com.example.ao_reminder.data.AppDatabase;
import com.example.ao_reminder.data.ArticleDao;
import com.example.ao_reminder.data.CardDao;
import com.example.ao_reminder.data.ReviewLogEntity;
import com.example.ao_reminder.data.CardEntity;

import java.time.Instant;
import java.time.Duration;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Supplier;

import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.State;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.ReviewLog;

public class RoomReviewRepository
        implements ReviewService.ReviewRepository {

    private final AppDatabase database;
    private final ArticleDao articleDao;
    private final CardDao cardDao;

    public RoomReviewRepository(AppDatabase database) {
        this.database = Objects.requireNonNull(database, "databaseは必須です。");
        this.articleDao = database.articleDao();
        this.cardDao = database.cardDao();
    }

    @Override
    public <T> T runInTransaction(Supplier<T> operation) {
        return database.runInTransaction(() -> {
            return operation.get();
        });
    }

    @Override
    public Card findCardByArticleId(long articleId) {
        return database.runInTransaction(() -> {
            requireArticleExists(articleId);

            CardEntity entity = cardDao.getCardByArticleId(articleId);
            if (entity == null) {
                return null;
            }

            return passToFsrsCard(entity);
        });
    }

    private static Card passToFsrsCard(CardEntity entity) {
        boolean isNew = entity.state == CardEntity.CardState.NEW;
        State state = isNew ? State.LEARNING : State.valueOf(entity.state.name());
        Instant lastReview = isNew ? null : Instant.ofEpochMilli(entity.lastReviewAt);

        return Card.builder()
                .cardId(Math.toIntExact(entity.cardID))
                .state(state)
                .step(entity.step)
                .stability(entity.stability)
                .difficulty(entity.difficulty)
                .due(Instant.ofEpochMilli(entity.dueAt))
                .lastReview(lastReview)
                .build();
    }

    @Override
    public Card createInitialCard(long articleId) {
        CardEntity initialCard = new CardEntity(
                articleId,
                CardEntity.CardState.NEW,
                0,
                null,
                null,
                System.currentTimeMillis(),
                0L,
                0,
                0,
                0L,
                0L
        );
        initialCard.cardID = cardDao.insertCard(initialCard);
        return passToFsrsCard(initialCard);
    }

    @Override
    public void saveReview(long articleId, CardAndReviewLog result) {
        database.runInTransaction(() -> {
            requireArticleExists(articleId);

            CardEntity previousCard = cardDao.getCardByArticleId(articleId);
            Card card = result.card();
            ReviewLog log = result.reviewLog();

            if (previousCard == null || previousCard.cardID != card.getCardId()) {
                throw new IllegalStateException("保存対象の記事とCardが一致しません。");
            }

            CardEntity updatedCard = toCardEntity(articleId, previousCard, card, log);
            updatedCard.cardID = previousCard.cardID;
            database.reviewDao().saveReview(
                    updatedCard,
                    toReviewLogEntity(updatedCard.cardID, updatedCard, previousCard.state, log)
            );
        });
    }

    @Override
    public String findArticleTitleById(long articleId){
        return articleDao.getTitleById(articleId);
    }

    private static CardEntity toCardEntity(
            long articleId,
            CardEntity previous,
            Card card,
            ReviewLog log
    ) {
        int reps = previous.reps + 1;
        int lapses = previous.lapses;
        if (previous.state == CardEntity.CardState.REVIEW && log.rating() == Rating.AGAIN) {
            lapses++;
        }

        long elapsedDays = 0;
        long scheduledDays = 0;
        if (previous.state != CardEntity.CardState.NEW) {
            Instant lastReview = Instant.ofEpochMilli(previous.lastReviewAt);
            elapsedDays = Duration.between(lastReview, log.reviewDatetime()).toDays();
            scheduledDays = Duration.between(
                    lastReview,
                    Instant.ofEpochMilli(previous.dueAt)
            ).toDays();
        }

        return new CardEntity(
                articleId,
                CardEntity.CardState.valueOf(card.getState().name()),
                card.getStep(),
                card.getStability(),
                card.getDifficulty(),
                card.getDue().toEpochMilli(),
                card.getLastReview().toEpochMilli(),
                reps,
                lapses,
                elapsedDays,
                scheduledDays
        );
    }

    private static ReviewLogEntity toReviewLogEntity(
            long cardId,
            CardEntity card,
            CardEntity.CardState stateBeforeReview,
            ReviewLog log
    ) {
        return new ReviewLogEntity(
                cardId,
                ReviewLogEntity.Rating.valueOf(log.rating().name()),
                stateBeforeReview,
                log.reviewDatetime().toEpochMilli(),
                card.elapsedDays,
                card.scheduledDays,
                0L
        );
    }

    private void requireArticleExists(long articleId) {
        if (!articleDao.existsById(articleId)) {
            throw new NoSuchElementException("指定された記事が見つかりません。");
        }
    }
}
