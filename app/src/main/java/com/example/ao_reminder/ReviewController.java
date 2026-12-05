package com.example.ao_reminder;

import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.Scheduler;

public class ReviewController {

    public static CardAndReviewLog review(Card card, Rating rating) {
        Card targetCard = pickUpCard(card);

        CardAndReviewLog result = reviewAlgorithm(targetCard, rating);

        // DB完成後：更新後のCardと復習履歴を保存する

        return result;
    }

    private static Card pickUpCard(Card card) {
        if (card == null) {
            card = Card.builder().build();
        }
        return card;
        /*このメソッドは、DBが完成したら追加で実装する。
        pickUpCardメソッドは、リストからcardを選択する。もしcardが未作成なら、新規作成する。
        ひとまず、現段階は新規作成するコードを実装している。
         */
    }

    private static CardAndReviewLog reviewAlgorithm(Card card, Rating rating) {

        Scheduler scheduler = Scheduler.builder().build();

        CardAndReviewLog result = scheduler.reviewCard(card, rating);
        return result;
    }
}