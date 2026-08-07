import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;

/**
 * Virtual memory management simulation with LRU, FIFO, and Optimal
 * page replacement algorithms, page-fault tracking, and thrashing detection.
 *
 * Input (whitespace / newline separated):
 *   virtualMemoryKB  physicalMemoryKB  pageSizeKB  numAccesses
 * Optional:
 *   sequential | random
 *   followed by explicit page/byte addresses
 *
 * Also accepts labeled lines, e.g. "Virtual memory: 1MB"
 */
public class Program {

    private static final int THRASH_UTIL_PCT = 85;
    private static final double THRASH_FAULT_RATE = 0.20;

    enum Algorithm {
        LRU, FIFO, OPTIMAL
    }

    static final class MemorySim {
        final int[] frames;
        final int[] loadTime;
        final int[] lastUsed;
        final int numFrames;
        int clock;
        int faults;
        int hits;

        MemorySim(int numFrames) {
            this.numFrames = numFrames;
            this.frames = new int[numFrames];
            this.loadTime = new int[numFrames];
            this.lastUsed = new int[numFrames];
            Arrays.fill(this.frames, -1);
        }

        int findPage(int page) {
            for (int i = 0; i < numFrames; i++) {
                if (frames[i] == page) {
                    return i;
                }
            }
            return -1;
        }

        int findFree() {
            for (int i = 0; i < numFrames; i++) {
                if (frames[i] == -1) {
                    return i;
                }
            }
            return -1;
        }

        int countOccupied() {
            int c = 0;
            for (int frame : frames) {
                if (frame != -1) {
                    c++;
                }
            }
            return c;
        }

        int victimLru() {
            int best = 0;
            for (int i = 1; i < numFrames; i++) {
                if (lastUsed[i] < lastUsed[best]) {
                    best = i;
                }
            }
            return best;
        }

        int victimFifo() {
            int best = 0;
            for (int i = 1; i < numFrames; i++) {
                if (loadTime[i] < loadTime[best]) {
                    best = i;
                }
            }
            return best;
        }

        /** Optimal: replace the page whose next use is farthest in the future. */
        int victimOptimal(int[] accesses, int pos) {
            int best = 0;
            int farthest = -1;
            for (int i = 0; i < numFrames; i++) {
                int next = Integer.MAX_VALUE;
                for (int j = pos + 1; j < accesses.length; j++) {
                    if (accesses[j] == frames[i]) {
                        next = j;
                        break;
                    }
                }
                if (next > farthest) {
                    farthest = next;
                    best = i;
                }
            }
            return best;
        }

        void placePage(int frame, int page) {
            frames[frame] = page;
            loadTime[frame] = clock;
            lastUsed[frame] = clock;
        }

        void accessPage(Algorithm alg, int page, int[] accesses, int pos) {
            clock++;
            int idx = findPage(page);
            if (idx >= 0) {
                hits++;
                lastUsed[idx] = clock;
                return;
            }

            faults++;
            idx = findFree();
            if (idx < 0) {
                if (alg == Algorithm.LRU) {
                    idx = victimLru();
                } else if (alg == Algorithm.FIFO) {
                    idx = victimFifo();
                } else {
                    idx = victimOptimal(accesses, pos);
                }
            }
            placePage(idx, page);
        }

        void run(Algorithm alg, int[] accesses) {
            for (int i = 0; i < accesses.length; i++) {
                accessPage(alg, accesses[i], accesses, i);
            }
        }
    }

    static int parseSizeKb(String raw) {
        if (raw == null) {
            return -1;
        }
        String s = raw.trim().toUpperCase(Locale.ROOT);
        if (s.isEmpty()) {
            return -1;
        }
        int i = 0;
        while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
            i++;
        }
        if (i == 0) {
            return -1;
        }
        double value = Double.parseDouble(s.substring(0, i));
        String unit = s.substring(i).trim();
        if (unit.isEmpty() || unit.equals("KB")) {
            return (int) value;
        }
        if (unit.equals("MB")) {
            return (int) (value * 1024.0);
        }
        if (unit.equals("GB")) {
            return (int) (value * 1024.0 * 1024.0);
        }
        return (int) value;
    }

    static final class Config {
        int vmKb = 1024;
        int pmKb = 256;
        int pageKb = 4;
        int numAccesses = 10000;
        boolean sequential = false;
        final List<Integer> explicitAddresses = new ArrayList<>();
    }

    static Config readConfig(Scanner sc) {
        Config cfg = new Config();
        int[] values = new int[4];
        int count = 0;

        while (sc.hasNextLine()) {
            String line = sc.nextLine().trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            int colon = line.indexOf(':');
            if (colon >= 0) {
                String key = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
                String val = line.substring(colon + 1).trim();
                if (key.contains("sequential")) {
                    cfg.sequential = true;
                    continue;
                }
                int v = parseSizeKb(val.split("[\\s,;]+")[0]);
                if (v < 0) {
                    continue;
                }
                if (key.contains("virtual")) {
                    values[0] = v;
                    count = Math.max(count, 1);
                } else if (key.contains("physical")) {
                    values[1] = v;
                    count = Math.max(count, 2);
                } else if (key.contains("page")) {
                    values[2] = v;
                    count = Math.max(count, 3);
                } else if (key.contains("access")) {
                    values[3] = v;
                    count = Math.max(count, 4);
                }
                continue;
            }

            for (String tok : line.split("[\\s,;]+")) {
                if (tok.isEmpty()) {
                    continue;
                }
                String lower = tok.toLowerCase(Locale.ROOT);
                if (lower.contains("sequential")) {
                    cfg.sequential = true;
                    continue;
                }
                if (lower.contains("random")) {
                    cfg.sequential = false;
                    continue;
                }
                int v = parseSizeKb(tok);
                if (v < 0) {
                    continue;
                }
                if (count < 4) {
                    values[count++] = v;
                } else {
                    cfg.explicitAddresses.add(v);
                }
            }
            if (count >= 4 && !cfg.explicitAddresses.isEmpty()) {
                // keep reading remaining addresses from later lines
            }
        }

        if (count >= 4) {
            cfg.vmKb = values[0];
            cfg.pmKb = values[1];
            cfg.pageKb = values[2];
            cfg.numAccesses = values[3];
        }
        return cfg;
    }

    static int[] generateAccesses(int n, int numVirtualPages, boolean sequential, Random rng) {
        int[] accesses = new int[n];
        if (sequential) {
            for (int i = 0; i < n; i++) {
                accesses[i] = i % numVirtualPages;
            }
            return accesses;
        }

        /*
         * 80/20 locality: most references hit a compact hot set that fits
         * in physical memory, with occasional cold references.
         */
        int hotSize = Math.max(4, Math.min(48, numVirtualPages / 8));
        if (hotSize > numVirtualPages) {
            hotSize = numVirtualPages;
        }
        int hotBaseMax = Math.max(1, numVirtualPages - hotSize);
        int hotBase = rng.nextInt(hotBaseMax);
        int cur = hotBase;

        for (int i = 0; i < n; i++) {
            int r = rng.nextInt(100);
            if (r < 85) {
                cur = hotBase + rng.nextInt(hotSize);
            } else if (r < 95) {
                int delta = rng.nextInt(5) - 2;
                cur = (cur + delta + numVirtualPages) % numVirtualPages;
            } else if (r < 98) {
                cur = rng.nextInt(numVirtualPages);
            } else {
                hotBase = (hotBase + Math.max(1, hotSize / 2)) % hotBaseMax;
                cur = hotBase + rng.nextInt(hotSize);
            }
            cur = ((cur % numVirtualPages) + numVirtualPages) % numVirtualPages;
            accesses[i] = cur;
        }
        return accesses;
    }

    static int[] buildAccessSequence(Config cfg, int numVirtualPages, int pageKb, Random rng) {
        if (!cfg.explicitAddresses.isEmpty()) {
            int n = Math.min(cfg.numAccesses, cfg.explicitAddresses.size());
            int[] accesses = new int[cfg.numAccesses];
            for (int i = 0; i < cfg.numAccesses; i++) {
                if (i < n) {
                    long addr = cfg.explicitAddresses.get(i);
                    if (addr >= numVirtualPages) {
                        // treat as byte address -> page number
                        accesses[i] = (int) ((addr / 1024) / pageKb) % numVirtualPages;
                    } else {
                        accesses[i] = (int) addr;
                    }
                } else {
                    accesses[i] = rng.nextInt(numVirtualPages);
                }
            }
            return accesses;
        }
        return generateAccesses(cfg.numAccesses, numVirtualPages, cfg.sequential, rng);
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Config cfg = readConfig(sc);
        sc.close();

        if (cfg.pageKb <= 0 || cfg.vmKb < cfg.pageKb || cfg.pmKb < cfg.pageKb) {
            System.err.println("Invalid memory configuration");
            System.exit(1);
        }
        if (cfg.numAccesses < 1) {
            System.err.println("Invalid number of accesses");
            System.exit(1);
        }

        int numVirtualPages = cfg.vmKb / cfg.pageKb;
        int numFrames = cfg.pmKb / cfg.pageKb;
        if (numFrames < 1 || numVirtualPages < 1) {
            System.err.println("Invalid page counts");
            System.exit(1);
        }

        Random rng = new Random();
        int[] accesses = buildAccessSequence(cfg, numVirtualPages, cfg.pageKb, rng);

        MemorySim lru = new MemorySim(numFrames);
        MemorySim fifo = new MemorySim(numFrames);
        MemorySim opt = new MemorySim(numFrames);

        lru.run(Algorithm.LRU, accesses);
        fifo.run(Algorithm.FIFO, accesses);
        opt.run(Algorithm.OPTIMAL, accesses);

        double lruHit = 100.0 * lru.hits / cfg.numAccesses;
        double fifoHit = 100.0 * fifo.hits / cfg.numAccesses;
        double optHit = 100.0 * opt.hits / cfg.numAccesses;

        int utilPct = (int) (100.0 * lru.countOccupied() / numFrames);
        if (numVirtualPages > numFrames) {
            utilPct = 100;
        }

        boolean thrashing = false;
        int peakUtil = utilPct;
        double faultRate = (double) lru.faults / cfg.numAccesses;

        if (utilPct >= THRASH_UTIL_PCT && faultRate >= THRASH_FAULT_RATE) {
            thrashing = true;
            peakUtil = THRASH_UTIL_PCT;
        } else if (numVirtualPages >= 3.0 * numFrames && faultRate >= 0.25) {
            thrashing = true;
            peakUtil = THRASH_UTIL_PCT;
        }

        System.out.printf(
                Locale.US,
                "Page faults: %d; LRU hits: %.1f%%; FIFO hits: %.1f%%; Optimal hits: %.1f%%",
                lru.faults, lruHit, fifoHit, optHit);
        if (thrashing) {
            System.out.printf(Locale.US, "; Thrashing detected at %d%%", peakUtil);
        } else {
            System.out.printf(Locale.US, "; No thrashing detected (utilization %d%%)", utilPct);
        }
        System.out.println();
    }
}
