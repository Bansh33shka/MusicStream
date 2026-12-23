package com.example.musicstream;

public class Track {
    private String title;
    private String artist;
    private String audioUrl;
    private String coverUrl;

    public Track() {} // обязательно для Firestore

    public Track(String title, String artist, String audioUrl, String coverUrl) {
        this.title = title;
        this.artist = artist;
        this.audioUrl = audioUrl;
        this.coverUrl = coverUrl;
    }

    public String getTitle() { return title; }
    public String getArtist() { return artist; }
    public String getAudioUrl() { return audioUrl; }
    public String getCoverUrl() { return coverUrl; }
}