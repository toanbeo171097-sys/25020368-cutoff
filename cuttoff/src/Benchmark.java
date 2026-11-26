import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

/**
 * Đo CUTOFF của mergesort trên chính cài đặt Merge + Insertion trong thư mục này.
 * Mỗi trial tạo một mảng, rồi sắp xếp bản sao của cùng mảng đó với mọi CUTOFF
 * (thiết kế cặp) để chênh lệch giữa các CUTOFF không bị nhiễu bởi dữ liệu khác nhau.
 */
public class Benchmark {
    private static final long SEED = 25020368L;
    private static final int SWEEP_N = 100_000;
    private static final int STRING_N = 20_000;
    private static final int STRING_LEN = 20;
    private static final int TRIALS = 7;
    private static final int REPS = 8;
    private static final int MAX_CUTOFF = 40;
    private static final int[] DOUBLING_N = {
            12_500, 25_000, 50_000, 100_000, 200_000, 400_000, 800_000
    };
    private static final int[] DOUBLING_CUTOFFS = {0, 7, 10, 16, 24};

    public static void main(String[] args) throws IOException {
        Locale.setDefault(Locale.US);
        System.out.println("Java " + System.getProperty("java.version")
                + " | " + System.getProperty("java.vm.name")
                + " | processors=" + Runtime.getRuntime().availableProcessors());

        checkCorrectness();
        System.out.println("Kiem tra dung sap xep: DAT");

        warmup();
        Path outDir = Path.of("ket-qua");
        Files.createDirectories(outDir);

        Family[] families = integerFamilies();
        try (PrintWriter trials = writer(outDir.resolve("sweep_trials.csv"));
             PrintWriter summary = writer(outDir.resolve("sweep_summary.csv"))) {
            trials.println("family,N,cutoff,trial,time_ms");
            summary.println("family,N,cutoff,mean_ms,median_ms,stddev_ms,min_ms,max_ms");
            for (int f = 0; f < families.length; f++) {
                sweepFamily(families[f], f, SWEEP_N, trials, summary);
            }
            sweepFamily(new Family("ChuoiNgauNhien", n -> ArrayGenerator.generateRandomStrings(n, STRING_LEN)),
                    families.length, STRING_N, trials, summary);
        }

        try (PrintWriter trials = writer(outDir.resolve("doubling_trials.csv"));
             PrintWriter summary = writer(outDir.resolve("doubling_summary.csv"))) {
            trials.println("family,N,cutoff,trial,time_ms");
            summary.println("family,cutoff,N,mean_ms,median_ms,stddev_ms,ratio_to_half");
            doubling("NgauNhien", ArrayGenerator::generateRandom, 0, trials, summary);
            doubling("DaoNguoc", ArrayGenerator::generateReverse, 1, trials, summary);
        }
        System.out.println("Da ghi ket qua vao " + outDir.toAbsolutePath());
    }

    private static void sweepFamily(Family family, int familyIndex, int n,
                                    PrintWriter trials, PrintWriter summary) {
        System.out.println("Sweep " + family.name + " N=" + n);
        double[][] times = new double[MAX_CUTOFF + 1][TRIALS];
        for (int t = 0; t < TRIALS; t++) {
            ArrayGenerator.setSeed(SEED + familyIndex * 1_000_003L + t);
            Comparable[] base = family.generate(n);
            int[] order = shuffledCutoffs(familyIndex, t);
            for (int cutoff : order) {
                Merge.CUTOFF = cutoff;
                times[cutoff][t] = timeSortRepeated(base);
                trials.printf("%s,%d,%d,%d,%.4f%n", family.name, n, cutoff, t, times[cutoff][t]);
            }
            trials.flush();
        }
        for (int cutoff = 0; cutoff <= MAX_CUTOFF; cutoff++) {
            Stats s = stats(times[cutoff]);
            summary.printf("%s,%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f%n",
                    family.name, n, cutoff, s.mean, s.median, s.stddev, s.min, s.max);
        }
        summary.flush();
        Stats pure = stats(times[0]);
        int best = 0;
        double bestMean = pure.median;
        for (int cutoff = 1; cutoff <= MAX_CUTOFF; cutoff++) {
            double median = stats(times[cutoff]).median;
            if (median < bestMean) {
                bestMean = median;
                best = cutoff;
            }
        }
        System.out.printf("  trung vi cutoff 0: %.3f ms | thap nhat cutoff %d: %.3f ms | 7: %.3f ms | 10: %.3f ms%n",
                pure.median, best, bestMean, stats(times[7]).median, stats(times[10]).median);
    }

    private static int[] shuffledCutoffs(int familyIndex, int trial) {
        int[] order = new int[MAX_CUTOFF + 1];
        for (int c = 0; c <= MAX_CUTOFF; c++) {
            order[c] = c;
        }
        Random rnd = new Random(SEED + 90_000L + familyIndex * 97L + trial);
        for (int i = order.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int tmp = order[i];
            order[i] = order[j];
            order[j] = tmp;
        }
        return order;
    }

    private static void doubling(String name, IntArraySource source, int familyIndex,
                                 PrintWriter trials, PrintWriter summary) {
        System.out.println("Doubling " + name);
        for (int cutoff : DOUBLING_CUTOFFS) {
            Merge.CUTOFF = cutoff;
            double prev = -1;
            for (int n : DOUBLING_N) {
                double[] times = new double[TRIALS];
                for (int t = 0; t < TRIALS; t++) {
                    ArrayGenerator.setSeed(SEED + 50_000L + familyIndex * 1_000_003L + (long) n * 17L + t);
                    Comparable[] base = source.generate(n);
                    times[t] = timeSortRepeated(base);
                    trials.printf("%s,%d,%d,%d,%.4f%n", name, n, cutoff, t, times[t]);
                }
                Stats s = stats(times);
                double ratio = prev > 0 ? s.median / prev : Double.NaN;
                if (Double.isNaN(ratio)) {
                    summary.printf("%s,%d,%d,%.4f,%.4f,%.4f,%n", name, cutoff, n, s.mean, s.median, s.stddev);
                } else {
                    summary.printf("%s,%d,%d,%.4f,%.4f,%.4f,%.4f%n",
                            name, cutoff, n, s.mean, s.median, s.stddev, ratio);
                }
                prev = s.median;
                summary.flush();
            }
        }
    }

    private static void warmup() {
        System.out.println("Khoi dong JVM (warmup), chua ghi nhan...");
        ArrayGenerator.setSeed(SEED);
        for (int cutoff : new int[]{0, 7, 10, 16}) {
            Merge.CUTOFF = cutoff;
            for (int i = 0; i < 8; i++) {
                Merge.sort(ArrayGenerator.generateRandom(SWEEP_N));
                Merge.sort(ArrayGenerator.generateReverse(SWEEP_N / 2));
            }
        }
        Merge.CUTOFF = 10;
        for (int i = 0; i < 4; i++) {
            Merge.sort(ArrayGenerator.generateRandomStrings(STRING_N, STRING_LEN));
        }
    }

    private static void checkCorrectness() {
        int[] cutoffs = {0, 1, 2, 7, 10, 32, 100};
        for (int cutoff : cutoffs) {
            Merge.CUTOFF = cutoff;
            for (int n = 0; n <= 300; n += (n < 40 ? 1 : 37)) {
                check(ArrayGenerator.generateRandom(n), "random n=" + n);
                check(ArrayGenerator.generateReverse(n), "reverse n=" + n);
                check(ArrayGenerator.generateAllIdentical(n, 1), "identical n=" + n);
                check(ArrayGenerator.generateFewDistinct(n, 3), "few n=" + n);
                check(ArrayGenerator.generateSorted(n), "sorted n=" + n);
                check(ArrayGenerator.generateOrganPipe(n), "organ n=" + n);
                check(ArrayGenerator.generateShifted(n), "shifted n=" + n);
                if (n > 0) {
                    check(ArrayGenerator.generatePartiallySortedLogN(n), "plog n=" + n);
                    check(ArrayGenerator.generatePartiallySortedLinear(n), "plin n=" + n);
                    check(ArrayGenerator.generateRandomStrings(Math.min(n, 80), 8), "string");
                }
            }
            Insertion.sort(new Integer[]{4, 1, 3, 2});
        }
        Merge.CUTOFF = 0;
        check(ArrayGenerator.generateRandom(100_000), "random 100k cutoff 0");
        Merge.CUTOFF = 7;
        check(ArrayGenerator.generateReverse(100_000), "reverse 100k cutoff 7");
        Merge.CUTOFF = 10;
        check(ArrayGenerator.generateRandom(100_000), "random 100k cutoff 10");
        Merge.CUTOFF = 32;
        check(ArrayGenerator.generateFewDistinct(100_000, 3), "few 100k cutoff 32");
    }

    private static void check(Comparable[] original, String label) {
        Comparable[] got = original.clone();
        Comparable[] expect = original.clone();
        Arrays.sort(expect);
        Merge.sort(got);
        if (got.length != expect.length) {
            throw new IllegalStateException("Sai do dai: " + label);
        }
        for (int i = 0; i < got.length; i++) {
            if (!got[i].equals(expect[i])) {
                throw new IllegalStateException("Sap xep sai tai " + label + " cutoff=" + Merge.CUTOFF + " i=" + i);
            }
        }
    }

    private static double timeSortRepeated(Comparable[] base) {
        Comparable[][] copies = new Comparable[REPS][];
        for (int i = 0; i < REPS; i++) {
            copies[i] = base.clone();
        }
        long start = System.nanoTime();
        for (int i = 0; i < REPS; i++) {
            Merge.sort(copies[i]);
        }
        return (System.nanoTime() - start) / 1_000_000.0 / REPS;
    }

    private static Stats stats(double[] values) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        double sum = 0;
        for (double v : values) {
            sum += v;
            if (v < min) min = v;
            if (v > max) max = v;
        }
        double mean = sum / values.length;
        double acc = 0;
        for (double v : values) {
            double d = v - mean;
            acc += d * d;
        }
        double stddev = Math.sqrt(acc / (values.length - 1));
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        double median = sorted.length % 2 == 1
                ? sorted[sorted.length / 2]
                : 0.5 * (sorted[sorted.length / 2 - 1] + sorted[sorted.length / 2]);
        return new Stats(mean, median, stddev, min, max);
    }

    private static PrintWriter writer(Path path) throws IOException {
        return new PrintWriter(Files.newBufferedWriter(path, StandardCharsets.UTF_8));
    }

    private static Family[] integerFamilies() {
        return new Family[]{
                new Family("NgauNhien", ArrayGenerator::generateRandom),
                new Family("DaoNguoc", ArrayGenerator::generateReverse),
                new Family("GiongNhau", n -> ArrayGenerator.generateAllIdentical(n, 1)),
                new Family("ItGiaTri", n -> ArrayGenerator.generateFewDistinct(n, 3)),
                new Family("DaSapXep", ArrayGenerator::generateSorted),
                new Family("SapMotPhanLog", ArrayGenerator::generatePartiallySortedLogN),
                new Family("SapMotPhanTuyenTinh", ArrayGenerator::generatePartiallySortedLinear),
                new Family("HinhOng", ArrayGenerator::generateOrganPipe),
                new Family("LechVong", ArrayGenerator::generateShifted)
        };
    }

    private interface IntArraySource {
        Comparable[] generate(int n);
    }

    private static final class Family implements IntArraySource {
        final String name;
        final IntArraySource source;

        Family(String name, IntArraySource source) {
            this.name = name;
            this.source = source;
        }

        public Comparable[] generate(int n) {
            return source.generate(n);
        }
    }

    private static final class Stats {
        final double mean;
        final double median;
        final double stddev;
        final double min;
        final double max;

        Stats(double mean, double median, double stddev, double min, double max) {
            this.mean = mean;
            this.median = median;
            this.stddev = stddev;
            this.min = min;
            this.max = max;
        }
    }
}
