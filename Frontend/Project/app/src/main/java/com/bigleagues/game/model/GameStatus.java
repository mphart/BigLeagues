package com.bigleagues.game.model;

public enum GameStatus {
    IN_PROGRESS(0),
    COMPLETED(1),
    SCHEDULED(2),
    CANCELLED(4);

    private int status;
    private GameStatus(int s){this.status = s;}
    public int getStatus(){return this.status;}
}
