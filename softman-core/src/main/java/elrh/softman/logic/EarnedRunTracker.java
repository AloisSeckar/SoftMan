package elrh.softman.logic;

import elrh.softman.logic.core.data.PlayerRecord;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongFunction;

final class EarnedRunTracker {

    record HitMove(long recordId, int from, int to) { }

    private static final int ACTIVE = 1;
    private static final int SCORED = 2;
    private static final int IDEAL_SCORED = 4;
    private static final int ERROR = 8;
    private static final int ALL_FLAGS = ACTIVE | SCORED | IDEAL_SCORED | ERROR;
    private static final int MAX_STATE_LENGTH = 2_000_000;

    private static final class Runner {
        private long recordId;
        private final int pitcherFrame;
        private int flags;

        private Runner(long recordId, int pitcherFrame, int flags) {
            this.recordId = recordId;
            this.pitcherFrame = pitcherFrame;
            this.flags = flags;
        }

        private boolean has(int flag) {
            return (flags & flag) != 0;
        }
    }

    // Each pitching stint has its own error-free inning, including inherited runners.
    private static final class Frame {
        private final long pitcherId;
        private final long pitcherStatsId;
        private int outs;
        private final int[] bases = new int[4];

        private Frame(long pitcherId, long pitcherStatsId, int outs) {
            this.pitcherId = pitcherId;
            this.pitcherStatsId = pitcherStatsId;
            this.outs = outs;
        }
    }

    // Tokens identify runner appearances, including runners who have already scored or been retired.
    private final List<Runner> runners = new ArrayList<>();
    private final List<Frame> frames = new ArrayList<>();
    private final Map<Long, Integer> activeRunners = new HashMap<>();
    private int currentFrame = -1;

    void startPitcher(PlayerRecord pitcher, int outs, PlayerRecord base1, PlayerRecord base2, PlayerRecord base3) {
        long statsId = pitcher.getStats().getId();
        if (currentFrame >= 0 && frames.get(currentFrame).pitcherStatsId == statsId) {
            return;
        }
        var frame = new Frame(pitcher.getId(), statsId, outs);
        var bases = new PlayerRecord[] {null, base1, base2, base3};
        for (int base = 1; base <= 3; base++) {
            if (bases[base] != null) {
                frame.bases[base] = activeRunner(bases[base].getId());
            }
        }
        frames.add(frame);
        currentFrame = frames.size() - 1;
    }

    void error(long batterId) {
        addRunner(batterId, true);
        out();
    }

    void out() {
        for (var frame : frames) {
            if (frame.outs < 3) {
                frame.outs++;
            }
        }
    }

    void walk(long batterId) {
        int token = addRunner(batterId, false);
        for (int index = 0; index < frames.size(); index++) {
            var frame = frames.get(index);
            if (frame.outs >= 3) {
                continue;
            }
            if (frame.bases[1] != 0) {
                if (frame.bases[2] != 0) {
                    if (frame.bases[3] != 0) {
                        idealScore(index, frame.bases[3]);
                    }
                    frame.bases[3] = frame.bases[2];
                }
                frame.bases[2] = frame.bases[1];
            }
            frame.bases[1] = token;
        }
    }

    void hit(long batterId, int bases, List<HitMove> moves) {
        var actualMoves = new HashMap<Integer, HitMove>();
        for (var move : moves) {
            actualMoves.put(activeRunner(move.recordId()), move);
        }
        int token = addRunner(batterId, false);
        for (int index = 0; index < frames.size(); index++) {
            var frame = frames.get(index);
            if (frame.outs >= 3) {
                continue;
            }
            for (int base = 3; base >= 1; base--) {
                int runner = frame.bases[base];
                if (runner != 0) {
                    frame.bases[base] = 0;
                    int target = base + bases;
                    var actual = actualMoves.get(runner);
                    if (actual != null && actual.from() == base) {
                        target = Math.max(target, actual.to());
                    }
                    while (target < 4 && frame.bases[target] != 0) {
                        target--;
                    }
                    move(index, runner, target);
                }
            }
            move(index, token, bases);
        }
    }

    void wildPitch() {
        for (int index = 0; index < frames.size(); index++) {
            var frame = frames.get(index);
            if (frame.outs >= 3) {
                continue;
            }
            for (int base = 3; base >= 1; base--) {
                int runner = frame.bases[base];
                if (runner != 0) {
                    frame.bases[base] = 0;
                    move(index, runner, base + 1);
                }
            }
        }
    }

    void runnerAction(long recordId, int actualBase, boolean caught) {
        int token = activeRunner(recordId);
        for (int index = 0; index < frames.size(); index++) {
            var frame = frames.get(index);
            if (frame.outs >= 3 || frame.bases[actualBase] != token) {
                continue;
            }
            if (caught) {
                frame.bases[actualBase] = 0;
                frame.outs++;
            } else if (actualBase == 3 || frame.bases[actualBase + 1] == 0) {
                frame.bases[actualBase] = 0;
                move(index, token, actualBase + 1);
            }
        }
        if (caught) {
            removeActive(recordId);
        }
    }

    void score(long recordId) {
        int token = removeActive(recordId);
        runners.get(token - 1).flags |= SCORED;
    }

    void substitute(long oldRecordId, long newRecordId) {
        int token = removeActive(oldRecordId);
        var runner = runners.get(token - 1);
        runner.recordId = newRecordId;
        runner.flags |= ACTIVE;
        if (activeRunners.putIfAbsent(newRecordId, token) != null) {
            throw new IllegalStateException("Substitute is already an active runner");
        }
    }

    Map<Long, Integer> finish() {
        var earned = new HashMap<Long, Integer>();
        for (var runner : runners) {
            if (runner.has(SCORED) && runner.has(IDEAL_SCORED) && !runner.has(ERROR)) {
                earned.merge(frames.get(runner.pitcherFrame).pitcherId, 1, Integer::sum);
            }
        }
        runners.clear();
        frames.clear();
        activeRunners.clear();
        currentFrame = -1;
        return earned;
    }

    String snapshot() {
        var result = new StringBuilder("1;").append(currentFrame).append(';');
        for (var runner : runners) {
            if (result.charAt(result.length() - 1) != ';') {
                result.append('|');
            }
            result.append(runner.recordId).append(',').append(runner.pitcherFrame).append(',').append(runner.flags);
        }
        result.append(';');
        for (var frame : frames) {
            if (result.charAt(result.length() - 1) != ';') {
                result.append('|');
            }
            result.append(frame.pitcherId).append(',').append(frame.pitcherStatsId).append(',').append(frame.outs);
            for (int base = 1; base <= 3; base++) {
                result.append(',').append(frame.bases[base]);
            }
        }
        if (result.length() > MAX_STATE_LENGTH) {
            throw new IllegalStateException("Earned-run state is too large");
        }
        return result.toString();
    }

    static EarnedRunTracker restore(String state) {
        if (state == null || state.length() > MAX_STATE_LENGTH) {
            throw new IllegalStateException("Invalid earned-run state");
        }
        try {
            var parts = state.split(";", -1);
            if (parts.length != 4 || !parts[0].equals("1")) {
                throw new IllegalStateException("Invalid earned-run state version");
            }
            var tracker = new EarnedRunTracker();
            tracker.currentFrame = Integer.parseInt(parts[1]);
            if (!parts[2].isEmpty()) {
                for (var item : parts[2].split("\\|", -1)) {
                    var fields = item.split(",", -1);
                    if (fields.length != 3) {
                        throw new IllegalStateException("Invalid earned-run runner");
                    }
                    var runner = new Runner(Long.parseLong(fields[0]), Integer.parseInt(fields[1]),
                        Integer.parseInt(fields[2]));
                    if (runner.recordId <= 0 || runner.flags < 0 || (runner.flags & ~ALL_FLAGS) != 0
                        || (runner.has(ACTIVE) && runner.has(SCORED))) {
                        throw new IllegalStateException("Invalid earned-run runner");
                    }
                    tracker.runners.add(runner);
                    if (runner.has(ACTIVE)
                        && tracker.activeRunners.putIfAbsent(runner.recordId, tracker.runners.size()) != null) {
                        throw new IllegalStateException("Duplicate active earned-run runner");
                    }
                }
            }
            if (!parts[3].isEmpty()) {
                for (var item : parts[3].split("\\|", -1)) {
                    var fields = item.split(",", -1);
                    if (fields.length != 6) {
                        throw new IllegalStateException("Invalid earned-run reconstruction");
                    }
                    var frame = new Frame(Long.parseLong(fields[0]), Long.parseLong(fields[1]), Integer.parseInt(fields[2]));
                    if (frame.pitcherId <= 0 || frame.pitcherStatsId <= 0 || frame.outs < 0 || frame.outs > 3) {
                        throw new IllegalStateException("Invalid earned-run reconstruction");
                    }
                    Set<Integer> occupied = new HashSet<>();
                    for (int base = 1; base <= 3; base++) {
                        int token = Integer.parseInt(fields[base + 2]);
                        if (token < 0 || token > tracker.runners.size() || (token != 0 && !occupied.add(token))) {
                            throw new IllegalStateException("Invalid reconstructed bases");
                        }
                        frame.bases[base] = token;
                    }
                    tracker.frames.add(frame);
                }
            }
            if (tracker.currentFrame != tracker.frames.size() - 1) {
                throw new IllegalStateException("Invalid current earned-run pitcher");
            }
            for (var runner : tracker.runners) {
                if (runner.pitcherFrame < 0 || runner.pitcherFrame >= tracker.frames.size()) {
                    throw new IllegalStateException("Invalid earned-run pitcher");
                }
            }
            return tracker;
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("Invalid earned-run state", ex);
        }
    }

    void validateRunners(PlayerRecord base1, PlayerRecord base2, PlayerRecord base3, Map<Long, Long> pitchers,
                         LongFunction<Long> pitcherStats) {
        for (var frame : frames) {
            if (!Long.valueOf(frame.pitcherStatsId).equals(pitcherStats.apply(frame.pitcherId))) {
                throw new IllegalStateException("Invalid earned-run pitcher");
            }
        }
        var expected = new HashSet<Long>();
        for (var runner : new PlayerRecord[] {base1, base2, base3}) {
            if (runner != null) {
                long id = runner.getId();
                expected.add(id);
                int token = activeRunner(id);
                var responsible = pitchers.get(id);
                var expectedStats = frames.get(runners.get(token - 1).pitcherFrame).pitcherStatsId;
                if (responsible == null || !Long.valueOf(expectedStats).equals(pitcherStats.apply(responsible))) {
                    throw new IllegalStateException("Invalid earned-run pitcher responsibility");
                }
            }
        }
        if (!expected.equals(activeRunners.keySet())) {
            throw new IllegalStateException("Invalid active earned-run runners");
        }
    }

    private int addRunner(long recordId, boolean error) {
        if (currentFrame < 0 || activeRunners.containsKey(recordId)) {
            throw new IllegalStateException("Invalid new earned-run runner");
        }
        runners.add(new Runner(recordId, currentFrame, ACTIVE | (error ? ERROR : 0)));
        int token = runners.size();
        activeRunners.put(recordId, token);
        return token;
    }

    private int activeRunner(long recordId) {
        var token = activeRunners.get(recordId);
        if (token == null) {
            throw new IllegalStateException("Earned-run runner not found");
        }
        return token;
    }

    private int removeActive(long recordId) {
        int token = activeRunner(recordId);
        activeRunners.remove(recordId);
        runners.get(token - 1).flags &= ~ACTIVE;
        return token;
    }

    private void move(int frameIndex, int token, int target) {
        if (target >= 4) {
            idealScore(frameIndex, token);
        } else {
            frames.get(frameIndex).bases[target] = token;
        }
    }

    private void idealScore(int frameIndex, int token) {
        var runner = runners.get(token - 1);
        if (runner.pitcherFrame == frameIndex) {
            runner.flags |= IDEAL_SCORED;
        }
    }
}
