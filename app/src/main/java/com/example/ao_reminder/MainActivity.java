package com.example.ao_reminder;

import android.os.Bundle;
import android.content.Intent;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ao_reminder.data.AppDatabase;
import com.example.ao_reminder.data.ArticleEntity;

public class MainActivity extends AppCompatActivity {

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
    }
}
