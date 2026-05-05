package com.bigleagues.game.model;

public class GameStream {

    public long id;
    /** Identifier used for viewing/signaling (may mirror numeric id as a string). */
    public String streamId;

    public GameStream(long id, String streamId) {
        this.id = id;
        this.streamId = streamId;
    }
}
