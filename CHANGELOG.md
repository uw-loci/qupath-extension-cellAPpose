# Changelog

Changes to the CellAPpose extension that a user or a script can notice.

## Unreleased

### Read before upgrading

- **Scripts with `createAnnotations()` now replace the annotations of earlier runs.** A run
  first removes the annotations that earlier CellAPpose runs added directly inside the same
  parent (those carrying `cellappose:run_id`), so repeating a batch script gives the same
  result instead of a second set stacked on the first. Add `.replaceEarlierAnnotations(false)`
  to a script that relied on the sets accumulating. Annotations you drew are never removed.

### Changed

- With **Annotations** output, the dialog asks before a run when the parent already holds
  annotations from an earlier run: Replace, Keep and add, or Cancel. The question gives the
  count. The script recorded in the Workflow tab writes the choice out as
  `.replaceEarlierAnnotations(true)` or `(false)`.

### Fixed

- **An image with no pixel size** is still read at full resolution, but the run now says so: a
  warning in the log, and from the dialog a notification, naming the processing resolution that
  could not be applied. Before, nothing was said.
- **Cell expansion** in um is converted with the image's pixel size, not the processing
  resolution; cells were too small whenever the two differed. An image with no pixel size now
  stops with a message when Cells output has an expansion above 0.
- **Running again** with Detections or Cells output replaces the detections already inside the
  parent instead of adding a second set, and a second "Whole image" run reuses the existing
  whole-image annotation.
