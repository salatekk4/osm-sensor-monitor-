package ru.miet.osmsensors.view;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import org.jxmapviewer.JXMapKit;
import org.jxmapviewer.cache.FileBasedLocalCache;
import org.jxmapviewer.OSMTileFactoryInfo;
import org.jxmapviewer.viewer.DefaultTileFactory;
import org.jxmapviewer.viewer.GeoPosition;

public class MapLoader {
    private static final String DEFAULT_TILES = "https://tile.openstreetmap.org";
    private final JXMapKit mapKit = new JXMapKit();
    private final DefaultTileFactory tileFactory;

    public MapLoader() {
        String tileUrl = System.getProperty("osm.tiles.baseUrl", DEFAULT_TILES);
        tileFactory = new DefaultTileFactory(new OSMTileFactoryInfo("OpenStreetMap", tileUrl));
        if (DEFAULT_TILES.equals(tileUrl)) {
            tileFactory.setLocalCache(new TileCache(Path.of("cache", "osm-tiles").toFile()));
        }
        tileFactory.setUserAgent("OSMSensorMonitor/1.0 (+https://github.com/salatekk4/osm-sensor-monitor-)");
        tileFactory.setThreadPoolSize(4);
        mapKit.setTileFactory(tileFactory);
        mapKit.setZoomSliderVisible(true);
        mapKit.setZoomButtonsVisible(true);
        mapKit.setMiniMapVisible(false);
        mapKit.getMainMap().setHorizontalWrapped(false);
        mapKit.getMainMap().setInfiniteMapRendering(false);
        mapKit.setZoom(11);
        mapKit.setAddressLocation(new GeoPosition(55.75, 37.62));
    }

    public JXMapKit getMapKit() { return mapKit; }

    public void dispose() { tileFactory.dispose(); }

    /** JXMapViewer передаёт поток тайла без HTTP-заголовков. Храним тайл 7 суток. */
    private static class TileCache extends FileBasedLocalCache {
        private static final Duration TTL = Duration.ofDays(7);

        TileCache(File directory) { super(directory, false); }

        @Override public InputStream get(URL url) {
            File tile = getLocalFile(url);
            if (Instant.ofEpochMilli(tile.lastModified()).isBefore(Instant.now().minus(TTL))) return null;
            return super.get(url);
        }

        @Override public void put(URL url, InputStream data) throws IOException {
            Path target = getLocalFile(url).toPath();
            Files.createDirectories(target.getParent());
            Path temporary = Files.createTempFile(target.getParent(), "tile-", ".tmp");
            try {
                Files.copy(data, temporary, StandardCopyOption.REPLACE_EXISTING);
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
    }
}
