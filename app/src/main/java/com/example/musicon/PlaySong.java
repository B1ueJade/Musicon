package com.example.musicon;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

public class PlaySong extends AppCompatActivity {
    TextView textView, currentTime, totalDuration;
    ImageView previous, play, next;
    ArrayList<File> songs;
    MediaPlayer mediaPlayer;
    String textContent;
    Thread updateSeek;
    SeekBar seekBar;
    int position;

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
//            NotificationManagerCompat.from(this).cancel(1);
        }
        if (updateSeek != null && updateSeek.isAlive()) {
            updateSeek.interrupt();
        }
        stopService(new Intent(this, MusicService.class));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_play_song);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

//        createNotificationChannel();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        cleanupAndExit();
                    }
        });

        textView = findViewById(R.id.textView);
        previous = findViewById(R.id.previous);
        play = findViewById(R.id.play);
        next = findViewById(R.id.next);
        seekBar = findViewById(R.id.seekBar);
        currentTime = findViewById(R.id.currentTime);
        totalDuration = findViewById(R.id.totalDuration);

        Intent intent = getIntent();
        Bundle bundle = intent.getExtras();

        ArrayList<String> pathList = getIntent().getStringArrayListExtra("songList");
        songs = new ArrayList<>();
        for (String path : pathList) {
            songs.add(new File(path));
        }

        textContent = intent.getStringExtra("currentSong");

        textView.setText(textContent);
//        to enable horizontal scroll of song name
        textView.setSelected(true);

        position = intent.getIntExtra("position", 0);

        playSongAtPosition(position);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {

            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (mediaPlayer != null) {
                    mediaPlayer.seekTo(seekBar.getProgress());
                }
            }
        });

        play.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mediaPlayer.isPlaying()) {
                    play.setImageResource(R.drawable.play);
                    mediaPlayer.pause();
                } else {
                    play.setImageResource(R.drawable.pause);
                    mediaPlayer.start();
                }
            }
        });

        previous.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                position = (position == 0) ? songs.size() - 1 : position - 1;
                playSongAtPosition(position);
            }
        });

        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                position = (position == songs.size() - 1) ? 0 : position + 1;
                playSongAtPosition(position);
            }
        });
    }

    private void playSongAtPosition(int pos) {
        position = pos;

        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
        }

        Uri uri = Uri.fromFile(songs.get(position));
        mediaPlayer = MediaPlayer.create(getApplicationContext(), uri);
        mediaPlayer.start();

//        foreground service for notifications
//        Intent serviceIntent = new Intent(this, MusicService.class);
//        serviceIntent.putExtra("songPath", songs.get(position).getAbsolutePath());
//        serviceIntent.putExtra("songName", songs.get(position).getName().replace(".mp3", ""));
//        startService(serviceIntent);

//        for notification
//        showNowPlayingNotification();

        textView.setText(songs.get(position).getName().replace(".mp3", ""));
        play.setImageResource(R.drawable.pause);
        seekBar.setMax(mediaPlayer.getDuration());
        currentTime.setText("00:00");

        // Set total duration
        totalDuration.setText(formatTime(mediaPlayer.getDuration()));

        // Auto next when current completes
        mediaPlayer.setOnCompletionListener(mp -> {
            position = (position == songs.size() - 1) ? 0 : position + 1;
            playSongAtPosition(position);
        });

        // Restart the seekbar thread
        if (updateSeek != null && updateSeek.isAlive()) {
            updateSeek.interrupt();
        }

        updateSeek = new Thread() {
            @Override
            public void run() {
                try {
                    while (mediaPlayer != null && mediaPlayer.isPlaying()) {
                        int currentPosition = mediaPlayer.getCurrentPosition();
                        // Update seekbar on the UI thread
                        runOnUiThread(() -> {
                            seekBar.setProgress(currentPosition);
                            currentTime.setText(formatTime(currentPosition));
                        });
                        sleep(800);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
        updateSeek.start();
    }

    private String formatTime(int millis) {
        return String.format("%02d:%02d",
                TimeUnit.MILLISECONDS.toMinutes(millis),
                TimeUnit.MILLISECONDS.toSeconds(millis) % 60);
    }

    private void cleanupAndExit() {
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (updateSeek != null && updateSeek.isAlive()) {
            updateSeek.interrupt();
        }
        finish();
    }

//    private void createNotificationChannel() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            NotificationChannel channel = new NotificationChannel(
//                    "music_channel",
//                    "Music Playback",
//                    NotificationManager.IMPORTANCE_LOW
//            );
//            NotificationManager manager = getSystemService(NotificationManager.class);
//            if (manager != null) {
//                manager.createNotificationChannel(channel);
//            }
//        }
//    }

//    @Override
//    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
//        if (requestCode == 1001) {
//            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
//                showNowPlayingNotification(); // create your own method to show notification
//            } else {
//                Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show();
//            }
//        }
//    }

//    private void showNowPlayingNotification() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
//                    != PackageManager.PERMISSION_GRANTED) {
//
//                ActivityCompat.requestPermissions(this,
//                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
//                        1001);
//                return;
//            }
//        }
//
//        String songName = songs.get(position).getName().replace(".mp3", "");
//
//        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "music_channel")
//                .setContentTitle("Now Playing")
//                .setContentText(songName)
//                .setSmallIcon(R.drawable.musiclogo) // use your own custom icon
//                .setPriority(NotificationCompat.PRIORITY_LOW)
//                .setOngoing(true)
//                .setOnlyAlertOnce(true);
//
//        NotificationManagerCompat.from(this).notify(1, builder.build());
//    }
}