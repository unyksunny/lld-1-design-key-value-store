import java.util.*;

public class KeyValueApplication {

    private interface KeyValueInterface<K, V>{
        void put(K key, V valye);
        V get(K key);
        boolean delete(K key);
        boolean containsKey(K key);
        int size();
    }

    private class InMemoryKeyValueStore<K, V> implements KeyValueInterface<K, V>{
        private final Map<K, V> store = new HashMap<>();

        @Override
        public void put(K key, V value){
            validate(key, value);
            store.put(key, value);
        }
        
        @Override
        public V get(K key) {
            validateKey(key);
            return store.get(key);
        }

        @Override
        public boolean delete(K key) {
            validateKey(key);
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

        private void validateKey(K key){
            Objects.requireNonNull(key, "Key cannot be null");
        }

        private void validate(K key, V value){
            validateKey(key);
            Objects.requireNonNull(value, "Value cannot be null");

        }
    }



    public static void main(String[] args) {
        
    }
}