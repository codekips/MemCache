package com.abworks.structures.cache;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public abstract class AbstractInmemCache<K,V> implements ICache<K,V> {
    protected Map<K,V> keyValMap;
    private int capacity;
    private static int DEFAULT_CAPACITY = 5;
    protected AbstractInmemCache(){
        this(DEFAULT_CAPACITY);
    }
    protected AbstractInmemCache(int capacity){
        this.capacity = capacity;
        this.keyValMap = new HashMap<>(this.capacity);
        this.initialize();
    }

    protected void initialize() {
    }

    @Override
    public void insert(K key, V value){
        if (isFull())
            evict();
        preWrite(key);
        keyValMap.put(key, value);
    }



    public boolean isFull(){
        return keyValMap.size() == this.capacity - 1;
    }
    @Override
    public Optional<V> get(K key){
        if (!keyValMap.containsKey(key))
            return Optional.empty();
        preRead(key);
        return Optional.of(keyValMap.get(key));
    }

    protected boolean remove(K key){
        if (!keyValMap.containsKey(key))
            return false;

        keyValMap.remove(key);
        return true;
    }

    protected void preRead(K key) {
    }
    protected void preWrite(K key) {
    }

    public abstract void evict();

}
