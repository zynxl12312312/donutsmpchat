package dev.chatgiveaway;

import io.github.jwdeveloper.tiktok.TikTokLive;
import io.github.jwdeveloper.tiktok.live.LiveClient;

/** Reads a TikTok LIVE chat on a background thread. */
public class TikTokChat {
    public interface Listener {
        void comment(String chatter, String text);
        void viewers(int count);
        void status(String message);
    }

    private volatile boolean closed;
    private volatile LiveClient client;

    public TikTokChat(String channel, Listener listener) {
        Thread t = new Thread(() -> {
            try {
                client = TikTokLive.newClient(channel)
                    .configure(s -> s.setPrintToConsole(false))
                    .onConnected((c, e) -> {
                        if (closed) c.disconnect(); else listener.status("Connected to @" + channel);
                    })
                    .onComment((c, e) -> {
                        if (!closed) listener.comment(e.getUser().getName(), e.getText());
                    })
                    .onRoomInfo((c, e) -> {
                        if (!closed) listener.viewers(e.getRoomInfo().getViewersCount());
                    })
                    .onDisconnected((c, e) -> {
                        if (!closed) listener.status("TikTok chat disconnected. Use stop, then start.");
                    })
                    .onError((c, e) -> {
                        if (!closed) listener.status("TikTok error: " + e.getException().getMessage());
                    })
                    .build();
                if (!closed) client.connect();
            } catch (Throwable e) {
                if (!closed) listener.status("Could not connect (is the stream live?): " + e.getMessage());
            }
        }, "chatgiveaway-tiktok");
        t.setDaemon(true);
        t.start();
    }

    public void close() {
        closed = true;
        Thread t = new Thread(() -> {
            try {
                if (client != null) client.disconnect();
            } catch (Throwable ignored) {
            }
        });
        t.setDaemon(true);
        t.start();
    }
}
