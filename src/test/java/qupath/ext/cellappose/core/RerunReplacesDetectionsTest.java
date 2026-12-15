package qupath.ext.cellappose.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import qupath.ext.cellappose.core.CellposeParameters.OutputType;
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

        Cellpose2D.addToParent(parent, detections(3, false), OutputType.DETECTIONS, true);
        List<PathObject> second = detections(4, true);
        assertThat(Cellpose2D.addToParent(parent, second, OutputType.CELLS, true))
                .isEqualTo(3);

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
        Cellpose2D.addToParent(parent, detections(3, false), OutputType.DETECTIONS, true);
        Cellpose2D.addToParent(parent, List.of(), OutputType.DETECTIONS, true);
        assertThat(parent.getChildObjects()).isEmpty();
    }

    /** Annotations as a run adds them: tagged with a run id. */
    private static List<PathObject> runAnnotations(int n, String runId) {
        List<PathObject> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            PathObject a = PathObjects.createAnnotationObject(
                    ROIs.createRectangleROI(10 + 20 * i, 40, 8, 8, ImagePlane.getDefaultPlane()));
            a.getMetadata().put(Cellpose2D.RUN_ID_KEY, runId);
            out.add(a);
        }
        return out;
    }

    private static PathObject parentWithADrawnAnnotationAndDetections(PathObject drawn) {
        PathObject parent = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(0, 0, 500, 500, ImagePlane.getDefaultPlane()));
        parent.addChildObjects(List.of(drawn));
        parent.addChildObjects(detections(2, false));
        return parent;
    }

    @Test
    void aSecondAnnotationRunReplacesOnlyTheAnnotationsOfEarlierRuns() {
        PathObject drawn = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(200, 200, 50, 50, ImagePlane.getDefaultPlane()));
        PathObject parent = parentWithADrawnAnnotationAndDetections(drawn);
        parent.getMetadata().put(Cellpose2D.RUN_ID_KEY, "parent-is-itself-a-cellpose-annotation");

        Cellpose2D.addToParent(parent, runAnnotations(3, "run-1"), OutputType.ANNOTATIONS, true);
        assertThat(Cellpose2D.earlierRunAnnotations(parent)).hasSize(3);
        List<PathObject> second = runAnnotations(4, "run-2");
        assertThat(Cellpose2D.addToParent(parent, second, OutputType.ANNOTATIONS, true))
                .isEqualTo(3);

        assertThat(parent.getChildObjects().stream().filter(PathObject::isAnnotation))
                .containsExactlyInAnyOrderElementsOf(concat(second, drawn));
        // Detections under the parent are not this run's business.
        assertThat(parent.getChildObjects().stream().filter(PathObject::isDetection))
                .hasSize(2);
    }

    @Test
    void keepingEarlierAnnotationsStacksAsBefore() {
        PathObject drawn = PathObjects.createAnnotationObject(
                ROIs.createRectangleROI(200, 200, 50, 50, ImagePlane.getDefaultPlane()));
        PathObject parent = parentWithADrawnAnnotationAndDetections(drawn);

        Cellpose2D.addToParent(parent, runAnnotations(3, "run-1"), OutputType.ANNOTATIONS, false);
        assertThat(Cellpose2D.addToParent(parent, runAnnotations(4, "run-2"), OutputType.ANNOTATIONS, false))
                .isZero();
        assertThat(parent.getChildObjects().stream().filter(PathObject::isAnnotation))
                .hasSize(1 + 3 + 4);
        assertThat(parent.getChildObjects().stream().filter(PathObject::isDetection))
                .hasSize(2);
    }

    private static List<PathObject> concat(List<PathObject> list, PathObject one) {
        List<PathObject> out = new ArrayList<>(list);
        out.add(one);
        return out;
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
