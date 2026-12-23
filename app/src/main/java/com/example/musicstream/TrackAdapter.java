package com.example.musicstream;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Set;

public class TrackAdapter extends RecyclerView.Adapter<TrackAdapter.TrackViewHolder> {

    public interface OnTrackActionListener {
        void onTrackClick(Track track);
        void onFavClick(Track track);
    }

    private final List<Track> tracks;
    private final Set<String> favoriteUrls;
    private final OnTrackActionListener listener;
    private String playingUrl = "";

    public TrackAdapter(List<Track> tracks, Set<String> favoriteUrls, OnTrackActionListener listener) {
        this.tracks = tracks;
        this.favoriteUrls = favoriteUrls;
        this.listener = listener;
    }

    public void setPlayingUrl(String url) {
        this.playingUrl = url == null ? "" : url;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TrackViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_track, parent, false);
        return new TrackViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TrackViewHolder holder, int position) {
        Track t = tracks.get(position);
        holder.title.setText(t.getTitle());
        holder.artist.setText(t.getArtist());

        boolean isPlaying = t.getAudioUrl() != null && t.getAudioUrl().equals(playingUrl);
        holder.title.setTextColor(isPlaying
                ? ContextCompat.getColor(holder.itemView.getContext(), R.color.accent)
                : Color.WHITE);

        boolean isFav = t.getAudioUrl() != null && favoriteUrls.contains(t.getAudioUrl());
        holder.btnFav.setText(isFav ? "❤️" : "🤍");

        Glide.with(holder.cover.getContext())
                .load(t.getCoverUrl())
                .placeholder(R.color.bg_dark)
                .into(holder.cover);

        holder.itemView.setOnClickListener(v -> listener.onTrackClick(t));
        holder.btnFav.setOnClickListener(v -> listener.onFavClick(t));
    }

    @Override
    public int getItemCount() {
        return tracks.size();
    }

    static class TrackViewHolder extends RecyclerView.ViewHolder {
        ImageView cover;
        TextView title, artist, btnFav;

        TrackViewHolder(@NonNull View itemView) {
            super(itemView);
            cover = itemView.findViewById(R.id.trackCover);
            title = itemView.findViewById(R.id.trackTitle);
            artist = itemView.findViewById(R.id.trackArtist);
            btnFav = itemView.findViewById(R.id.btnFav);
        }
    }
}
