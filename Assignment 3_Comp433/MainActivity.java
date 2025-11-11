package com.example.assignment3;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;


/*
    Need to add
    - Shake animation
    - Fix the databases or no idk
 */
public class MainActivity extends AppCompatActivity {
    private SQLiteDatabase db;
    private File current;
    private Bitmap currentBitmap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        //request the camera permission if not granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 100);
        }

        //init db and create table if it doesnt exist
        db = openOrCreateDatabase("ImageDB", MODE_PRIVATE, null);
        db.execSQL("CREATE TABLE IF NOT EXISTS images (" + "id INTEGER PRIMARY KEY AUTOINCREMENT, " + "image BLOB, " + "date TEXT, " + "time TEXT, " + "tags TEXT)");
        //load 3 most recent images on startup, similar to the cw1 and 2
        loadThreeMostRecentImages();
    }

    /*
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
     */
    //launches camera, same function as cw1
    public void camera(View view) {
        File imageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        current = new File(imageDir, "IMG_" + timeStamp + ".jpg");

        Uri imageUri = FileProvider.getUriForFile(this, getApplicationContext().getPackageName() + ".fileprovider", current);

        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
        startActivityForResult(intent, 1234);
    }

    //save button and saves current images to db with tags, date, time
    public void save(View view) {
        //check if theres an image
        if (currentBitmap == null){
            return;
        }

        //get the tags from the textfield
        EditText tagsEditText = findViewById(R.id.tagsEditText);
        String tags = tagsEditText.getText().toString().trim();

        //date and time format
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy", Locale.US);
        SimpleDateFormat timeFormat = new SimpleDateFormat("h:mma", Locale.US);
        String date = dateFormat.format(new Date());
        String time = timeFormat.format(new Date());

        //create a bitmap to byte array for storage and insert image data into the database
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        currentBitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos);
        byte[] imageBytes = baos.toByteArray();
        ContentValues cv = new ContentValues();
        cv.put("image", imageBytes);
        cv.put("date", date);
        cv.put("time", time);
        cv.put("tags", tags);

        db.insert("images", null, cv);

        //clean up
        if (current != null && current.exists()) {
            current.delete();
        }

        //IMPORTANT: clearing my UI elements
        tagsEditText.setText("");
        ImageView mainImage = findViewById(R.id.imview);
        mainImage.setImageDrawable(null);
        currentBitmap = null;
        current = null;

        loadThreeMostRecentImages();
    }

    //search the db for images that mage the search query with the tags
    public void find(View view) {
        //get the text and search text from edittext
        EditText searchEditText = findViewById(R.id.searchEditText);
        String searchQuery = searchEditText.getText().toString().trim();

        //if search query is empty, return all images.
        //cursor holds the query results and lets us navigate through each row of data
        Cursor cursor;
        if (searchQuery.isEmpty()) {
            cursor = db.rawQuery("SELECT * FROM images ORDER BY id DESC", null);
        } else {
            //query database for images where tags contain the search query, ordered by most recent first
            //? is a placeholder for the actual search value (new String[]{"%" + searchQuery + "%")
            cursor = db.rawQuery("SELECT * FROM images WHERE tags LIKE ? ORDER BY id DESC", new String[]{"%" + searchQuery + "%"});
        }

        //display search results
        displayImages(cursor);
    }

    public void back(View view) {
        finish();
    }

    //call when the camera act. returns a result, same as cw1ish
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 1234 && resultCode == RESULT_OK) {
            //check if photo file exists
            if (current != null && current.exists()) {
                //load photo into bitmap
                currentBitmap = BitmapFactory.decodeFile(current.getAbsolutePath());
                //display bitmap in main imageview if loaded successfully.
                if (currentBitmap != null) {
                    ImageView v = findViewById(R.id.imview);
                    v.setImageBitmap(currentBitmap);
                }
            }
        }
    }

    //Loads 3 most rcent images from the db.
    private void loadThreeMostRecentImages() {
        Cursor cursor = db.rawQuery("SELECT * FROM images ORDER BY id DESC LIMIT 3", null);
        displayImages(cursor);
    }

    //ok so this is all the smaller image and text stuff
    private void displayImages(Cursor cursor) {
        //get all the references to all imageviews and textviews
        ImageView small1 = findViewById(R.id.small1);
        ImageView small2 = findViewById(R.id.small2);
        ImageView small3 = findViewById(R.id.small3);
        TextView text1 = findViewById(R.id.resultText1);
        TextView text2 = findViewById(R.id.resultText2);
        TextView text3 = findViewById(R.id.resultText3);

        //clear the images and views
        small1.setImageDrawable(null);
        small2.setImageDrawable(null);
        small3.setImageDrawable(null);
        text1.setText("unavailable");
        text2.setText("unavailable");
        text3.setText("unavailable");

        //first result goes to small1
        if (cursor.moveToNext()) {
            //retrieve image data and metadata from cursor.
            @SuppressLint("Range") byte[] img = cursor.getBlob(cursor.getColumnIndex("image"));
            @SuppressLint("Range") String date = cursor.getString(cursor.getColumnIndex("date"));
            @SuppressLint("Range") String time = cursor.getString(cursor.getColumnIndex("time"));
            @SuppressLint("Range") String tags = cursor.getString(cursor.getColumnIndex("tags"));

            //convert the byte array back to bitmap and display time and date.
            Bitmap bmp = BitmapFactory.decodeByteArray(img, 0, img.length);
            small1.setImageBitmap(bmp);
            text1.setText(tags + "\n" + date + " - " + time);
        }

        //second result goes to small2
        if (cursor.moveToNext()) {
            //retrieve image data and metadata from cursor.
            @SuppressLint("Range") byte[] img = cursor.getBlob(cursor.getColumnIndex("image"));
            @SuppressLint("Range") String date = cursor.getString(cursor.getColumnIndex("date"));
            @SuppressLint("Range") String time = cursor.getString(cursor.getColumnIndex("time"));
            @SuppressLint("Range") String tags = cursor.getString(cursor.getColumnIndex("tags"));
            //convert the byte array back to bitmap and display time and date.
            Bitmap bmp = BitmapFactory.decodeByteArray(img, 0, img.length);
            small2.setImageBitmap(bmp);
            text2.setText(tags + "\n" + date + " - " + time);
        }

        //third result goes to small3
        if (cursor.moveToNext()) {
            //retreive image data and metadata from cursor.
            @SuppressLint("Range") byte[] img = cursor.getBlob(cursor.getColumnIndex("image"));
            @SuppressLint("Range") String date = cursor.getString(cursor.getColumnIndex("date"));
            @SuppressLint("Range") String time = cursor.getString(cursor.getColumnIndex("time"));
            @SuppressLint("Range") String tags = cursor.getString(cursor.getColumnIndex("tags"));
            //convert the byte array back to bitmap and display time and date.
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