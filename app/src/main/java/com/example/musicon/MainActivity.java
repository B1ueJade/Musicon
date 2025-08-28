package com.example.musicon;

import android.Manifest;
import android.content.Intent;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.karumi.dexter.Dexter;
import com.karumi.dexter.PermissionToken;
import com.karumi.dexter.listener.PermissionDeniedResponse;
import com.karumi.dexter.listener.PermissionGrantedResponse;
import com.karumi.dexter.listener.PermissionRequest;
import com.karumi.dexter.listener.single.PermissionListener;

import java.io.File;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {
    private ArrayList<File> mySongs;
    private ListView listView;
    Button btnAll, btnMySongs;
    private boolean showCheckboxes = false;
    private SongAdapter adapter;
    Toolbar toolbar;

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_toggle_fav) {
            showCheckboxes = !showCheckboxes;

            if (adapter != null) {
                adapter.setShowCheckboxes(showCheckboxes);
                adapter.notifyDataSetChanged();
            }

            item.setTitle(showCheckboxes ? "Done" : "Select My Songs");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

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

        listView = findViewById(R.id.listView);
        btnAll = findViewById(R.id.btnAll);
        btnMySongs = findViewById(R.id.btnMySongs);

        // Choose correct permission based on Android version
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        btnAll.setOnClickListener(v -> {
            // Already on All Songs page, maybe refresh or show a toast
        });

        btnMySongs.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, MySongsActivity.class);
            startActivity(intent);
        });

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        Dexter.withContext(this)
                .withPermission(permission)
                .withListener(new PermissionListener() {
                    @Override
                    public void onPermissionGranted(PermissionGrantedResponse permissionGrantedResponse) {

                        mySongs = fetchSongsFromMediaStore();
                        if (mySongs.isEmpty()) {
                            Toast.makeText(MainActivity.this, "No songs found", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        String[] items = new String[mySongs.size()];
                        for (int i = 0; i < mySongs.size(); i++) {
                            items[i] = mySongs.get(i).getName().replace(".mp3", "");
                        }

//                        ArrayAdapter<String> adapter = new ArrayAdapter<String>(MainActivity.this, android.R.layout.simple_list_item_1, items);
//                        listView.setAdapter(adapter);

//                        checkbox view
                        adapter = new SongAdapter(MainActivity.this, mySongs);
                        listView.setAdapter(adapter);

                        listView.setOnItemClickListener((parent, view, position, id) -> {
                            if (position < mySongs.size()) {
                                Intent intent = new Intent(MainActivity.this, PlaySong.class);

                                ArrayList<String> songPaths = new ArrayList<>();
                                for (File file : mySongs) {
                                    songPaths.add(file.getAbsolutePath());
                                }
                                intent.putStringArrayListExtra("songList", songPaths);

                                intent.putExtra("currentSong", mySongs.get(position).getName());
                                intent.putExtra("position", position);
                                startActivity(intent);
                            }
                        });

                    }

                    @Override
                    public void onPermissionDenied(PermissionDeniedResponse permissionDeniedResponse) {
                        Toast.makeText(MainActivity.this, "Permission denied", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onPermissionRationaleShouldBeShown(PermissionRequest permissionRequest, PermissionToken permissionToken) {
                        permissionToken.continuePermissionRequest();
                    }
                })
                .check();
    }

    private ArrayList<File> fetchSongsFromMediaStore() {
        ArrayList<File> songsList = new ArrayList<>();

        String[] projection = {
                MediaStore.Audio.Media.DATA
        };

        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";

        Cursor cursor = getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                null
        );

        if (cursor != null) {
            int dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA);
            while (cursor.moveToNext()) {

                String path = cursor.getString(dataColumn);
                File file = new File(path);
                if (file.exists() && path.endsWith(".mp3")) {
                    songsList.add(file);
                }
            }
            cursor.close();
        }

        return songsList;
    }
}