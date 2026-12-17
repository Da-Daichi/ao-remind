package com.example.ao_reminder.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/** アプリのRoomデータベースを構成し、各DAOを取得する */
@Database(entities = {
        ArticleEntity.class,
        CardEntity.class,
        ReviewLogEntity.class
},
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
        // アプリ内で共有するデータベースインスタンス
        private static AppDatabase instance;

        // 初回だけDBを生成し、以降は同じインスタンスを返す
        public static synchronized AppDatabase getDatabase(Context context){
            // 複数箇所から同時に呼ばれても生成を重ねないよう、未生成の場合だけ作る
            if (instance == null){
                instance = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AppDatabase.class,
                        "ao_remind_database"
                ).build();
            }
            return instance;
        }
    // Roomが実装を生成するDAO取得メソッド
    public abstract ReviewDao reviewDao();
    public abstract ArticleDao articleDao();

    public abstract CardDao cardDao();
}