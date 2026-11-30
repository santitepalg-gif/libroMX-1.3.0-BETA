package com.libromx.client;

/** Pantallas que se redibujan cuando llegan datos nuevos del servidor. */
public interface Refreshable {
    void onData();
}
