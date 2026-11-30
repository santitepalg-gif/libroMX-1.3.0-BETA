package com.libromx.client;

import com.libromx.data.BookData;
import com.libromx.data.Progress;

public final class ClientData {
    public static BookData data = new BookData();
    public static Progress progress = new Progress();
    public static boolean admin = false;

    private ClientData() {
    }
}
