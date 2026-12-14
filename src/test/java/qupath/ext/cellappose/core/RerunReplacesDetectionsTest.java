package qupath.ext.cellappose.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import qupath.lib.objects.PathObject;
import qupath.lib.objects.PathObjects;
import qupath.lib.objects.hierarchy.PathObjectHierarchy;
import qupath.lib.regions.ImagePlane;
import qupath.lib.roi.ROIs;

/** A second run on the same parent replaces the first run's objects; the user's annotations stay. */
class RerunReplacesDetectionsTest {

    private static List<PathObject> detections(int n, boolean cells) {
        List<PathObject> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            var roi = ROIs.createRectangleROI(10 + 20 * i, 10, 8, 8, ImagePlane.getDefaultPlane());
            out.add(cells ? PathObjects.createCellObject(roi, roi, null) : PathObjects.createDetectionObject(roi));
        }
        return out;
    }

    @Test
    void aSecondRunReplacesTheFirstRunsDetectionsAndKeepsAnnotations() {
        var hierarchy = new PathObjectHierarchy();
        PathObject parent = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(0, 0, 500, 500, ImagePlane.getDefaultPlane()));
        PathObject drawn = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(200, 200, 50, 50, ImagePlane.getDefaultPlane()));
        hierarchy.addObject(parent);
        parent.addChildObjects(List.of(drawn));

        AtomicInteger events = new AtomicInteger();
        hierarchy.addListener(e -> events.incrementAndGet());

        Cellpose2D.addToParent(parent, detections(3, false), true);
        List<PathObject> second = detections(4, true);
        assertThat(Cellpose2D.addToParent(parent, second, true)).isEqualTo(3);

        assertThat(parent.getChildObjects().stream().filter(PathObject::isDetection))
                .containsExactlyInAnyOrderElementsOf(second);
        assertThat(parent.getChildObjects()).contains(drawn);
        // detectObjects fires the one hierarchy event itself, after all parents.
        assertThat(events.get()).isZero();
    }

    @Test
    void aRunThatFindsNothingStillRemovesTheEarlierDetections() {
        PathObject parent = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(0, 0, 500, 500, ImagePlane.getDefaultPlane()));
        Cellpose2D.addToParent(parent, detections(3, false), true);
        Cellpose2D.addToParent(parent, List.of(), true);
        assertThat(parent.getChildObjects()).isEmpty();
    }

    @Test
    void annotationOutputRemovesNothing() {
        PathObject parent = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(0, 0, 500, 500, ImagePlane.getDefaultPlane()));
        Cellpose2D.addToParent(parent, detections(3, false), true);
        PathObject made =
                PathObjects.createAnnotationObject(ROIs.createRectangleROI(5, 5, 8, 8, ImagePlane.getDefaultPlane()));
        assertThat(Cellpose2D.addToParent(parent, List.of(made), false)).isZero();
        assertThat(parent.getChildObjects()).hasSize(4);
    }

    @Test
    void theWholeImageAnnotationOfAnEarlierRunIsFound() {
        var hierarchy = new PathObjectHierarchy();
        PathObject partial = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(0, 0, 300, 199, ImagePlane.getDefaultPlane()));
        PathObject ellipse =
                PathObjects.createAnnotationObject(ROIs.createEllipseROI(0, 0, 300, 200, ImagePlane.getDefaultPlane()));
        hierarchy.addObject(partial);
        hierarchy.addObject(ellipse);
        assertThat(Cellpose2D.findWholeImageAnnotation(hierarchy, 300, 200)).isNull();

        PathObject whole = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(0, 0, 300, 200, ImagePlane.getDefaultPlane()));
        hierarchy.addObject(whole);
        assertThat(Cellpose2D.findWholeImageAnnotation(hierarchy, 300, 200)).isSameAs(whole);
    }
}
