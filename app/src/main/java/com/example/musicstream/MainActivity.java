package com.example.musicstream;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private TrackAdapter adapter;
    private final List<Track> allTracks = new ArrayList<>();
    private final List<Track> visibleTracks = new ArrayList<>();
    private final Set<String> favoriteUrls = new HashSet<>();
    private int currentIndex = -1;

    private boolean onlyFavorites = false;
    private boolean isShuffle = false;
    private boolean isRepeat = false;
    private String searchQuery = "";

    private ExoPlayer player;
    private TextView nowPlayingTitle, nowPlayingArtist, tvCurrentTime, tvTotalTime, btnFilterFav, btnShuffle, btnRepeat;
    private TextView fullTitle, fullArtist, fullCurrentTime, fullTotalTime;
    private ImageView nowPlayingCover, fullCover;
    private ImageButton btnPlayPause, fullPlayPause;
    private SeekBar seekBar, fullSeekBar;
    private LinearLayout fullPlayerOverlay;
    private SharedPreferences prefs;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updateProgress = new Runnable() {
        @Override
        public void run() {
            if (player != null && player.isPlaying()) {
                long duration = player.getDuration();
                long current = player.getCurrentPosition();
                if (duration > 0) {
                    seekBar.setMax((int) duration);
                    seekBar.setProgress((int) current);
                    fullSeekBar.setMax((int) duration);
                    fullSeekBar.setProgress((int) current);

                    String curStr = formatTime(current);
                    String totStr = formatTime(duration);
                    tvCurrentTime.setText(curStr);
                    tvTotalTime.setText(totStr);
                    fullCurrentTime.setText(curStr);
                    fullTotalTime.setText(totStr);
                }
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("music_prefs", MODE_PRIVATE);
        favoriteUrls.addAll(prefs.getStringSet("favs", new HashSet<>()));

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        EditText searchEdit = findViewById(R.id.searchEdit);
        nowPlayingTitle = findViewById(R.id.nowPlayingTitle);
        nowPlayingArtist = findViewById(R.id.nowPlayingArtist);
        nowPlayingCover = findViewById(R.id.nowPlayingCover);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        ImageButton btnPrev = findViewById(R.id.btnPrev);
        ImageButton btnNext = findViewById(R.id.btnNext);
        seekBar = findViewById(R.id.seekBar);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvTotalTime = findViewById(R.id.tvTotalTime);
        btnFilterFav = findViewById(R.id.btnFilterFav);
        btnShuffle = findViewById(R.id.btnShuffle);
        btnRepeat = findViewById(R.id.btnRepeat);
        TextView btnAddTrack = findViewById(R.id.btnAddTrack);

        LinearLayout playerPanel = findViewById(R.id.playerPanel);
        fullPlayerOverlay = findViewById(R.id.fullPlayerOverlay);
        TextView btnCloseFull = findViewById(R.id.btnCloseFull);
        fullCover = findViewById(R.id.fullCover);
        fullTitle = findViewById(R.id.fullTitle);
        fullArtist = findViewById(R.id.fullArtist);
        fullCurrentTime = findViewById(R.id.fullCurrentTime);
        fullTotalTime = findViewById(R.id.fullTotalTime);
        fullSeekBar = findViewById(R.id.fullSeekBar);
        fullPlayPause = findViewById(R.id.fullPlayPause);
        ImageButton fullPrev = findViewById(R.id.fullPrev);
        ImageButton fullNext = findViewById(R.id.fullNext);

        adapter = new TrackAdapter(visibleTracks, favoriteUrls, new TrackAdapter.OnTrackActionListener() {
            @Override public void onTrackClick(Track track) { playTrack(track); }
            @Override public void onFavClick(Track track) { toggleFavorite(track); }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        player = new ExoPlayer.Builder(this).build();
        player.addListener(new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                int icon = isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play;
                btnPlayPause.setImageResource(icon);
                fullPlayPause.setImageResource(icon);
            }

            @Override
            public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_ENDED) {
                    if (isRepeat && currentIndex >= 0 && currentIndex < visibleTracks.size()) {
                        playTrack(visibleTracks.get(currentIndex));
                    } else {
                        playNext();
                    }
                }
            }

            @Override
            public void onPlayerError(PlaybackException error) {
                Toast.makeText(MainActivity.this, "Ошибка аудио: проверьте ссылку", Toast.LENGTH_SHORT).show();
            }
        });

        View.OnClickListener togglePlayAction = v -> {
            if (player.isPlaying()) {
                player.pause();
            } else if (player.getMediaItemCount() > 0) {
                player.play();
            } else if (!visibleTracks.isEmpty()) {
                playTrack(visibleTracks.get(0));
            }
        };

        btnPlayPause.setOnClickListener(togglePlayAction);
        fullPlayPause.setOnClickListener(togglePlayAction);
        btnNext.setOnClickListener(v -> playNext());
        fullNext.setOnClickListener(v -> playNext());
        btnPrev.setOnClickListener(v -> playPrev());
        fullPrev.setOnClickListener(v -> playPrev());

        playerPanel.setOnClickListener(v -> fullPlayerOverlay.setVisibility(View.VISIBLE));
        btnCloseFull.setOnClickListener(v -> fullPlayerOverlay.setVisibility(View.GONE));
        btnAddTrack.setOnClickListener(v -> showAddTrackDialog());

        btnFilterFav.setOnClickListener(v -> {
            onlyFavorites = !onlyFavorites;
            btnFilterFav.setText(onlyFavorites ? "Любимые ❤️" : "Все треки");
            btnFilterFav.setTextColor(onlyFavorites
                    ? ContextCompat.getColor(this, R.color.accent)
                    : ContextCompat.getColor(this, R.color.text_primary));
            applyFilters();
        });

        btnShuffle.setOnClickListener(v -> {
            isShuffle = !isShuffle;
            btnShuffle.setAlpha(isShuffle ? 1.0f : 0.4f);
            Toast.makeText(this, isShuffle ? "Перемешивание включено" : "По порядку", Toast.LENGTH_SHORT).show();
        });

        btnRepeat.setOnClickListener(v -> {
            isRepeat = !isRepeat;
            btnRepeat.setAlpha(isRepeat ? 1.0f : 0.4f);
            Toast.makeText(this, isRepeat ? "Повтор трека включён" : "Повтор выключен", Toast.LENGTH_SHORT).show();
        });

        SeekBar.OnSeekBarChangeListener seekListener = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && player != null) {
                    player.seekTo(progress);
                    String curStr = formatTime(progress);
                    tvCurrentTime.setText(curStr);
                    fullCurrentTime.setText(curStr);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        };
        seekBar.setOnSeekBarChangeListener(seekListener);
        fullSeekBar.setOnSeekBarChangeListener(seekListener);

        searchEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString();
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        handler.post(updateProgress);
        loadTracksFromFirestore();
    }

    private void showAddTrackDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);

        EditText etTitle = new EditText(this);
        etTitle.setHint("Название трека");
        layout.addView(etTitle);

        EditText etArtist = new EditText(this);
        etArtist.setHint("Исполнитель");
        layout.addView(etArtist);
        EditText etUrl = new EditText(this);
        etUrl.setHint("Прямая ссылка на .mp3");
        etUrl.setText("https://soundhelix.com");
        layout.addView(etUrl);
        new AlertDialog.Builder(this)
                .setTitle("Добавить трек в облако")
                .setView(layout)
                .setPositiveButton("Сохранить", (dialog, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String artist = etArtist.getText().toString().trim();
                    String audioUrl = etUrl.getText().toString().trim();
                    if (title.isEmpty() || artist.isEmpty() || audioUrl.isEmpty()) {
                        Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Map<String, Object> data = new HashMap<>();
                    data.put("title", title);
                    data.put("artist", artist);
                    data.put("audioUrl", audioUrl);
                    data.put("coverUrl", "https://picsum.photos" + System.currentTimeMillis() + "/300");
                    FirebaseFirestore.getInstance().collection("tracks").add(data)
                            .addOnSuccessListener(doc -> {
                                Toast.makeText(this, "Трек добавлен в Firebase!", Toast.LENGTH_SHORT).show();
                                loadTracksFromFirestore();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Ошибка записи: проверьте Rules в Firebase", Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
    private void toggleFavorite(Track track) {
        String url = track.getAudioUrl();
        if (url == null) return;
        if (favoriteUrls.contains(url)) {
            favoriteUrls.remove(url);
        } else {
            favoriteUrls.add(url);
        }
        prefs.edit().putStringSet("favs", new HashSet<>(favoriteUrls)).apply();
        applyFilters();
    }
    private void loadTracksFromFirestore() {
        FirebaseFirestore.getInstance().collection("tracks").get()
                .addOnSuccessListener(snapshots -> {
                    allTracks.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        allTracks.add(doc.toObject(Track.class));
                    }
                    applyFilters();
                });
    }
    private void applyFilters() {
        visibleTracks.clear();
        String q = searchQuery == null ? "" : searchQuery.toLowerCase().trim();
        for (Track t : allTracks) {
            if (onlyFavorites && !favoriteUrls.contains(t.getAudioUrl())) {
                continue;
            }
            String title = t.getTitle() == null ? "" : t.getTitle().toLowerCase();
            String artist = t.getArtist() == null ? "" : t.getArtist().toLowerCase();
            if (q.isEmpty() || title.contains(q) || artist.contains(q)) {
                visibleTracks.add(t);
            }
        }
        adapter.notifyDataSetChanged();
    }
    private void playTrack(Track track) {
        if (track.getAudioUrl() == null || track.getAudioUrl().isEmpty()) return;
        currentIndex = visibleTracks.indexOf(track);
        nowPlayingTitle.setText(track.getTitle());
        nowPlayingArtist.setText(track.getArtist());
        fullTitle.setText(track.getTitle());
        fullArtist.setText(track.getArtist());
        adapter.setPlayingUrl(track.getAudioUrl());
        Glide.with(this).load(track.getCoverUrl()).placeholder(R.color.bg_dark).into(nowPlayingCover);
        Glide.with(this).load(track.getCoverUrl()).placeholder(R.color.surface).into(fullCover);
        player.setMediaItem(MediaItem.fromUri(Uri.parse(track.getAudioUrl())));
        player.prepare();
        player.play();
    }
    private void playNext() {
        if (visibleTracks.isEmpty()) return;
        int next = (isShuffle && visibleTracks.size() > 1)
                ? new Random().nextInt(visibleTracks.size())
                : (currentIndex + 1) % visibleTracks.size();
        playTrack(visibleTracks.get(next));
    }
    private void playPrev() {
        if (visibleTracks.isEmpty()) return;
        int prev = (currentIndex - 1 + visibleTracks.size()) % visibleTracks.size();
        playTrack(visibleTracks.get(prev));
    }
    private String formatTime(long ms) {
        long totalSeconds = ms / 1000;
        return String.format(Locale.getDefault(), "%02d:%02d", totalSeconds / 60, totalSeconds % 60);
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(updateProgress);
        if (player != null) {
            player.release();
            player = null;
        }
    }
}