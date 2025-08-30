package com.abworks.structures.cache;

import com.abworks.structures.cache.evictions.LFUCache;

public class Driver {
    public static void main(String[] args) {
        ICache<Integer, String> lfucache = new LFUCache<>(5);
        lfucache.insert(1,"key1");
        lfucache.insert(2,"key1");
        lfucache.insert(3,"key1");
        lfucache.insert(4,"key1");
        lfucache.get(1);
        lfucache.get(3);
        lfucache.get(4);
        lfucache.insert(5, "key5");
        assert lfucache.get(2).isEmpty();
    }
}
