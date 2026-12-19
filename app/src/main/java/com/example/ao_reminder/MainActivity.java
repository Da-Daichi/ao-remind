package com.example.ao_reminder;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ao_reminder.data.AppDatabase;
import com.example.ao_reminder.data.ArticleEntity;
import com.example.ao_reminder.data.CardDao;
import com.example.ao_reminder.notification.NotificationScheduler;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final String LOCAL_ARTICLE_UID = "local";
    private final ExecutorService notificationResyncExecutor =
            Executors.newSingleThreadExecutor();

    // Android 13 以降の通知権限リクエスト結果を受け取るランチャー
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            resyncNotificationsInBackground();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        ListView articleList = findViewById(R.id.article_list);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1
        );
        articleList.setAdapter(adapter);
        AppDatabase.getDatabase(getApplicationContext()).articleDao()
                .observeArticles().observe(this, articles -> {
                    adapter.setNotifyOnChange(false);
                    adapter.clear();
                    for (ArticleEntity article : articles) {
                        adapter.add(article.title);
                    }
                    adapter.notifyDataSetChanged();
                });

        findViewById(R.id.add_article_button).setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, ArticleEditActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.start_review_button).setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, ReviewActivity.class);
            startActivity(intent);
        });
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        requestNotificationPermissionIfNeeded();
    }

    // Android 13 以降で通知権限が未許可なら、ユーザーに許可を求める
    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            resyncNotificationsInBackground();
            return;
        }
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED) {
            resyncNotificationsInBackground();
            return;
        }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        notificationResyncExecutor.shutdown();
    }

    // 既存カードの復習通知をバックグラウンドで再同期する
    private void resyncNotificationsInBackground() {
        if (notificationResyncExecutor.isShutdown()) {
            return;
        }
        Context appContext = getApplicationContext();
        notificationResyncExecutor.execute(() -> {
            List<CardDao.CardNotificationInfo> cards =
                    AppDatabase.getDatabase(appContext)
                            .cardDao()
                            .getScheduledNotificationsForUser(LOCAL_ARTICLE_UID);
            NotificationScheduler.resyncAll(appContext, cards);
        });
    }
}
