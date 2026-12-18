package qupath.ext.cellappose.core;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import qupath.lib.images.servers.ImageServer;
import qupath.lib.images.servers.ImageServerMetadata;
import qupath.lib.images.servers.WrappedBufferedImageServer;

/** The processing resolution is applied when the image has a pixel size, and said to be skipped when it has none. */
class ProcessingResolutionTest {

    private final Logger log = (Logger) LoggerFactory.getLogger(Cellpose2D.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @BeforeEach
    void attach() {
        appender.start();
        log.addAppender(appender);
    }

    @AfterEach
    void detach() {
        log.detachAppender(appender);
    }

    private static ImageServer<BufferedImage> image(double pixelSizeUm) {
        var server = new WrappedBufferedImageServer("img", new BufferedImage(64, 64, BufferedImage.TYPE_BYTE_GRAY));
        if (pixelSizeUm > 0) {
            server.setMetadata(new ImageServerMetadata.Builder(server.getMetadata())
                    .pixelSizeMicrons(pixelSizeUm, pixelSizeUm)
                    .build());
        }
        return server;
    }

    private static Cellpose2D detector(double processingPixelSizeUm) {
        return Cellpose2D.builder(CellposeModelFamily.CP4)
                .pixelSize(processingPixelSizeUm)
                .build();
    }

    private List<String> warnings() {
        return appender.list.stream()
                .filter(e -> e.getLevel() == Level.WARN)
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
    }

    @Test
    void aCalibratedImageIsReadAtTheRequestedResolutionWithNoWarning() {
        assertThat(detector(0.5).resolveDownsample(image(0.25))).isEqualTo(2.0);
        assertThat(detector(0.5).processingResolutionWarning(image(0.25))).isNull();
        assertThat(warnings()).isEmpty();
    }

    @Test
    void anImageWithNoPixelSizeRunsAtFullResolutionAndSaysSo() {
        assertThat(detector(0.5).resolveDownsample(image(0))).isEqualTo(1.0);
        assertThat(warnings())
                .anySatisfy(w -> assertThat(w).contains("no pixel size").contains("0.5"));
        assertThat(detector(0.5).processingResolutionWarning(image(0)))
                .contains("no pixel size")
                .contains("full resolution");
    }

    @Test
    void fullResolutionByRequestIsNotAWarning() {
        assertThat(detector(0).resolveDownsample(image(0))).isEqualTo(1.0);
        assertThat(detector(0).processingResolutionWarning(image(0))).isNull();
        assertThat(warnings()).isEmpty();
    }
}
