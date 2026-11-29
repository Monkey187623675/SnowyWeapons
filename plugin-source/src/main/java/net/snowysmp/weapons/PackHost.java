package net.snowysmp.weapons;

import com.sun.net.httpserver.HttpServer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

/** Hosts the bundled resource pack over HTTP and sends it to players. */
public final class PackHost {
    private static final UUID PACK_ID = UUID.nameUUIDFromBytes("snowyweapons-pack".getBytes());
    private final SnowyWeapons pl;
    private HttpServer server;
    private byte[] packBytes;
    private byte[] sha1;
    private String url;

    public PackHost(SnowyWeapons pl) { this.pl = pl; }

    public void start() {
        var cfg = pl.getConfig();
        if (!cfg.getBoolean("resource-pack.enabled", true)) return;
        try (InputStream in = pl.getResource("SnowyWeaponsPack.zip")) {
            if (in == null) { pl.getLogger().warning("Bundled resource pack missing from jar."); return; }
            packBytes = in.readAllBytes();
            sha1 = MessageDigest.getInstance("SHA-1").digest(packBytes);
        } catch (Exception e) { pl.getLogger().warning("Could not read bundled pack: " + e.getMessage()); return; }

        if (cfg.getBoolean("resource-pack.host.enabled", true)) {
            int port = cfg.getInt("resource-pack.host.port", 8765);
            String addr = cfg.getString("resource-pack.host.public-address", "");
            if (addr == null || addr.isBlank()) {
                pl.getLogger().warning("resource-pack.host.public-address is empty in config.yml - set it to your server's public IP/domain so players can download the pack.");
                addr = "127.0.0.1";
            }
            try {
                server = HttpServer.create(new InetSocketAddress(port), 0);
                server.createContext("/pack.zip", ex -> {
                    ex.getResponseHeaders().add("Content-Type", "application/zip");
                    ex.sendResponseHeaders(200, packBytes.length);
                    try (OutputStream os = ex.getResponseBody()) { os.write(packBytes); }
                });
                server.start();
                url = "http://" + addr + ":" + port + "/pack.zip";
                pl.getLogger().info("Resource pack hosted at " + url);
            } catch (Exception e) {
                pl.getLogger().warning("Could not start pack web server on port " + port + ": " + e.getMessage());
            }
        } else {
            url = cfg.getString("resource-pack.url", "");
            String h = cfg.getString("resource-pack.sha1", "");
            if (h != null && !h.isBlank()) sha1 = HexFormat.of().parseHex(h.trim());
        }
    }

    public void stop() { if (server != null) server.stop(0); }

    public void send(Player p) {
        if (url == null || url.isBlank()) return;
        boolean force = pl.getConfig().getBoolean("resource-pack.force", false);
        p.setResourcePack(PACK_ID, url, sha1, Component.text("Snowy SMP weapon textures"), force);
    }
}
