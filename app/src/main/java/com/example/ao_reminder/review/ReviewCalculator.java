package com.example.ao_reminder.review;

import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.Scheduler;

//このメソッドはFSRSによる計算のみを行い、更新後のCardと復習履歴を返す。
public class ReviewCalculator {
    public static CardAndReviewLog review(Card card, Rating rating) {
        if (card == null || rating == null) {
            throw new IllegalArgumentException("cardとratingは必須です。");
        }

        Scheduler scheduler = Scheduler.builder().build();
        CardAndReviewLog result = scheduler.reviewCard(card, rating);

        // DB完成後：更新後のCardと復習履歴を保存する。DB保存は、今後呼び出し側で連携する。

        return result;
    }
}
