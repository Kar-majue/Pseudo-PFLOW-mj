# 旧版案例行程生成器

四个入口均使用当前 `ConfigLoader` 的分层配置：基础配置 → 地区配置 →
`config.local.properties` → `-Dconfig.file=/path/to/override.properties`。
`api.baseURL` 与主入口一样覆盖 CreateSession、GetMixedRoute 和 GetRoadRoute。
批量 GTFS 接口可通过 `api.getGTFSBusRouteURL` 单独指定；未指定时从
GetMixedRoute 的服务目录推导 GetGTFSBusRoute2。

## 编译和运行

```bash
mvn -DskipTests clean compile
mvn exec:java -Dexec.mainClass="pseudo.gen.TripGenerator_WebAPI_refactor_taxi_oyama" -Dexec.args="22 1"
```

`mainClass` 可换成下表任一入口。两个可选参数依次为地区编号（1–47）和
活动数据加载抽样倍率（正整数，1 表示全部加载）。不传参数时使用原来的默认值。
这些案例入口会直接使用给定倍率，不套用主入口的 chained 数据抽样推断。

| 入口 | 默认地区/倍率 | 默认案例目录（相对于 root） | 输出子目录 |
| --- | --- | --- | --- |
| TripGenerator_WebAPI_batch_gtfsapi | 22 / 1 | oyama_case/person | trip、trajectory |
| TripGenerator_WebAPI_GTFS_oyama_taxi | 22 / 1 | oyama_case/ondemand_person | trip、trajectory |
| TripGenerator_WebAPI_refactor_taxi_nishio | 23 / 1 | nishioshi_case/person | trip_taxi、trajectory_taxi |
| TripGenerator_WebAPI_refactor_taxi_oyama | 22 / 1 | oyama_case/person | trip_taxi、trajectory_taxi |

默认读取 `<案例目录>/activity/<地区编号>/*.csv`。
在本机配置或外部配置中使用 `<入口类名>.outputDir` 覆盖案例/输出目录；
使用 `<入口类名>.activityDir` 单独覆盖活动数据父目录，程序仍会追加地区编号。
例如：

```properties
TripGenerator_WebAPI_refactor_taxi_oyama.activityDir=/path/to/activity
TripGenerator_WebAPI_refactor_taxi_oyama.outputDir=/path/to/oyama/results
```

输出文件保留完整输入文件后缀，例如 `person_22344_labor.csv` 对应
`trip_22344_labor.csv`，避免同城不同人群互相覆盖。
本地 GTFS 版本还保留原来的 original/revised 标签。
这些旧入口沿用原来的覆盖写入方式，没有接入主入口的城市完成标记。

## GTFS 数据

`TripGenerator_WebAPI_GTFS_oyama_taxi` 默认从 `<inputDir>/ondemand_gtfs` 读取
stops.txt、trips.txt、stop_times.txt、fare_attributes.txt 和 fare_rules.txt。
可通过 `TripGenerator_WebAPI_GTFS_oyama_taxi.gtfsDir` 覆盖此目录。

`TripGenerator_WebAPI_batch_gtfsapi` 需要显式配置：

```properties
gtfs.appSession=your-app-session
gtfs.feedId=your-feed-id
```

这两个值用于查找项目工作目录下的
`download/<appSession>/<feedId>/calendar.txt`、calendar_dates.txt 和
`download/<appSession>/<feedId>.zip`，不是 WebAPI 登录会话 ID。
WebAPI 会话开关和固定会话沿用旧脚本行为。

## 兼容范围

保留各脚本原有的费用、出租车折扣、时间价值、交通方式选择、GTFS 路由和轨迹算法。
仅补充运行配置、依赖、文件路径及当前输出格式所需的 tripId、subtripId、repMode。
TAXI 沿用历史编码 8；旧 GTFS 站点信息字段保存在 Trip 对象中，当前公共 CSV 格式不新增列。
