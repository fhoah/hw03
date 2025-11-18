import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Main {

    // 記錄錯誤訊息的 log 檔（作業要求）
    private static final String LOG_FILE = "baseball.log";

    // 打者名單（誰當打者其實對測試沒有影響，純粹用來播報）
    public static final String[] DODGERS_BATTERS_LIST = new String[]{
            "Batter1", "Batter2", "Batter3",
            "Batter4", "Batter5", "Batter6",
            "Batter7", "Batter8", "Batter9"
    };

    // 壘包狀態：0→一壘, 1→二壘, 2→三壘
    private static boolean[] bases = new boolean[3];

    // 當局統計
    private static int runs;           // 得分 R
    private static int hits;           // 安打 H
    private static int outs;           // 出局 O

    // 打者順序（0~8）
    private static int batterIndex = 0;

    // 錯誤訊息（同時會寫到 baseball.log）
    private static final List<String> errorMessages = new ArrayList<>();

    // ====== 提供給測試用的 setter ======
    public static void setBatterIndex(int idx) {
        batterIndex = idx;
    }

    // ====== extractRuns：解析 "nR" ======
    public static int extractRuns(String event) {
        if (event == null) return 0;
        String e = event.trim().toUpperCase();
        String[] parts = e.split("\\s+");
        for (String p : parts) {
            if (p.endsWith("R") && p.length() > 1) {
                String num = p.substring(0, p.length() - 1);
                try {
                    return Integer.parseInt(num);
                } catch (NumberFormatException ex) {
                    logError("extractRuns: malformed run token '" + p + "' in event '" + event + "'");
                    return 0;
                }
            }
        }
        return 0;
    }

    // ====== 主要對外 API：回傳 InningSummary 給 JUnit ======
    public static InningSummary getInningSummary(String[] events) {
        resetStateForInning();
        InningSummary summary = new InningSummary();
        summary.startingBatterIndex = batterIndex;

        if (events == null) {
            summary.errorMessages.add("事件陣列為 null");
            return summary;
        }

        for (String raw : events) {
            String event = (raw == null) ? "" : raw.trim();

            // 已經 3 個 out，剩下的事件都當成錯誤紀錄
            if (outs >= 3) {
                String msg = "速記錯誤：局數已達 3 Out，但仍有事件 '" + event + "' 發生。";
                logError(msg);
                summary.errorMessages.add(msg);
                continue;
            }

            int eventRuns = extractRuns(event); // 只為了測試 extractRuns，本身不改 runs
            String batterName = DODGERS_BATTERS_LIST[batterIndex % DODGERS_BATTERS_LIST.length];

            String upper = event.toUpperCase();
            String[] tokens = upper.split("\\s+");
            String mainToken = tokens.length > 0 ? tokens[0] : "";

            boolean isBB = mainToken.equals("BB");
            boolean isErrorOnField = mainToken.startsWith("E");
            boolean isK = mainToken.equals("K");
            boolean isFly = mainToken.startsWith("F") && mainToken.length() >= 2 && Character.isDigit(mainToken.charAt(1));
            boolean isHit1 = mainToken.equals("1B");
            boolean isHit2 = mainToken.equals("2B");
            boolean isHit3 = mainToken.equals("3B");
            boolean isHR = mainToken.equals("HR");
            boolean isDP = upper.contains("DP");
            boolean isTP = upper.contains("TP");
            boolean isGroundOut = mainToken.contains("-") && !isDP && !isTP;

            int outsAdded = 0;
            int hitCount = -1;   // 1,2,3,4 = 安打類型; 0 = BB/E; -1 = 出局
            boolean eventIsBB = false;
            boolean eventIsE = false;

            if (isK) {
                outsAdded = 1;
            } else if (isFly) {
                outsAdded = 1;
            } else if (isDP) {
                outsAdded = 2;
            } else if (isTP) {
                outsAdded = 3;
            } else if (isGroundOut) {
                outsAdded = 1;
            } else if (isHit1) {
                hitCount = 1;
            } else if (isHit2) {
                hitCount = 2;
            } else if (isHit3) {
                hitCount = 3;
            } else if (isHR) {
                hitCount = 4;
            } else if (isBB) {
                hitCount = 0;
                eventIsBB = true;
            } else if (isErrorOnField) {
                hitCount = 0;
                eventIsE = true;
            } else if (mainToken.isEmpty()) {
                String msg = "空的事件字串";
                logError(msg);
                summary.errorMessages.add(msg);
                batterIndex = (batterIndex + 1) % DODGERS_BATTERS_LIST.length;
                continue;
            } else {
                String msg = "無法解析的速記代碼：'" + event + "'";
                logError(msg);
                summary.errorMessages.add(msg);
                batterIndex = (batterIndex + 1) % DODGERS_BATTERS_LIST.length;
                continue;
            }

            // 先處理多殺 (DP/TP) 的 outs 與壘上跑者移除
            if (outsAdded > 0 && (isDP || isTP)) {
                addOuts(outsAdded);
                removeRunnersForMultipleOuts(outsAdded - 1); // 打者本身也出局，額外再移除其他跑者
                batterIndex = (batterIndex + 1) % DODGERS_BATTERS_LIST.length;
                continue;
            }

            // 安打 / 保送 / 失誤
            if (hitCount >= 1) {
                hits++;
                updateBases(hitCount, false, false);
            } else if (eventIsBB || eventIsE) {
                updateBases(0, eventIsBB, eventIsE);
            } else if (outsAdded > 0) {
                addOuts(outsAdded);
            }

            // ✅ 不在這裡用 eventRuns 再加分，分數全部由 updateBases 計算

            // 前進到下一個打者（不要在這裡 break，讓下一圈開頭去判斷 outs>=3 的速記錯誤）
            batterIndex = (batterIndex + 1) % DODGERS_BATTERS_LIST.length;
        }

        // 計算殘壘數
        int lob = 0;
        for (boolean b : bases) {
            if (b) lob++;
        }

        summary.hits = hits;
        summary.runs = runs;
        summary.outs = outs;
        summary.leftOnBase = lob;
        summary.endingBatterIndex = batterIndex;
        summary.errorMessages.addAll(errorMessages);

        return summary;
    }

    // ====== 狀態重置（每一局前呼叫） ======
    private static void resetStateForInning() {
        Arrays.fill(bases, false);
        runs = 0;
        hits = 0;
        outs = 0;
        errorMessages.clear();
    }

    // ====== 更新壘包與得分 ======
    private static void updateBases(int hitCount, boolean BB, boolean E) {
        // HR：所有跑者 + 打者得分，清空壘包
        if (hitCount == 4) {
            int scoring = (bases[0] ? 1 : 0) + (bases[1] ? 1 : 0) + (bases[2] ? 1 : 0) + 1;
            runs += scoring;
            Arrays.fill(bases, false);
            return;
        }

        // 三壘安打：壘上跑者全部回本壘，打者到三壘
        if (hitCount == 3) {
            int scoring = (bases[0] ? 1 : 0) + (bases[1] ? 1 : 0) + (bases[2] ? 1 : 0);
            runs += scoring;
            bases[0] = false;
            bases[1] = false;
            bases[2] = true;
            return;
        }

        // 二壘安打：所有跑者推進兩個壘包
        if (hitCount == 2) {
            int newRuns = 0;

            // 三壘上的得分
            if (bases[2]) {
                newRuns++;
            }

            // 二壘上的得分
            if (bases[1]) {
                newRuns++;
            }

            // 一壘上的跑者 → 三壘
            boolean runnerFromFirstToThird = bases[0];

            runs += newRuns;

            bases[2] = runnerFromFirstToThird; // 三壘可能有原本的一壘跑者
            bases[1] = true;                   // 打者上二壘
            bases[0] = false;
            return;
        }

        // 一壘安打：所有跑者推進一個壘包
        if (hitCount == 1) {
            if (bases[2]) {
                runs++;        // 三壘跑者得分
            }
            bases[2] = bases[1]; // 二壘跑者到三壘
            bases[1] = bases[0]; // 一壘跑者到二壘
            bases[0] = true;     // 打者上一壘
            return;
        }

        // BB 或 E：打者上一壘，必要時強迫推進
        if (BB || E) {
            if (!bases[0]) {
                bases[0] = true;
            } else if (!bases[1]) {
                bases[1] = true;
            } else if (!bases[2]) {
                bases[2] = true;
            } else {
                // 滿壘再 BB，三壘跑者得分
                runs += 1;
            }
        }
    }

    // ====== 記錄錯誤（log 檔 + 記在記憶體） ======
    private static void logError(String message) {
        String m = "[ERROR] " + message;
        errorMessages.add(m);
        try (FileWriter fw = new FileWriter(LOG_FILE, true);
             PrintWriter pw = new PrintWriter(fw)) {
            pw.println(m);
        } catch (IOException ex) {
            System.err.println("無法寫入 log: " + ex.getMessage());
        }
    }

    private static void addOuts(int add) {
        outs += add;
        if (outs > 3) {
            outs = 3;
        }
    }

    // 移除壘上跑者（用在 DP/TP）
    private static void removeRunnersForMultipleOuts(int count) {
        for (int i = 0; i < count; i++) {
            if (bases[2]) {
                bases[2] = false;
            } else if (bases[1]) {
                bases[1] = false;
            } else if (bases[0]) {
                bases[0] = false;
            } else {
                break;
            }
        }
    }

    // demo 用，不影響測試
    public static void main(String[] args) {
        String[] demo = new String[]{"BB", "1B", "K", "2B 1R", "HR 2R", "6-4-3 DP", "1B", "F8", "K"};
        InningSummary s = getInningSummary(demo);
        System.out.println(s);
    }

    // ====== 給 JUnit 用的統計結構（巢狀類別） ======
    public static class InningSummary {
        public int hits;
        public int runs;
        public int outs;
        public int leftOnBase;
        public List<String> errorMessages = new ArrayList<>();
        public int startingBatterIndex;
        public int endingBatterIndex;

        @Override
        public String toString() {
            return "InningSummary{" +
                    "runs=" + runs +
                    ", hits=" + hits +
                    ", outs=" + outs +
                    ", LOB=" + leftOnBase +
                    ", startIndex=" + startingBatterIndex +
                    ", endIndex=" + endingBatterIndex +
                    ", errors=" + errorMessages +
                    '}';
        }
    }
}
