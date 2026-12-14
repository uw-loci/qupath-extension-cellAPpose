package qupath.ext.cellappose.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import org.junit.jupiter.api.Test;
import qupath.lib.images.servers.PixelCalibration;
import qupath.lib.objects.PathObject;
import qupath.lib.regions.ImagePlane;
import qupath.lib.roi.ROIs;
import qupath.lib.roi.interfaces.ROI;

/** Cell expansion is given in um and applied in full-resolution pixels of the image. */
class CellExpansionTest {

    private static final ROI NUCLEUS = ROIs.createRectangleROI(1000, 1000, 10, 10, ImagePlane.getDefaultPlane());
    private static final ROI PARENT = ROIs.createRectangleROI(0, 0, 5000, 5000, ImagePlane.getDefaultPlane());

    private static Cellpose2D cells(double expansionUm, double processingPixelSizeUm) {
        return Cellpose2D.builder(CellposeModelFamily.CP4)
                .pixelSize(processingPixelSizeUm)
                .cellExpansion(expansionUm)
                .constrainToParent(false)
                .createCells()
                .build();
    }

    private static PixelCalibration calibrated(double pixelSizeUm) {
        return new PixelCalibration.Builder()
                .pixelSizeMicrons(pixelSizeUm, pixelSizeUm)
                .build();
    }

    /** Width in full-resolution pixels of the one cell made from the 10 px nucleus. */
    private static double cellWidthPx(Cellpose2D detector, PixelCalibration cal) {
        List<PathObject> out = detector.buildObjects(List.of(NUCLEUS), PARENT, cal);
        assertThat(out).hasSize(1);
        return out.get(0).getROI().getBoundsWidth();
    }

    @Test
    void fiveMicronsAtQuarterMicronPixelsIsTwentyPixelsEachSide() {
        // Processing at 0.5 um/px (downsample 2) must not change the expansion.
        assertThat(cellWidthPx(cells(5.0, 0.5), calibrated(0.25))).isCloseTo(10 + 2 * 20, within(0.5));
    }

    @Test
    void fiveMicronsAtHalfMicronPixelsIsTenPixelsEachSide() {
        assertThat(cellWidthPx(cells(5.0, 0.5), calibrated(0.5))).isCloseTo(10 + 2 * 10, within(0.5));
        // Same image, coarser processing resolution: same cells.
        assertThat(cellWidthPx(cells(5.0, 2.0), calibrated(0.5))).isCloseTo(10 + 2 * 10, within(0.5));
    }

    @Test
    void micronsAreDividedByTheImagePixelSize() {
        assertThat(Cellpose2D.micronsToFullResolutionPixels(5.0, calibrated(0.25)))
                .isEqualTo(20.0);
        assertThat(Cellpose2D.micronsToFullResolutionPixels(5.0, calibrated(0.5)))
                .isEqualTo(10.0);
    }

    @Test
    void anUncalibratedImageRefusesCellExpansion() {
        assertThatThrownBy(() ->
                        cells(5.0, 0.5).buildObjects(List.of(NUCLEUS), PARENT, PixelCalibration.getDefaultInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pixel size");
    }

    @Test
    void anUncalibratedImageStillGivesDetectionsAndCellsWithoutExpansion() {
        PixelCalibration none = PixelCalibration.getDefaultInstance();
        assertThat(cells(0.0, 0.5).buildObjects(List.of(NUCLEUS), PARENT, none)).hasSize(1);
        Cellpose2D detections = Cellpose2D.builder(CellposeModelFamily.CP4)
                .cellExpansion(5.0)
                .createDetections()
                .build();
        assertThat(detections.buildObjects(List.of(NUCLEUS), PARENT, none)).hasSize(1);
    }
}
