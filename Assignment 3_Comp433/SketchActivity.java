package com.example.assignment3;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SketchActivity extends AppCompatActivity {
    private SQLiteDatabase db;
    private DrawingView drawingView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sketch);

        drawingView = findViewById(R.id.drawingView);

        // Initialize database (same as photo tagger)
        db = openOrCreateDatabase("ImageDB", MODE_PRIVATE, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS images (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "image BLOB, " +
                "date TEXT, " +
                "time TEXT, " +
                "tags TEXT)");

        loadThreeMostRecentImages();
    }

    public void clear(View view) {
        drawingView.clearCanvas();
    }

    public void save(View view) {
        // Get the current drawing as a bitmap
        Bitmap bitmap = drawingView.getBitmap();
        if (bitmap == null) {
            return;
        }

        // Get tags from EditText
        EditText tagsEditText = findViewById(R.id.tagsEditText);
        String tags = tagsEditText.getText().toString().trim();

        // Get current date and time
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy", Locale.US);
        SimpleDateFormat timeFormat = new SimpleDateFormat("h:mma", Locale.US);
        String date = dateFormat.format(new Date());
        String time = timeFormat.format(new Date());

        // Convert bitmap to byte array
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos);
        byte[] imageBytes = baos.toByteArray();

        // Insert into database
        ContentValues cv = new ContentValues();
        cv.put("image", imageBytes);
        cv.put("date", date);
        cv.put("time", time);
        cv.put("tags", tags);
        db.insert("images", null, cv);

        // Clear UI
        tagsEditText.setText("");
        drawingView.clearCanvas();

        loadThreeMostRecentImages();
    }

    public void find(View view) {
        EditText searchEditText = findViewById(R.id.searchEditText);
        String searchQuery = searchEditText.getText().toString().trim();

        Cursor cursor;
        if (searchQuery.isEmpty()) {
            cursor = db.rawQuery("SELECT * FROM images ORDER BY id DESC", null);
        } else {
            cursor = db.rawQuery("SELECT * FROM images WHERE tags LIKE ? ORDER BY id DESC",
                    new String[]{"%" + searchQuery + "%"});
        }

        displayImages(cursor);
    }

    public void back(View view) {
        finish();
    }

    private void loadThreeMostRecentImages() {
        Cursor cursor = db.rawQuery("SELECT * FROM images ORDER BY id DESC LIMIT 3", null);
        displayImages(cursor);
    }

    private void displayImages(Cursor cursor) {
        ImageView small1 = findViewById(R.id.small1);
        ImageView small2 = findViewById(R.id.small2);
        ImageView small3 = findViewById(R.id.small3);
        TextView text1 = findViewById(R.id.resultText1);
        TextView text2 = findViewById(R.id.resultText2);
        TextView text3 = findViewById(R.id.resultText3);

        small1.setImageDrawable(null);
        small2.setImageDrawable(null);
        small3.setImageDrawable(null);
        text1.setText("unavailable");
        text2.setText("unavailable");
        text3.setText("unavailable");

        if (cursor.moveToNext()) {
            @SuppressLint("Range") byte[] img = cursor.getBlob(cursor.getColumnIndex("image"));
            @SuppressLint("Range") String date = cursor.getString(cursor.getColumnIndex("date"));
            @SuppressLint("Range") String time = cursor.getString(cursor.getColumnIndex("time"));
            @SuppressLint("Range") String tags = cursor.getString(cursor.getColumnIndex("tags"));

            Bitmap bmp = BitmapFactory.decodeByteArray(img, 0, img.length);
            small1.setImageBitmap(bmp);
            text1.setText(tags + "\n" + date + " - " + time);
        }

        if (cursor.moveToNext()) {
            @SuppressLint("Range") byte[] img = cursor.getBlob(cursor.getColumnIndex("image"));
            @SuppressLint("Range") String date = cursor.getString(cursor.getColumnIndex("date"));
            @SuppressLint("Range") String time = cursor.getString(cursor.getColumnIndex("time"));
            @SuppressLint("Range") String tags = cursor.getString(cursor.getColumnIndex("tags"));

            Bitmap bmp = BitmapFactory.decodeByteArray(img, 0, img.length);
            small2.setImageBitmap(bmp);
            text2.setText(tags + "\n" + date + " - " + time);
        }

        if (cursor.moveToNext()) {
            @SuppressLint("Range") byte[] img = cursor.getBlob(cursor.getColumnIndex("image"));
            @SuppressLint("Range") String date = cursor.getString(cursor.getColumnIndex("date"));
            @SuppressLint("Range") String time = cursor.getString(cursor.getColumnIndex("time"));
            @SuppressLint("Range") String tags = cursor.getString(cursor.getColumnIndex("tags"));

            Bitmap bmp = BitmapFactory.decodeByteArray(img, 0, img.length);
            small3.setImageBitmap(bmp);
            text3.setText(tags + "\n" + date + " - " + time);
        }

        cursor.close();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) {
            db.close();
        }
    }
}
