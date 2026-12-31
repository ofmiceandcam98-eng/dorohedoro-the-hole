import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordedStackTrace;
import jdk.jfr.consumer.RecordedThread;
import jdk.jfr.consumer.RecordingFile;

/**
 * Ranks where CPU samples and allocations go in a flight recording, for the Phase 8 report.
 *   java tools/perf/JfrHotspots.java <file.jfr> [threadRegex] [top]
 * threadRegex picks the threads counted (default: all). Prints, for those threads:
 *  - samples per thread group;
 *  - mod methods by inclusive share (a sample counts once for every distinct mod method on its stack);
 *  - samples attributed to the nearest mod frame (the mod code's own cost plus the vanilla calls it makes);
 *  - all methods by self share (the leaf frame);
 *  - allocation weight by class and by nearest mod frame.
 * Mod frames are those in com.dorohedoro.
 */
public final class JfrHotspots {
    private static final String MOD = "com.dorohedoro.";

    public static void main(String[] args) throws Exception {
        Path file = Path.of(args[0]);
        Pattern threads = args.length > 1 ? Pattern.compile(args[1]) : Pattern.compile(".*");
        int top = args.length > 2 ? Integer.parseInt(args[2]) : 30;
        if (args.length > 4 && args[3].equals("groups")) {
            groups(file, threads, args[4]);
            return;
        }
        if (args.length > 4 && args[3].equals("incl")) {
            inclusive(file, threads, top, Pattern.compile(args[4]));
            return;
        }
        if (args.length > 3) {
            stacks(file, threads, top, Pattern.compile(args[3]), args.length > 4 ? Integer.parseInt(args[4]) : 12,
                    args.length > 5 && args[5].equals("alloc"));
            return;
        }

        Map<String, Long> groups = new HashMap<>();
        Map<String, Long> inclusive = new HashMap<>();
        Map<String, Long> nearest = new HashMap<>();
        Map<String, Long> self = new HashMap<>();
        Map<String, Long> allocClass = new HashMap<>();
        Map<String, Long> allocNearest = new HashMap<>();
        long samples = 0, allocTotal = 0, truncated = 0;

        try (RecordingFile rf = new RecordingFile(file)) {
            while (rf.hasMoreEvents()) {
                RecordedEvent e = rf.readEvent();
                String type = e.getEventType().getName();
                boolean exec = type.equals("jdk.ExecutionSample");
                boolean alloc = type.equals("jdk.ObjectAllocationSample");
                if (!exec && !alloc) continue;
                RecordedThread t = exec ? e.getThread("sampledThread") : e.getThread("eventThread");
                String tname = t == null ? "?" : t.getJavaName() == null ? t.getOSName() : t.getJavaName();
                if (tname == null) tname = "?";
                if (!threads.matcher(tname).find()) continue;
                RecordedStackTrace st = e.getStackTrace();
                if (st == null) continue;
                List<RecordedFrame> frames = st.getFrames();
                // The recorder's own class instrumentation when a recording starts is not the game's cost.
                if (frames.stream().anyMatch(f -> f.getMethod().getType().getName().startsWith("jdk.jfr."))) continue;
                if (exec) {
                    samples++;
                    if (st.isTruncated()) truncated++;
                    groups.merge(group(tname), 1L, Long::sum);
                    if (!frames.isEmpty()) self.merge(name(frames.get(0)), 1L, Long::sum);
                    Set<String> seen = new HashSet<>();
                    String near = null;
                    for (RecordedFrame f : frames) {
                        if (!f.isJavaFrame()) continue;
                        String n = name(f);
                        if (n.startsWith(MOD)) {
                            if (near == null) near = n;
                            if (seen.add(n)) inclusive.merge(n, 1L, Long::sum);
                        }
                    }
                    nearest.merge(near == null ? "(no mod frame)" : near, 1L, Long::sum);
                } else {
                    long w = e.getLong("weight");
                    allocTotal += w;
                    allocClass.merge(e.getClass("objectClass").getName(), w, Long::sum);
                    String near = null;
                    for (RecordedFrame f : frames) {
                        if (!f.isJavaFrame()) continue;
                        String n = name(f);
                        if (n.startsWith(MOD)) { near = n; break; }
                    }
                    allocNearest.merge(near == null ? "(no mod frame)" : near, w, Long::sum);
                }
            }
        }
        System.out.printf("file=%s threads=/%s/ samples=%d truncated_stacks=%d alloc_weight_mb=%.1f%n",
                file.getFileName(), threads.pattern(), samples, truncated, allocTotal / 1048576.0);
        print("samples by thread group", groups, samples, top);
        print("mod methods, inclusive share of samples", inclusive, samples, top);
        print("samples by nearest mod frame", nearest, samples, top);
        print("methods by self share", self, samples, top);
        print("allocation by class (weight)", allocClass, allocTotal, top);
        print("allocation by nearest mod frame (weight)", allocNearest, allocTotal, top);
    }

    /**
     * The commonest stacks (leaf first, {@code depth} frames) among samples whose leaf method, or for allocations the
     * allocated class, matches {@code leaf}. Use it to find who calls a hot vanilla method.
     *   java tools/perf/JfrHotspots.java <file.jfr> <threadRegex> <top> <leafRegex> [depth] [alloc]
     */
    private static void stacks(Path file, Pattern threads, int top, Pattern leaf, int depth, boolean alloc) throws Exception {
        Map<String, Long> byStack = new HashMap<>();
        long total = 0;
        try (RecordingFile rf = new RecordingFile(file)) {
            while (rf.hasMoreEvents()) {
                RecordedEvent e = rf.readEvent();
                String type = e.getEventType().getName();
                if (!type.equals(alloc ? "jdk.ObjectAllocationSample" : "jdk.ExecutionSample")) continue;
                RecordedThread t = alloc ? e.getThread("eventThread") : e.getThread("sampledThread");
                String tname = t == null || t.getJavaName() == null ? "?" : t.getJavaName();
                if (!threads.matcher(tname).find()) continue;
                RecordedStackTrace st = e.getStackTrace();
                if (st == null || st.getFrames().isEmpty()) continue;
                String key = alloc ? e.getClass("objectClass").getName() : name(st.getFrames().get(0));
                if (!leaf.matcher(key).find()) continue;
                long w = alloc ? e.getLong("weight") : 1;
                total += w;
                StringBuilder sb = new StringBuilder(alloc ? "[" + key + "]\n" : "");
                int n = 0;
                for (RecordedFrame f : st.getFrames()) {
                    if (n++ >= depth) break;
                    sb.append("      ").append(name(f)).append(':').append(f.getLineNumber()).append('\n');
                }
                byStack.merge(sb.toString(), w, Long::sum);
            }
        }
        System.out.printf("leaf=/%s/ matched=%d%n", leaf.pattern(), total);
        List<Map.Entry<String, Long>> list = new ArrayList<>(byStack.entrySet());
        list.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        for (int i = 0; i < Math.min(top, list.size()); i++) {
            System.out.printf("%6.2f%%  %d%n%s", 100.0 * list.get(i).getValue() / total, list.get(i).getValue(), list.get(i).getKey());
        }
    }

    /**
     * Inclusive share of every method (any package) whose name matches {@code methods}: a sample counts once per
     * distinct matching method on its stack. For breaking vanilla's tick into phases.
     *   java tools/perf/JfrHotspots.java <file.jfr> <threadRegex> <top> incl <methodRegex>
     */
    private static void inclusive(Path file, Pattern threads, int top, Pattern methods) throws Exception {
        Map<String, Long> counts = new HashMap<>();
        long total = 0;
        try (RecordingFile rf = new RecordingFile(file)) {
            while (rf.hasMoreEvents()) {
                RecordedEvent e = rf.readEvent();
                if (!e.getEventType().getName().equals("jdk.ExecutionSample")) continue;
                RecordedThread t = e.getThread("sampledThread");
                String tname = t == null || t.getJavaName() == null ? "?" : t.getJavaName();
                if (!threads.matcher(tname).find()) continue;
                RecordedStackTrace st = e.getStackTrace();
                if (st == null) continue;
                if (st.getFrames().stream().anyMatch(f -> f.getMethod().getType().getName().startsWith("jdk.jfr."))) continue;
                total++;
                Set<String> seen = new HashSet<>();
                for (RecordedFrame f : st.getFrames()) {
                    String n = name(f);
                    if (methods.matcher(n).find() && seen.add(n)) counts.merge(n, 1L, Long::sum);
                }
            }
        }
        print("inclusive share, methods matching /" + methods.pattern() + "/", counts, total, top);
    }

    /**
     * Share of samples with at least one frame matching each named group, so overlapping methods count once:
     *   java tools/perf/JfrHotspots.java <file.jfr> <threadRegex> 0 groups "name=regex;name=regex"
     * Prints one line per group: name, percent, samples, total samples.
     */
    private static void groups(Path file, Pattern threads, String spec) throws Exception {
        List<String> names = new ArrayList<>();
        List<List<Pattern>> patterns = new ArrayList<>();
        for (String part : spec.split(";")) {
            int eq = part.indexOf('=');
            names.add(part.substring(0, eq));
            // "a&&b": the sample's stack must have a frame matching each part.
            List<Pattern> all = new ArrayList<>();
            for (String p : part.substring(eq + 1).split("&&")) all.add(Pattern.compile(p));
            patterns.add(all);
        }
        long[] hits = new long[names.size()];
        long total = 0;
        try (RecordingFile rf = new RecordingFile(file)) {
            while (rf.hasMoreEvents()) {
                RecordedEvent e = rf.readEvent();
                if (!e.getEventType().getName().equals("jdk.ExecutionSample")) continue;
                RecordedThread t = e.getThread("sampledThread");
                String tname = t == null || t.getJavaName() == null ? "?" : t.getJavaName();
                if (!threads.matcher(tname).find()) continue;
                RecordedStackTrace st = e.getStackTrace();
                if (st == null) continue;
                List<String> frames = new ArrayList<>();
                for (RecordedFrame f : st.getFrames()) frames.add(name(f));
                if (frames.stream().anyMatch(n -> n.startsWith("jdk.jfr."))) continue;
                total++;
                for (int i = 0; i < patterns.size(); i++) {
                    if (patterns.get(i).stream().allMatch(p -> frames.stream().anyMatch(n -> p.matcher(n).find()))) hits[i]++;
                }
            }
        }
        for (int i = 0; i < names.size(); i++) {
            System.out.printf("%s\t%.2f\t%d\t%d%n", names.get(i), total == 0 ? 0 : 100.0 * hits[i] / total, hits[i], total);
        }
    }

    private static String group(String thread) {
        if (thread.startsWith("Worker-Main")) return "Worker-Main-*";
        if (thread.startsWith("IO-Worker")) return "IO-Worker-*";
        if (thread.startsWith("Netty")) return "Netty-*";
        if (thread.contains("GC") || thread.startsWith("G1")) return "GC";
        return thread.replaceAll("[-#]?\\d+$", "-*");
    }

    private static String name(RecordedFrame f) {
        return f.getMethod().getType().getName() + "." + f.getMethod().getName();
    }

    private static void print(String title, Map<String, Long> map, long total, int top) {
        System.out.println();
        System.out.println("== " + title);
        List<Map.Entry<String, Long>> list = new ArrayList<>(map.entrySet());
        list.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        for (int i = 0; i < Math.min(top, list.size()); i++) {
            var en = list.get(i);
            System.out.printf("%6.2f%%  %10d  %s%n", total == 0 ? 0 : 100.0 * en.getValue() / total, en.getValue(), en.getKey());
        }
    }
}
