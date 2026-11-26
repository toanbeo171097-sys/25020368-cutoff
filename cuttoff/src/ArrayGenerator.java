import java.util.Random;

public class ArrayGenerator {
    private static final Random rand = new Random();

    public static void setSeed(long seed) {
        rand.setSeed(seed);
    }
    public static Integer[] generateRandom(int N) {
        Integer[] a = new Integer[N];
        for (int i = 0; i < N; i++) {
            a[i] = rand.nextInt(N);
        }
        return a;
    }
    public static Integer[] generateReverse(int N) {
        Integer[] a = new Integer[N];
        for (int i = 0; i < N; i++) {
            a[i] = N - i;
        }
        return a;
    }
    public static Integer[] generateAllIdentical(int N, int value) {
        Integer[] a = new Integer[N];
        for (int i = 0; i < N; i++) {
            a[i] = value;
        }
        return a;
    }
    public static Integer[] generateFewDistinct(int N, int numberOfDistinctValues) {
        Integer[] a = new Integer[N];
        for (int i = 0; i < N; i++) {
            a[i] = rand.nextInt(numberOfDistinctValues);
        }
        return a;
    }
    public static Integer[] generatePartiallySortedLogN(int N) {
        Integer[] a = generateSorted(N);
        int swaps = (int) Math.log(N);
        shufflePairs(a, swaps);
        return a;
    }
    public static Integer[] generatePartiallySortedLinear(int N) {
        Integer[] a = generateSorted(N);
        int swaps = N / 10;
        shufflePairs(a, swaps);
        return a;
    }
    public static Integer[] generateOrganPipe(int N) {
        Integer[] a = new Integer[N];
        int mid = N / 2;
        for (int i = 0; i < mid; i++) {
            a[i] = i;
        }
        for (int i = mid; i < N; i++) {
            a[i] = N - i;
        }
        return a;
    }
    public static Integer[] generateShifted(int N) {
        Integer[] a = new Integer[N];
        if (N == 0) return a;
        a[0] = N;
        for (int i = 1; i < N; i++) {
            a[i] = i;
        }
        return a;
    }
    public static String[] generateRandomStrings(int N, int length) {
        String[] a = new String[N];
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        for (int i = 0; i < N; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < length; j++) {
                sb.append(chars.charAt(rand.nextInt(chars.length())));
            }
            a[i] = sb.toString();
        }
        return a;
    }
    public static Integer[] generateSorted(int N) {
        Integer[] a = new Integer[N];
        for (int i = 0; i < N; i++) {
            a[i] = i;
        }return a;
    }
    private static void shufflePairs(Integer[] a, int numberOfSwaps) {
        int N = a.length;
        for (int i = 0; i < numberOfSwaps; i++) {
            int idx1 = rand.nextInt(N);
            int idx2 = rand.nextInt(N);
            int temp = a[idx1];
            a[idx1] = a[idx2];
            a[idx2] = temp;
        }
    }

}