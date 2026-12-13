package qupath.ext.cellappose.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.util.Collection;
import org.junit.jupiter.api.Test;
import qupath.lib.images.servers.WrappedBufferedImageServer;
import qupath.lib.regions.ImagePlane;
import qupath.lib.regions.RegionRequest;
import qupath.lib.roi.ROIs;
import qupath.lib.roi.interfaces.ROI;

/** Every tile of a parent object is read, even where the parent reaches past the image. */
class CellposeTileReadTest {

    private static final int W = 300;
    private static final int H = 200;

    private static WrappedBufferedImageServer image() {
        var img = new BufferedImage(W, H, BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) img.getRaster().setSample(x, y, 0, 1 + (x + y) % 250);
        return new WrappedBufferedImageServer("img", img);
    }

    private static int readAll(WrappedBufferedImageServer server, ROI parent, double ds) throws Exception {
        Collection<? extends ROI> tiles = Cellpose2D.tilesFor(parent, 128, 16);
        int overhanging = 0;
        for (ROI tile : tiles) {
            RegionRequest req = Cellpose2D.tileRequest(server, tile, ds);
            if (req.getMaxX() > W || req.getMaxY() > H) overhanging++;
            BufferedImage img = Cellpose2D.readTile(server, req);
            assertThat(img.getWidth()).isEqualTo((int) Math.max(1, Math.round(req.getWidth() / ds)));
            assertThat(img.getHeight()).isEqualTo((int) Math.max(1, Math.round(req.getHeight() / ds)));
        }
        return overhanging;
    }

    @Test
    void aParentReachingPastTheImageIsReadWithZerosOutside() throws Exception {
        var server = image();
        // As an imported or scripted annotation can be: 60 px past the right edge, 40 px past the bottom.
        ROI parent = ROIs.createRectangleROI(100, 50, 260, 190, ImagePlane.getDefaultPlane());
        assertThat(Cellpose2D.tilesFor(parent, 128, 16)).hasSizeGreaterThan(1);
        assertThat(readAll(server, parent, 1.0)).isGreaterThan(0);

        RegionRequest corner = RegionRequest.createInstance(server.getPath(), 1.0, 250, 150, 90, 90);
        BufferedImage img = Cellpose2D.readTile(server, corner);
        assertThat(img.getRaster().getSample(10, 10, 0)).isEqualTo(1 + (260 + 160) % 250);
        assertThat(img.getRaster().getSamples(50, 0, 40, 90, 0, (int[]) null)).containsOnly(0);
    }

    @Test
    void aParentWithFractionalBoundsAtTheEdgeIsRead() throws Exception {
        var server = image();
        // One tile, ending at the image edge: round(160.5) + round(139.5) = 161 + 140 = 301, one past 300.
        ROI parent = ROIs.createRectangleROI(W - 139.5, 5, 139.5, 190, ImagePlane.getDefaultPlane());
        assertThat(readAll(server, parent, 1.0)).isGreaterThan(0);
        assertThat(readAll(server, parent, 2.0)).isGreaterThan(0);
    }
}
