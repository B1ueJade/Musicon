package com.example.musicon;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class MySongsActivity extends AppCompatActivity {
    private ListView listView;
    private ArrayList<File> favoriteSongs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_my_songs);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        listView = findViewById(R.id.listView);
        favoriteSongs = loadFavoriteSongs();

        if (favoriteSongs.isEmpty()) {
            Toast.makeText(this, "No favorite songs. Please add from All Songs.", Toast.LENGTH_LONG).show();
            return;
        }

        String[] items = new String[favoriteSongs.size()];
        for (int i = 0; i < favoriteSongs.size(); i++) {
            items[i] = favoriteSongs.get(i).getName().replace(".mp3", "");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Intent intent = new Intent(MySongsActivity.this, PlaySong.class);
            ArrayList<String> songPaths = new ArrayList<>();
            for (File file : favoriteSongs) {
                songPaths.add(file.getAbsolutePath());
            }
            intent.putStringArrayListExtra("songList", songPaths);
            intent.putExtra("currentSong", favoriteSongs.get(position).getName());
            intent.putExtra("position", position);
            startActivity(intent);
        });

//        listView.setOnItemLongClickListener((parent, view, position, id) -> {
//            File songToRemove = favoriteSongs.get(position);
//            favoriteSongs.remove(position); // Remove from the local list
//
//            // Update SharedPreferences
//            SharedPreferences prefs = getSharedPreferences("favorites", Context.MODE_PRIVATE);
//            Set<String> pathSet = prefs.getStringSet("paths", new HashSet<>());
//            pathSet.remove(songToRemove.getAbsolutePath());
//            prefs.edit().putStringSet("paths", pathSet).apply();
//
//            // Refresh the list
//            String[] updatedItems = new String[favoriteSongs.size()];
//            for (int i = 0; i < favoriteSongs.size(); i++) {
//                updatedItems[i] = favoriteSongs.get(i).getName().replace(".mp3", "");
//            }
//            ArrayAdapter<String> newAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, updatedItems);
//            listView.setAdapter(newAdapter);
//
//            Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show();
//            return true; // signals the long-click was handled
//        });

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            File songToRemove = favoriteSongs.get(position);
            String songName = songToRemove.getName().replace(".mp3", "");

            new androidx.appcompat.app.AlertDialog.Builder(MySongsActivity.this)
                    .setTitle("Remove Song")
                    .setMessage("Are you sure you want to remove \"" + songName + "\" from your favorites?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        // Remove from local list
                        favoriteSongs.remove(position);

                        // Update SharedPreferences
                        SharedPreferences prefs = getSharedPreferences("favorites", Context.MODE_PRIVATE);
                        Set<String> pathSet = new HashSet<>(prefs.getStringSet("paths", new HashSet<>()));
                        pathSet.remove(songToRemove.getAbsolutePath());
                        prefs.edit().putStringSet("paths", pathSet).apply();

                        // Refresh the list
                        String[] updatedItems = new String[favoriteSongs.size()];
                        for (int i = 0; i < favoriteSongs.size(); i++) {
                            updatedItems[i] = favoriteSongs.get(i).getName().replace(".mp3", "");
                        }
                        ArrayAdapter<String> newAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, updatedItems);
                        listView.setAdapter(newAdapter);

                        Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();

            return true; // indicate long click was handled
        });

    }

    private ArrayList<File> loadFavoriteSongs() {
        SharedPreferences prefs = getSharedPreferences("favorites", Context.MODE_PRIVATE);
        Set<String> pathSet = prefs.getStringSet("paths", new HashSet<>());
        ArrayList<File> songs = new ArrayList<>();
        for (String path : pathSet) {
            File file = new File(path);
            if (file.exists()) songs.add(file);
        }
        return songs;
    }
}