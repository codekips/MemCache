package com.abworks.structures.cache;

import java.util.Optional;

public interface ICache<K,V> {
    void insert(K key, V value);
    Optional<V> get(K key);

}
