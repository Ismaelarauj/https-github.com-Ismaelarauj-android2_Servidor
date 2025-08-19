package com.example.mensagensdodia.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.mensagensdodia.model.MensagemContract;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "mensagens.db";
    private static final int DATABASE_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + MensagemContract.MensagemEntry.TABLE_NAME + " (" +
                MensagemContract.MensagemEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                MensagemContract.MensagemEntry.COLUMN_MENSAGEM + " TEXT NOT NULL, " +
                MensagemContract.MensagemEntry.COLUMN_AUTOR + " TEXT NOT NULL, " +
                MensagemContract.MensagemEntry.COLUMN_FAVORITA + " INTEGER DEFAULT 0);";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + MensagemContract.MensagemEntry.TABLE_NAME);
        onCreate(db);
    }
}