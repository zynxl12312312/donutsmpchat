package dev.chatgiveaway;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class ChatGiveaway implements ClientModInitializer {
    private final Giveaway game = new Giveaway();
    private final Path saved = FabricLoader.getInstance().getConfigDir().resolve("chatgiveaway.txt");
    private String channel;
    private TikTokChat chat;

    @Override
    public void onInitializeClient() {
        try {
            if (Files.exists(saved)) channel = Parse.channel("@" + Files.readString(saved).trim());
        } catch (IOException ignored) {
        }

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("chatgiveaway", "widget"),
            (g, delta) -> Widget.render(g, game));

        // server messages only, so players typing "You paid ..." in chat do not count
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Parse.Payment p = Parse.payment(message.getString());
            if (p == null || game.winner == null) return;
            if (game.paid(p.name(), p.amount())) { say("Paid!"); announceNew(null); }
            else if (game.winner.equalsIgnoreCase(p.name())) say("That is less than the prize, still waiting.");
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(this::stop));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
            literal("chatgiveaway")
                .then(literal("start").then(argument("amount", StringArgumentType.word()).executes(c -> {
                    start(StringArgumentType.getString(c, "amount"));
                    return 1;
                })))
                .then(literal("stop").executes(c -> { stop(); say("Giveaway stopped."); return 1; }))
                .then(literal("skip").executes(c -> {
                    if (game.winner == null) say("There is no winner to skip.");
                    else { game.skip(); announceNew(null); }
                    return 1;
                }))
                .then(literal("test").then(argument("name", StringArgumentType.word()).executes(c -> {
                    String n = StringArgumentType.getString(c, "name");
                    join("test:" + n, "!join " + n);
                    return 1;
                })))
                .then(literal("link").then(argument("url", StringArgumentType.greedyString())
                    .executes(c -> link(StringArgumentType.getString(c, "url")))))
                // /chatgiveaway <link>
                .then(argument("link", StringArgumentType.greedyString())
                    .executes(c -> link(StringArgumentType.getString(c, "link"))))
        ));
    }

    private int link(String url) {
        String name = Parse.channel(url);
        if (name == null) {
            say("Use /chatgiveaway https://www.tiktok.com/@name/live");
            return 0;
        }
        channel = name;
        try {
            Files.writeString(saved, name);
        } catch (IOException e) {
            say("Could not save the link.");
        }
        if (game.running) { stop(); say("Giveaway stopped because the stream changed."); }
        say("Stream set to @" + name + ". Now use /chatgiveaway start <amount>");
        return 1;
    }

    private void start(String text) {
        double amount = Parse.money(text);
        if (amount < 0) { say("Example: /chatgiveaway start 5m"); return; }
        if (channel == null) { say("Set a stream first: /chatgiveaway <link>"); return; }
        if (game.running) { say("Already running. Use /chatgiveaway stop first."); return; }
        game.start(amount);
        final TikTokChat[] self = new TikTokChat[1];
        self[0] = new TikTokChat(channel, new TikTokChat.Listener() {
            // callbacks arrive on network threads, so hop to the client thread
            private void run(Runnable r) {
                Minecraft.getInstance().execute(() -> { if (chat == self[0]) r.run(); });
            }
            public void comment(String chatter, String msg) { run(() -> join(chatter, msg)); }
            public void viewers(int count) { run(() -> game.viewers = count); }
            public void status(String message) { run(() -> say(message)); }
        });
        chat = self[0];
        say("Giveaway of " + Parse.format(amount) + " started, connecting to @" + channel + "...");
    }

    private void stop() {
        game.stop();
        if (chat != null) chat.close();
        chat = null;
    }

    private void join(String chatter, String msg) {
        String before = game.winner;
        game.comment(chatter, msg);
        announceNew(before);
    }

    private void announceNew(String before) {
        if (game.winner != null && !game.winner.equals(before)) announce();
    }

    private void announce() {
        say("Winner: " + game.winner + " - pay with /pay " + game.winner + " "
            + Parse.format(game.prize).substring(1).toLowerCase());
    }

    private static void say(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal("§d[Giveaway] §f" + text), false);
    }
}
