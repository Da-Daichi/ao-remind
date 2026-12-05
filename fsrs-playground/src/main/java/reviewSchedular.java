import java.time.Duration;
import java.time.Instant;
import java.util.Scanner;

import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.ReviewLog;
import io.github.openspacedrepetition.Scheduler;

public class reviewSchedular {

    public static void main(String[] args) {

        Scheduler scheduler = Scheduler.builder().build();

        Card card = pickUpCard();
        Rating rating = rateReading();

        CardAndReviewLog result = scheduler.reviewCard(card, rating);
        card = result.card();
        ReviewLog reviewLog = result.reviewLog();

        System.out.println(
                "Card rated " + reviewLog.rating() + " at " + reviewLog.reviewDatetime());
        // > Card rated GOOD at 2025-07-10T04:16:19.637219Z

        // when the card is due next for review
        Instant due = card.getDue();

        // how much time between now and when the card is due
        Duration timeDelta = Duration.between(Instant.now(), due);

        System.out.println("Card due on: " + due);
        System.out.println("Card due in " + timeDelta.toSeconds() + " seconds");
        // > Card due on: 2025-07-10T04:26:19.637219Z
        // > Card due in 599 seconds

    }

    private static Rating rateReading() {
        Scanner sc = new Scanner(System.in);
        while(true) {
            String rating = sc.next();
            switch (rating) {
                case "1":
                    return Rating.AGAIN;
                case "2":
                    return Rating.HARD;
                case "3":
                    return Rating.GOOD;
                case "4":
                    return Rating.EASY;
                default:
                    System.out.println("1~4を入力してください。");
                    break;
            }
        }
    }
    private static Card pickUpCard() {
        Card card = Card.builder().build();
        return card;
        /*このメソッドは、DBが完成したら実装する。
        pickUpCardメソッドは、リストからcardを選択する。もしcardが未作成なら、新規作成する。
        ひとまず、現段階は新規作成するコードを実装している。
         */
    }
}