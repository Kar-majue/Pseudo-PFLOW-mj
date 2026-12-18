package utils;

import java.io.File;
import java.util.List;
import java.util.Properties;
import pseudo.res.ETransport;
import pseudo.res.Trip;

/** Runtime and output-schema adapters for the legacy case-study generators. */
public final class LegacyTripSupport {
    private LegacyTripSupport() {}

    public static Properties loadConfig(Class<?> caller, int prefecture) {
        Properties prop = ConfigLoader.load(caller, prefecture);
        String inputDir = prop.getProperty("inputDir");
        if (inputDir != null) {
            prop.setProperty("inputDir", new File(inputDir).getPath() + File.separator);
        }
        String base = prop.getProperty("api.baseURL");
        if (base != null) {
            base = base.replaceAll("/+$", "");
            prop.setProperty("api.createSessionURL", base + "/webapi/CreateSession");
            prop.setProperty("api.getMixedRouteURL", base + "/webapi/GetMixedRoute");
            prop.setProperty("api.getRoadRouteURL", base + "/webapi/GetRoadRoute");
        }
        if (prop.getProperty("api.getGTFSBusRouteURL") == null) {
            String mixed = prop.getProperty("api.getMixedRouteURL");
            if (mixed != null && mixed.endsWith("/GetMixedRoute")) {
                prop.setProperty("api.getGTFSBusRouteURL",
                        mixed.substring(0, mixed.lastIndexOf('/')) + "/GetGTFSBusRoute2");
            }
        }
        return prop;
    }

    /** Tag only the segments just generated for one activity transition. */
    public static void tagTrips(List<Trip> trips, int firstSegment, int tripId) {
        ETransport representative = ETransport.NOT_DEFINED;
        for (int j = firstSegment; j < trips.size(); j++) {
            ETransport mode = trips.get(j).getTransport();
            representative = Trip.computeRepMode(representative, mode);
        }
        for (int j = firstSegment; j < trips.size(); j++) {
            Trip trip = trips.get(j);
            trip.setTripId(tripId);
            trip.setSubtripId(j - firstSegment);
            trip.setRepMode(representative);
        }
    }
}
