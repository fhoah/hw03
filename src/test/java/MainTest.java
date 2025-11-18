import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

public class MainTest {

    @BeforeEach
    public void beforeEach() {
        // ensure batter index and logs start clean
        Main.setBatterIndex(0);
    }

    @ParameterizedTest
    @CsvSource({
            "2B 1R,1",
            "BB 3R,3",
            "K,0",
            "HR 2,0",
            "null,0"
    })
    public void testExtractRuns_param(String input, int expected) {
        String in = "null".equals(input) ? null : input;
        assertEquals(expected, Main.extractRuns(in));
    }

    @Test
    public void testAnnounceInning_basicScenario() {
        String[] events = new String[]{"BB", "1B", "K", "2B 1R", "HR 2R", "6-4-3 DP", "1B", "F8", "K"};
        Main.InningSummary s = Main.getInningSummary(events);
        // From the demo run we expect runs=4, hits=3, outs=3, LOB=0
        assertEquals(4, s.runs);
        assertEquals(3, s.hits);
        assertEquals(3, s.outs);
        assertEquals(0, s.leftOnBase);
    }

    @Test
    public void testAnnounceInning_3OutsStopsProcessing() {
        String[] events = new String[]{"K", "K", "K", "1B", "2B"};
        Main.InningSummary s = Main.getInningSummary(events);
        assertEquals(0, s.runs);
        assertEquals(0, s.hits);
        assertEquals(3, s.outs);
        // there should be error messages about events after 3 outs
        assertTrue(s.errorMessages.stream().anyMatch(m -> m.contains("速記錯誤")));
    }

    @Test
    public void testDP_TP_and_errors() {
        // DP case
        String[] eventsDp = new String[]{"1B", "6-4-3 DP"};
        Main.setBatterIndex(0);
        Main.InningSummary s1 = Main.getInningSummary(eventsDp);
        // At least the DP should add outs; this test asserts outs >=2
        assertTrue(s1.outs >= 2);

        // TP case
        String[] eventsTp = new String[]{"5-4-3 TP"};
        Main.setBatterIndex(0);
        Main.InningSummary s2 = Main.getInningSummary(eventsTp);
        assertTrue(s2.outs >= 3);

        // malformed token should produce error
        String[] bad = new String[]{"WTF"};
        Main.setBatterIndex(0);
        Main.InningSummary s3 = Main.getInningSummary(bad);
        assertTrue(s3.errorMessages.stream().anyMatch(m -> m.contains("無法解析的速記代碼")));
    }

    @Test
    public void testHomeRun_clearsBases_and_scoresAllRunners() {
        // Build sequence to load bases then HR
        String[] events = new String[]{"BB", "1B", "1B", "HR"};
        Main.setBatterIndex(0);
        Main.InningSummary s = Main.getInningSummary(events);
        // After two singles and a walk, bases are loaded; HR should score 4 (3 runners + batter)
        assertEquals(4, s.runs);
        assertEquals(3, s.hits); // two singles + HR
        assertEquals(0, s.outs);
        assertEquals(0, s.leftOnBase);
    }

    @Test
    public void testError_E_recordsNoHit_but_runner_on_first() {
        String[] events = new String[]{"E6"};
        Main.setBatterIndex(0);
        Main.InningSummary s = Main.getInningSummary(events);
        assertEquals(0, s.runs);
        assertEquals(0, s.hits);
        assertEquals(0, s.outs);
        assertEquals(1, s.leftOnBase);
        assertTrue(s.errorMessages.isEmpty() || s.errorMessages.stream().anyMatch(m -> m.contains("失誤") || m.contains("ERROR")));
    }

    @Test
    public void testBasesLoaded_walk_scoring_and_keep_loaded() {
        String[] events = new String[]{"BB", "1B", "1B", "BB"};
        Main.setBatterIndex(0);
        Main.InningSummary s = Main.getInningSummary(events);
        // Two singles -> hits=2, walk with bases loaded -> +1 run
        assertEquals(1, s.runs);
        assertEquals(2, s.hits);
        assertEquals(0, s.outs);
        assertEquals(3, s.leftOnBase);
    }
}
