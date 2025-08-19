package com.example.mensagensdodia.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import com.example.mensagensdodia.database.DatabaseHelper;
import com.example.mensagensdodia.model.MensagemContract;

public class MensagemProvider extends ContentProvider {
    private static final int MENSAGENS = 100;
    private static final int MENSAGEM_ID = 101;
    private static final UriMatcher uriMatcher = new UriMatcher(UriMatcher.NO_MATCH);
    static {
        uriMatcher.addURI(MensagemContract.AUTHORITY, MensagemContract.PATH_MENSAGENS, MENSAGENS);
        uriMatcher.addURI(MensagemContract.AUTHORITY, MensagemContract.PATH_MENSAGENS + "/#", MENSAGEM_ID);
    }

    private DatabaseHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = new DatabaseHelper(getContext());
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor;
        int match = uriMatcher.match(uri);
        switch (match) {
            case MENSAGENS:
                cursor = db.query(MensagemContract.MensagemEntry.TABLE_NAME, projection, selection, selectionArgs, null, null, sortOrder);
                break;
            case MENSAGEM_ID:
                selection = MensagemContract.MensagemEntry._ID + "=?";
                selectionArgs = new String[]{String.valueOf(ContentUris.parseId(uri))};
                cursor = db.query(MensagemContract.MensagemEntry.TABLE_NAME, projection, selection, selectionArgs, null, null, sortOrder);
                break;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
        cursor.setNotificationUri(getContext().getContentResolver(), uri);
        return cursor;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int match = uriMatcher.match(uri);
        if (match == MENSAGENS) {
            long id = db.insert(MensagemContract.MensagemEntry.TABLE_NAME, null, values);
            if (id > 0) {
                Uri newUri = ContentUris.withAppendedId(MensagemContract.MensagemEntry.CONTENT_URI, id);
                getContext().getContentResolver().notifyChange(newUri, null);
                return newUri;
            }
            throw new android.database.SQLException("Failed to insert row into " + uri);
        }
        throw new IllegalArgumentException("Unknown URI: " + uri);
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int match = uriMatcher.match(uri);
        int rowsUpdated;
        switch (match) {
            case MENSAGENS:
                rowsUpdated = db.update(MensagemContract.MensagemEntry.TABLE_NAME, values, selection, selectionArgs);
                break;
            case MENSAGEM_ID:
                selection = MensagemContract.MensagemEntry._ID + "=?";
                selectionArgs = new String[]{String.valueOf(ContentUris.parseId(uri))};
                rowsUpdated = db.update(MensagemContract.MensagemEntry.TABLE_NAME, values, selection, selectionArgs);
                break;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
        if (rowsUpdated != 0) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return rowsUpdated;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int match = uriMatcher.match(uri);
        int rowsDeleted;
        switch (match) {
            case MENSAGENS:
                rowsDeleted = db.delete(MensagemContract.MensagemEntry.TABLE_NAME, selection, selectionArgs);
                break;
            case MENSAGEM_ID:
                selection = MensagemContract.MensagemEntry._ID + "=?";
                selectionArgs = new String[]{String.valueOf(ContentUris.parseId(uri))};
                rowsDeleted = db.delete(MensagemContract.MensagemEntry.TABLE_NAME, selection, selectionArgs);
                break;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
        if (rowsDeleted != 0) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return rowsDeleted;
    }

    @Override
    public String getType(Uri uri) {
        int match = uriMatcher.match(uri);
        switch (match) {
            case MENSAGENS:
                return "vnd.android.cursor.dir/" + MensagemContract.AUTHORITY + "." + MensagemContract.PATH_MENSAGENS;
            case MENSAGEM_ID:
                return "vnd.android.cursor.item/" + MensagemContract.AUTHORITY + "." + MensagemContract.PATH_MENSAGENS;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
    }
}