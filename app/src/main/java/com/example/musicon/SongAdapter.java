package com.example.musicon;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

import java.io.File;
import java.util.*;

public class SongAdapter extends ArrayAdapter<File> {
    private Context context;
    private List<File> songs;
    private Set<String> favPaths;

    public SongAdapter(Context context, List<File> songs) {
        super(context, 0, songs);
        this.context = context;
        this.songs = songs;

        SharedPreferences prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE);
        favPaths = new HashSet<>(prefs.getStringSet("paths", new HashSet<>()));
    }

    private boolean showCheckboxes = false;

    public void setShowCheckboxes(boolean show) {
        this.showCheckboxes = show;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        File song = songs.get(position);

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_song, parent, false);
        }
        ((ViewGroup) convertView).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);

        TextView name = convertView.findViewById(R.id.songName);
        CheckBox checkBox = convertView.findViewById(R.id.favCheckBox);

        name.setText(song.getName().replace(".mp3", ""));

        // Load favorites from SharedPreferences
        SharedPreferences prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE);
        favPaths = new HashSet<>(prefs.getStringSet("paths", new HashSet<>()));

        boolean isFavorite = favPaths.contains(song.getAbsolutePath());
        checkBox.setChecked(isFavorite);
        checkBox.setButtonTintList(ColorStateList.valueOf(
                isFavorite ? Color.parseColor("#FF4081") : Color.BLACK
        ));

        checkBox.setVisibility(showCheckboxes ? View.VISIBLE : View.GONE);

        checkBox.setOnClickListener(v -> {
            Set<String> updatedFavs = new HashSet<>(prefs.getStringSet("paths", new HashSet<>()));
            String path = song.getAbsolutePath();

            boolean checked = checkBox.isChecked();
            if (checked) {
                updatedFavs.add(path);
                Toast.makeText(context, "Added to My Songs", Toast.LENGTH_SHORT).show();
            } else {
                updatedFavs.remove(path);
                Toast.makeText(context, "Removed from My Songs", Toast.LENGTH_SHORT).show();
            }

            prefs.edit().putStringSet("paths", updatedFavs).apply();
            favPaths = updatedFavs;
//            checkBox.setButtonTintList(ColorStateList.valueOf(
//                    checked ? Color.parseColor("#FF4081") : Color.BLACK
//            ));
        });

        // Long press to toggle favorite
//        convertView.setOnLongClickListener(v -> {
//            Set<String> updatedFavs = new HashSet<>(prefs.getStringSet("paths", new HashSet<>()));
//            String path = song.getAbsolutePath();
//            boolean isNowFavorite;
//
//            if (updatedFavs.contains(path)) {
//                updatedFavs.remove(path);
//                isNowFavorite = false;
//                Toast.makeText(context, "Removed from My Songs", Toast.LENGTH_SHORT).show();
//            } else {
//                updatedFavs.add(path);
//                isNowFavorite = true;
//                Toast.makeText(context, "Added to My Songs", Toast.LENGTH_SHORT).show();
//            }
//
//            prefs.edit().putStringSet("paths", updatedFavs).apply();
//            favPaths = updatedFavs;
//
//            checkBox.setChecked(isNowFavorite);
//            return true;
//        });

        return convertView;
    }
}
