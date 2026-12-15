# Configuration Guide

## Layered config system

Configuration is loaded by `utils.ConfigLoader` with 4 layers (later wins):

| Priority | File | Location | Committed |
|----------|------|----------|-----------|
| 1 (base) | `config.properties` | `src/main/resources/` | Yes |
| 2 (pref) | `config.pref.<N>.properties` | `src/main/resources/` | Yes |
| 3 (local) | `config.local.properties` | `src/main/resources/` | No (gitignored) |
| 4 (external) | any path via `-Dconfig.file=` | anywhere | No |

Each layer overlays the previous. Only keys present in the later file are overridden; absent keys retain their earlier value.

### Layer 1: Base defaults (`config.properties`)

Committed to the repo. Contains all path roots, markov dataset mappings (pref.1–47), car/bike ownership rates, API endpoints, and model parameter defaults.

### Layer 2: Prefecture overrides (`config.pref.<N>.properties`)

Optional. Create `src/main/resources/config.pref.22.properties` to override any key when running prefecture 22. Loaded only when the generator receives a prefecture argument.

Example — increase walk distance for rural prefecture:

```properties
max.walk.distance=5000
max.destination.search.distance=30000
```

### Layer 3: Machine-local overrides (`config.local.properties`)

Gitignored. Use this for paths and credentials that differ per machine. Copy from the example:

```bash
# Linux
cp src/main/resources/config.local.properties.example src/main/resources/config.local.properties

# Windows
Copy-Item src\main\resources\config.local.properties.windows.example src\main\resources\config.local.properties
```

Then edit with your local paths (use forward slashes on Windows):

```properties
root=/path/to/PseudoPFLOW/data/
inputDir=/path/to/PseudoPFLOW/data/processing/
outputDir=/path/to/output/
```

### Layer 4: External file (`-Dconfig.file=`)

Highest priority. Pass via Maven or JVM argument:

```bash
mvn exec:java -Dexec.mainClass="pseudo.gen.ActivityGenerator" \
    -Dexec.args="22" \
    -Dconfig.file=/tmp/my_override.properties
```

Useful for CI, batch scripts, or one-off test runs without modifying any committed file.

## Key properties reference

### Paths

| Key | Description | Example |
|-----|-------------|---------|
| `root` | Base data directory | `/path/to/PseudoPFLOW/data/` |
| `inputDir` | Input data (processing dataset) | `${root}processing/` |
| `outputDir` | Pipeline output directory (defaults to `root`) | `/path/to/output/` |

### Markov chain datasets

```properties
pref.<N>=markov/<dataset_name>
```

Maps each prefecture (1–47) to a Markov chain calibration dataset. These control activity sequence generation. Current mappings:

| Prefectures | Dataset | PT survey |
|-------------|---------|-----------|
| 1 | `markov/v2/asahikawa2002` | Asahikawa 2002 |
| 2–7 | `markov/v2/akita2005` | Akita 2005 |
| 8–16 | `markov/tokyo2018` | Tokyo metropolitan 2018 |
| 17–24 | `markov/v2/chukyo2011` | Chukyo 2011 |
| 25–39 | `markov/kinki2010` | Kinki 2010 |
| 40–47 | `markov/v2/kyushu2005` | Northern Kyushu 2005 |

### Vehicle ownership rates

```properties
car.<N>=<rate>    # car ownership rate for prefecture N (0.0–1.0)
bike.<N>=<rate>   # bicycle ownership rate for prefecture N (0.0–1.0)
```

When activity data is loaded for trip generation, each person aged 20 or over is marked as a car owner with probability `car.<N>`, and every person as a bicycle owner with probability `bike.<N>`. Car owners always have CAR in their mode choice set; bicycle owners have BICYCLE.

A missing `car.<N>` skips that prefecture (with an error message); a missing `bike.<N>` defaults to 0.

### API configuration

```properties
api.createSessionURL=https://pflow-api.csis.u-tokyo.ac.jp/webapi/CreateSession
api.getRoadRouteURL=https://pflow-api.csis.u-tokyo.ac.jp/webapi/GetRoadRoute
api.getMixedRouteURL=https://pflow-api.csis.u-tokyo.ac.jp/webapi/GetMixedRoute
api.appDate=20240401
api.maxRadius=1000
api.maxRoutes=6
api.transportCode=3
api.transit.selection=generalized_cost
api.transit.transferPenalty=0
api.sessionRefreshMinutes=15
api.precheckEnabled=true
```

- `api.baseURL` (not set by default): WebAPI host. When set, the three endpoint URLs above are derived from it (`<baseURL>/webapi/CreateSession`, …). Prefer this over editing the URLs individually; a host mismatch between them causes API error 10001.

- `api.appDate`: timetable date for transit routing (YYYYMMDD)
- `api.maxRadius`: station search radius in meters (required by API; default 1000)
- `api.maxRoutes`: max route alternatives returned (required by API; default 6). All candidates are evaluated; the best is selected by `api.transit.selection`.
- `api.transportCode`: `3` = bus-oriented routing (default), `1` = train-oriented routing. The API returns up to `maxRoutes` candidates matching the requested transport type. Fails fast if set to any other value.
- `api.transit.selection`: how to select the best transit candidate from multiple API alternatives. Options: `generalized_cost` (default, `fare + time/60 * fare.per.hour + transfers * transferPenalty`), `min_time`, `min_fare`, `min_transfers`.
- `api.transit.transferPenalty`: penalty per transfer added to generalized cost (default 0, backward-compatible). Set to e.g. 100 to penalize routes with many transfers.
- `api.sessionRefreshMinutes`: the API session expires after about 19 minutes; the generator renews it at this interval (keep below 19).
- `api.precheckEnabled`: skip the transit API call when no rail station or bus stop is within reach of the origin/destination. Set to `false` to always call the API.

Credentials are **not** in config files. Set as environment variables:

```bash
# Linux
export PFLOW_API_USER=your_user
export PFLOW_API_PASS=your_pass
```

On Windows, set `PFLOW_API_USER` and `PFLOW_API_PASS` as **System environment variables** (System Properties > Advanced > Environment Variables > System variables). Restart PowerShell after setting.

The generator fails fast with `IllegalStateException` if these are missing or blank.

### Model parameters

| Key | Default | Unit | Used by |
|-----|---------|------|---------|
| `max.walk.distance` | 3000 | meters | TripGenerator |
| `max.station.search.distance` | 5000 | meters | TripGenerator |
| `min.transit.distance` | 1000 | meters | TripGenerator_WebAPI_refactor |
| `max.destination.search.distance` | 20000 | meters | AbstractActivityGenerator |
| `school.max.distance` | 5000 | meters | StudentActivityGenerator |
| `fare.per.kilometer` | 10 | yen/km | TripGenerator_WebAPI_refactor |
| `fare.per.hour` | 1000 | yen/hr | TripGenerator_WebAPI_refactor |
| `fare.init` | 200 | yen | TripGenerator_WebAPI_refactor |
| `fatigue.walk` | 1.5 | multiplier | TripGenerator_WebAPI_refactor |
| `fatigue.bicycle` | 1.2 | multiplier | TripGenerator_WebAPI_refactor |
| `car.availability` | 0.4 | probability | TripGenerator_WebAPI_refactor — chance, drawn per trip, that a non-owner may also choose CAR |
| `train.service.start` | 18000 | seconds | AbstractActivityGenerator |
| `trajectory.baseYear` | 2020 | year | TripGenerator_WebAPI_refactor, TrajectoryGenerator |
| `activity.time.interval` | 900 | seconds | AbstractActivityGenerator |
| `senior.age.threshold` | 65 | years | NonCommuterActivityGenerator |

All have hardcoded fallback defaults. Override per prefecture via `config.pref.<N>.properties` or globally via `config.local.properties`.

### Runtime and performance (trip generation)

| Key | Default | Description |
|-----|---------|-------------|
| `numThreads` | number of CPU cores | Worker threads |
| `batchSize` | 10000 | Persons processed and written per batch |
| `routeCache.maxEntries` | 10000 | In-memory cache of WebAPI route responses (`0` disables) |
| `paramGroup.enabled` | true | Apply per-city calibrated parameter groups |
| `paramGroup.mappingCsv` | `data/tuning/city_code_to_param_group.csv` | City → parameter group mapping |

`numThreads`, `batchSize` and `routeCache.maxEntries` can also be passed as JVM system properties (`-DnumThreads=4`), which take precedence over the config files. Lower `numThreads` and `batchSize` if the JVM runs out of memory.

When parameter groups are enabled, the cost-model keys above (`fare.*`, `fatigue.*`) are overridden per city by the files in `config/tuning/param_groups/`.

## Multi-machine setup

To run different prefectures on different machines:

1. Clone the repo on each machine
2. Each machine creates its own `config.local.properties` with local paths:

   ```properties
   # Machine A (has data on /data/)
   root=/data/PseudoPFLOW/
   inputDir=/data/PseudoPFLOW/processing/
   outputDir=/data/output/
   ```

   ```properties
   # Machine B (has data on /srv/)
   root=/srv/PseudoPFLOW/
   inputDir=/srv/PseudoPFLOW/processing/
   outputDir=/srv/output/
   ```

3. Run different prefecture ranges on each machine:

   ```bash
   # Machine A: prefectures 1-23
   for p in $(seq 1 23); do
     mvn exec:java -Dexec.mainClass="pseudo.gen.ActivityGenerator" -Dexec.args="$p"
     mvn exec:java -Dexec.mainClass="pseudo.gen.TripGenerator_WebAPI_refactor" -Dexec.args="$p"
   done

   # Machine B: prefectures 24-47
   for p in $(seq 24 47); do
     mvn exec:java -Dexec.mainClass="pseudo.gen.ActivityGenerator" -Dexec.args="$p"
     mvn exec:java -Dexec.mainClass="pseudo.gen.TripGenerator_WebAPI_refactor" -Dexec.args="$p"
   done
   ```

4. Validate on each machine:

   ```bash
   for p in $(seq 1 23); do
     scripts/validate/run_validation.sh $p /data/output/
   done
   ```

Since `config.local.properties` is gitignored, each machine's paths never conflict with the committed config.

## Precedence example

Given these files:

```
# config.properties (committed)
max.walk.distance=3000
outputDir=/default/output/

# config.pref.22.properties (committed)
max.walk.distance=4000

# config.local.properties (local, gitignored)
outputDir=/tmp/my_output/
```

Running with `args="22"`:
- `max.walk.distance` = **4000** (pref override wins over base)
- `outputDir` = **`/tmp/my_output/`** (local wins over base; pref didn't set it)
