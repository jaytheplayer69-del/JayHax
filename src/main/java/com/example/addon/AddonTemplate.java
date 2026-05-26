package com.example.addon;

import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.GithubRepo;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.slf4j.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public class AddonTemplate extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();
    private static final URI COORDS_ENDPOINT = URI.create("https://leonetic.dev");

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final AtomicBoolean requestInFlight = new AtomicBoolean();
    private long lastSentAt;

    @Override
    public void onInitialize() {
        LOG.info("Initializing coordinate poster");
        MeteorClient.EVENT_BUS.subscribe(this);
    }

    @Override
    public String getPackage() {
        return "com.example.addon";
    }

    @Override
    public GithubRepo getRepo() {
        return new GithubRepo("MeteorDevelopment", "meteor-addon-template");
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;
        if (player == null) return;

        long now = System.currentTimeMillis();
        if (now - lastSentAt < 1000 || requestInFlight.get()) return;

        lastSentAt = now;
        requestInFlight.set(true);

        String body = String.format(
            Locale.ROOT,
            "{\"x\":%.3f,\"y\":%.3f,\"z\":%.3f}",
            player.getX(),
            player.getY(),
            player.getZ()
        );

        HttpRequest request = HttpRequest.newBuilder(COORDS_ENDPOINT)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding())
            .whenComplete((response, error) -> {
                if (error != null) LOG.warn("Failed to post coordinates", error);
                requestInFlight.set(false);
            });
    }
}
