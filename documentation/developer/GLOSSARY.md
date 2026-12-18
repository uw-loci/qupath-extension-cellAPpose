# CellAPpose developer glossary

One name per concept in new code, comments and docs. The project-wide rules are in
`agents/extension-team/shared/NAMING_AND_CONCEPTS.md` (QPSC monorepo); this file adds the terms
that are specific to CellAPpose and lists the names that must not change. The *replaces* column
lists spellings still found in the code; rename them only when the file is being changed for
another reason. Nothing in the last section is ever renamed.

## Terms

| Concept | Use | Replaces |
|---|---|---|
| Model family | `family` (`CellposeModelFamily.CP3`, `CP4`): which Cellpose generation runs, and so which Python environment | "model type", "version" |
| Compute variant | `variant` (`ComputeVariant.CPU`, `GPU`): which build of a family's environment is used. One environment per family and variant | "device", "backend" |
| Processing resolution | the pixel size in um/px the image is rescaled to before Cellpose sees it; `pixelSizeUm` in Java, `pixelSize(...)` only as the builder method | bare `pixelSize` |
| Image pixel size | the calibration of the image itself, read from QuPath; never assumed. Unknown stays unknown: the run then reads at full resolution and says so | "base pixel size" |
| Downsample | processing resolution divided by the image pixel size, never below 1 | "scale" |
| Diameter | expected object diameter in pixels **at the processing resolution**, not um; 0 means automatic | "size" |
| Cell expansion | distance in um a nucleus is grown to make a cell; converted with the image pixel size | "expansion px" |
| Length in um | `Um` suffix on our identifiers (`pixelSizeUm`, `distanceUm`); QuPath API names stay (`getAveragedPixelSizeMicrons`) | `...Microns`, bare names |
| Parent | the annotation (or temporary whole-image annotation) a run detects inside | "region", "ROI" |
| Tile | one square read from a parent and sent to Python; tile size and overlap are in full-resolution pixels | "patch" |
| Output type | `DETECTIONS`, `CELLS` or `ANNOTATIONS` (`CellposeParameters.OutputType`) | "object type" |
| Run id / params hash | `cellappose:run_id` is new for every run; `cellappose:params_hash` is the same for the same detection settings | "job id" |
| Canceled | `canceled` in prose, UI text and new identifiers | `cancelled` |

## Look-alikes that stay separate

| Pair | Difference |
|---|---|
| processing resolution / image pixel size | what the user asks for / what the image has. The first is a preference and a builder argument; the second is read from the image every run |
| family / built-in model name | `CP3` or `CP4` chooses the environment and script; `cyto3`, `nuclei` and the like choose weights inside the CP3 family |
| `useGpu` / compute variant | `useGpu` asks Cellpose to use a GPU in this run; the variant decides whether the environment has GPU packages at all |
| metadata / measurements on an object | all run settings are written as object metadata (strings); three of them are also written as numeric measurements |

## Never change

These are contracts with saved preferences, saved projects, users' scripts or the bundled Python.
A rename breaks one of them. Add to them, do not rename or remove.

- **Preference keys**, all created in `preferences/CellAPposePreferences` with the prefix
  `cellappose.`: `env.baseDir`, `env.variant`, `env.lastBuilt.cp3`, `env.lastBuilt.cp4`,
  `family`, `builtinModel`, `diameter`, `cellprob`, `flow`, `minSize`, `normalize`, `tileSize`,
  `tileOverlap`, `pixelSize`, `outputType`, `cellExpansion`, `constrainToParent`, `useGpu`,
  `channelSignature`, `cp3CellChannel`, `cp3NucleiChannel`, `cp4Channel1`, `cp4Channel2`,
  `cp4Channel3`. The stored values `CPU` / `GPU` (variant) and the output-type names are part of
  the contract. The shared key `appose.gpuDevice` belongs to `service/ApposeGpu`.
- **Object metadata keys** written to every created object (`Cellpose2D.stampProvenance`,
  `CellposeParameters.provenanceFields`): `cellappose:run_id`, `cellappose:params_hash`,
  `cellappose:downsample`, `cellappose:extension_version`, `cellappose:model_family`,
  `cellappose:model_name`, `cellappose:diameter`, `cellappose:cellprob_threshold`,
  `cellappose:flow_threshold`, `cellappose:normalize`, `cellappose:min_size`,
  `cellappose:tile_size`, `cellappose:tile_overlap`, `cellappose:pixel_size_um`,
  `cellappose:cell_expansion_um`, `cellappose:output_type`, `cellappose:use_gpu`,
  `cellappose:cell_channel`, `cellappose:nuclei_channel`. A second run finds the annotations of
  an earlier run by `cellappose:run_id`.
- **Measurement names** on created objects: `cellappose:diameter`,
  `cellappose:cellprob_threshold`, `cellappose:flow_threshold`.
- **Scripting API**: `Cellpose2D.builder(CellposeModelFamily)`, `Cellpose2D.detectObjects(...)`,
  and every public method of `core/CellposeBuilder` (`modelName`, `customModel`, `channels`,
  `channelsCP4`, `diameter`, `cellprobThreshold`, `flowThreshold`, `minSize`, `normalize`,
  `tileSize`, `tileOverlap`, `setOverlap`, `pixelSize`, `cellExpansion`, `constrainToParent`,
  `replaceEarlierAnnotations`, `useGpu`, `createDetections`, `createCells`, `createAnnotations`,
  `build`). The Workflow tab records scripts made of these calls
  (`CellposeParameters.toBuilderScript`), so projects already hold them. The enum constants
  `CellposeModelFamily.CP3` / `CP4` appear in those scripts too.
- **Workflow step name**: `Cellpose detection (CellAPpose)`.
- **Appose keys** between Java and the bundled scripts (`cp3.py`, `cp4.py`, `cp3_init.py`,
  `cp4_init.py`, `verify_env.py`, `cp_utils.py`): every `inputs.put(...)` /
  `CellposeParameters` task-map key (`input`, `output_labels`, `output_flows`, `compute_flows`,
  `channel_axis`, `z_axis`, `t_axis`, `anisotropy`, `diameter`, `stitch_threshold`, `resample`,
  `normalize`, `flow_threshold`, `cellprob_threshold`, `use_gpu`, `custom_model`, `model_name`,
  `cell_channel`, `nuclei_channel`, `chan0`, `chan1`, `chan2`, `n_channels`, `min_size`,
  `tile_overlap`, `niter`, `use_3D`, `flow3D_smooth`) and every
  output key read back (`n_labels`, `import_error`, `cellpose_version`, `torch_version`,
  `cuda_available`, `mps_available`). Java and Python change together, in one commit.
- **Environment and resource names**: Appose environments `cellappose-cp3`, `cellappose-cp4`
  and their `-gpu` variants (a rename orphans a multi-GB folder on every user's disk); bundled
  manifests `cp3.toml`, `cp3-gpu.toml`, `cp4.toml`, `cp4-gpu.toml` and the matching `.lock` files.
- **Entry class** `qupath.ext.cellappose.CellAPposeExtension`, named in
  `META-INF/services/qupath.lib.gui.extensions.QuPathExtension` (it can change only together with
  that file).
- **Files shared by copy** with the other Appose extensions (`service/ApposeEnvLocation`,
  `ApposeSupport`, `ApposeTaskRunner`, `ApposeArrays`, `ApposeGpu`, their tests and the fake
  worker): changed in every copy at once with `tools/check_appose_copies.py`, never here alone.

No other repository imports a CellAPpose class.
