import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;

public class KeyValueApplication {

    private interface KeyValueStore<K, V> {
        void put(K key, V valye);

        V get(K key);

        boolean delete(K key);

        boolean containsKey(K key);

        int size();
    }

    public static class ConcurrentLRUKeyValueStore<K, V> implements KeyValueStore<K, V> {

        private final int capacity;
        private final ConcurrentHashMap<K, V> store = new ConcurrentHashMap<>();
        private final ConcurrentLinkedDeque<K> order = new ConcurrentLinkedDeque<>();
        private final ReentrantLock evictionLock = new ReentrantLock();

        public ConcurrentLRUKeyValueStore(int capacity) {
            if (capacity <= 0)
                throw new IllegalArgumentException();
            this.capacity = capacity;
        }

        @Override
        public void put(K key, V value) {
            validate(key, value);
            store.put(key, value);
            recordAccess(key);
            evictIfNeeded();
        }

        @Override
        public V get(K key) {
            validateKey(key);
            V val = store.get(key);
            if (val != null)
                recordAccess(key);
            return val;
        }

        @Override
        public boolean delete(K key) {
            validateKey(key);
            order.remove(key);
            return store.remove(key) != null;
        }

        @Override
        public boolean containsKey(K key) {
            validateKey(key);
            return store.containsKey(key);
        }

        @Override
        public int size() {
            return store.size();
        }

        private void recordAccess(K key) {
            order.remove(key);
            order.addLast(key);
        }

        private void evictIfNeeded() {
            if (store.size() <= capacity)
                return;
            evictionLock.lock();
            try {
                while (store.size() > capacity) {
                    K eldest = order.pollFirst();
                    if (eldest != null)
                        store.remove(eldest);
                }
            } finally {
                evictionLock.unlock();
            }
        }

        private void validate(K key, V value) {
            validateKey(key);
            Objects.requireNonNull(value);
        }

        private void validateKey(K key) {
            Objects.requireNonNull(key);
        }
    }

    public static void main(String[] args) throws Exception {
        int threads = 20;
        int opsPerThread = 100_000;

        KeyValueApplication.ConcurrentLRUKeyValueStore<String, Integer> store = new KeyValueApplication.ConcurrentLRUKeyValueStore<>(1000);

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);

        long start = System.currentTimeMillis();

        for (int t = 0; t < threads; t++) {
            executor.submit(() -> {
                Random rand = new Random();
                for (int i = 0; i < opsPerThread; i++) {
                    String key = "key" + rand.nextInt(2000);
                    store.put(key, rand.nextInt());
                    store.get(key);
                }
                latch.countDown();
            });
        }

        latch.await();
        executor.shutdown();

        long end = System.currentTimeMillis();

        System.out.println("Final Size: " + store.size());
        System.out.println("Time Taken(ms): " + (end - start));
        System.out.println("Throughput ops/sec: " +
                (threads * opsPerThread * 2L * 1000) / (end - start));
    }

}