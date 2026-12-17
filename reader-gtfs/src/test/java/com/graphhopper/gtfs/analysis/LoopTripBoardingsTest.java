package com.graphhopper.gtfs.analysis;

import com.graphhopper.GraphHopperConfig;
import com.graphhopper.config.Profile;
import com.graphhopper.gtfs.GraphHopperGtfs;
import com.graphhopper.gtfs.GtfsStorage;
import com.graphhopper.util.Helper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A loop trip visits its first stop again as its last stop. The trip-based router binary-searches each boarding
 * list by departure time and takes the first active entry, so every list must be in departure order and must
 * hold a single stop position.
 */
public class LoopTripBoardingsTest {

    private static final String GRAPH_LOC = "target/LoopTripBoardingsTest";
    private static GraphHopperGtfs graphHopperGtfs;

    @BeforeAll
    public static void init() {
        GraphHopperConfig ghConfig = new GraphHopperConfig();
        ghConfig.putObject("graph.location", GRAPH_LOC);
        ghConfig.putObject("datareader.file", "files/beatty.osm");
        ghConfig.putObject("gtfs.file", "files/loop-feed");
        ghConfig.putObject("import.osm.ignored_highways", "");
        ghConfig.setProfiles(Arrays.asList(
                new Profile("foot").setVehicle("foot").setWeighting("fastest"),
                new Profile("car").setVehicle("car").setWeighting("fastest")));
        Helper.removeDir(new File(GRAPH_LOC));
        graphHopperGtfs = new GraphHopperGtfs(ghConfig);
        graphHopperGtfs.init(ghConfig);
        graphHopperGtfs.importOrLoad();
    }

    @AfterAll
    public static void close() {
        graphHopperGtfs.close();
    }

    @Test
    public void boardingListsAtARevisitedStopAreSortedAndHoldOneStopPosition() {
        Trips trips = graphHopperGtfs.getGtfsStorage().tripTransfers;
        Collection<List<Trips.TripAtStopTime>> lists = trips.getPatternBoardings(new GtfsStorage.FeedIdWithStopId("gtfs_0", "LOOP_A")).values();

        // First visit and last visit of the loop are separate lists, six trips each.
        assertThat(lists).hasSize(2);
        for (List<Trips.TripAtStopTime> boardings : lists) {
            assertThat(boardings).hasSize(6);
            assertThat(boardings.stream().map(b -> b.stop_sequence).distinct().collect(Collectors.toList())).hasSize(1);
            List<Integer> departures = boardings.stream()
                    .map(b -> trips.getTrip(b.tripIdx).stopTimes.get(b.stop_sequence).departure_time)
                    .collect(Collectors.toList());
            assertThat(departures).isSorted();
        }
    }

}
