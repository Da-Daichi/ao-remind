package com.example.ao_reminder.review;

import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.Scheduler;

//このメソッドはFSRSによる計算のみを行い、更新後のCardと復習履歴を返す。
public class ReviewCalculator {
    public static CardAndReviewLog review(Card card, Rating rating) {
        /*呼び出し側で、対象記事のCardとユーザーの想起評価Ratingを用意する。
        card = pickUpCard(card);
        rating = rateReading(rating);
        */
        if (card == null || rating == null) {
            throw new IllegalArgumentException("cardとratingは必須です。");
        }

        Scheduler scheduler = Scheduler.builder().build();
        CardAndReviewLog result = scheduler.reviewCard(card, rating);

        // DB完成後：更新後のCardと復習履歴を保存する。DB保存は、今後呼び出し側で連携する。

        return result;
    }

    /*このメソッドは、DBが完成したら追加で実装する。その際は別ファイルに分ける。
    private static Card pickUpCard(Card card) {
        if (card == null) {
            card = Card.builder().build();
        }
        return card;
        pickUpCardメソッドは、リストからcardを選択する。もしcardが未作成なら、新規作成する。
        ひとまず、現段階は新規作成するコードを実装している。
    }
    */
}