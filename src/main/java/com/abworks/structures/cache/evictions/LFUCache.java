package com.abworks.structures.cache.evictions;

import com.abworks.structures.cache.AbstractInmemCache;
import com.abworks.structures.cache.CacheEvictionPolicy;
import com.abworks.structures.cache.exceptions.CacheInternalException;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public class LFUCache<K extends Comparable<? super K>, V> extends AbstractInmemCache<K, V> implements CacheEvictionPolicy {


    TreeMap<Integer, SortedFreqLinkedList<K>> keyFrequencyDLLMap;
    Map<K, FreqNode<K>> keyToFreqNodeMap;

    static class FreqNode<K> {
        int freq;
        K key;
        FreqNode<K> next;
        FreqNode<K> prev;

        public FreqNode(K key, int freq) {
            this.key = key;
            this.freq = freq;
            this.next = null;
            this.prev = null;
        }

        public FreqNode(K key) {
            this(key, 0);
        }
    }


    static class SortedFreqLinkedList<K> {
        FreqNode<K> head, tail;
        int size;

        public SortedFreqLinkedList() {
            this.head = null;
            this.tail = null;
            this.size = 0;
        }

        public void insertOnTail(FreqNode<K> newNode) {
            __add(newNode);
        }

        public FreqNode<K> getHead() {
            return head;
        }

        private void __add(FreqNode<K> newNode) {
            FreqNode<K> prevTail = this.tail;
            this.tail = newNode;
            if (head == null)
                head = tail;
            if (prevTail != null) {
                prevTail.next = this.tail;
                this.tail.prev = prevTail;
            }
            this.size ++;

        }

        private void __delete() {
            if (head == null) return;
            FreqNode<K> tempNode = head;
            while (tempNode != null) {
                FreqNode<K> next = tempNode.next;
                tempNode.next = null;
                tempNode = next;
            }
            head = tail = null;
            this.size = 0;
        }

        public void removeHead() {
            FreqNode<K> prevHead = this.head;
            if (prevHead != null) {
                this.head = prevHead.next;
                prevHead.next = null;
            }
            size--;
        }

        // Assert this node belongs to the list.
        // Remove node by adjusting pointers.
        public void removeNode(FreqNode<K> oldFrequencyNode) {
            if (head == null) return;
            assert oldFrequencyNode.freq == head.freq;
            if (size == 1)
                __delete();
            else {
                if (head == oldFrequencyNode) {
                    head = head.next;
                    if (head != null) head.prev = null;
                } else if (tail == oldFrequencyNode) {
                    tail = tail.prev;
                    if (tail != null) tail.next = null;
                }
                else {
//                   neither head nor tail. Also size > 1. Middle Node
                    var previous = oldFrequencyNode.prev;
                    var nextNode = oldFrequencyNode.next;
                    previous.next = nextNode;
                    nextNode.prev = previous;
                }
                oldFrequencyNode.next = null;
                oldFrequencyNode.prev = null;

                this.size--;
            }
        }
    }

    public LFUCache() {
        super();
    }

    public LFUCache(int capacity) {
        super(capacity);
    }

    @Override
    protected void initialize() {
        this.keyFrequencyDLLMap = new TreeMap<>();
        this.keyToFreqNodeMap = new HashMap<>();
    }

    @Override
    public void evict() {
        int minFrequency = this.keyFrequencyDLLMap.firstKey();
        System.out.printf("Element of lowest frequency to be evicted . freq=%d \n", minFrequency);

        if (this.keyFrequencyDLLMap.get(minFrequency).size > 0) {
            FreqNode<K> headOfLowestPriority = this.keyFrequencyDLLMap.get(minFrequency).head;
            K key = headOfLowestPriority.key;
            boolean evicted = this.remove(key);
            if (!evicted)
                throw new CacheInternalException("strategy=LFU, eviction failed.");
            System.out.printf("Key evicted. key=%s, frequency=%d \n", key, minFrequency);
            this.keyFrequencyDLLMap.get(minFrequency).removeHead();
        }
        if (this.keyFrequencyDLLMap.get(minFrequency).size == 0) {
            this.keyFrequencyDLLMap.remove(minFrequency);
            System.out.printf("Freq removed from the freqmap table, frequency=%d \n", minFrequency);
        }
    }

    private FreqNode<K> incrementFrequencyForKey(K key) {
        int oldFrequency = 0;
        if (keyToFreqNodeMap.containsKey(key)) {
            FreqNode<K> oldFrequencyNode = this.keyToFreqNodeMap.get(key);
            oldFrequency = oldFrequencyNode.freq;
            this.keyFrequencyDLLMap.get(oldFrequency).removeNode(oldFrequencyNode);
        }
        // Removed if the key was present. Now increment the frequency, and add to relevant list
        int newFrequency = oldFrequency + 1;
        if (!this.keyFrequencyDLLMap.containsKey(newFrequency))
            this.keyFrequencyDLLMap.put(newFrequency, new SortedFreqLinkedList<>());
        FreqNode<K> freqNode = new FreqNode<>(key, newFrequency);
        this.keyFrequencyDLLMap.get(newFrequency).insertOnTail(freqNode);
        keyToFreqNodeMap.put(key, freqNode);
        return freqNode;
    }

    @Override
    public void preWrite(K key) {
        FreqNode<K> newFreq = incrementFrequencyForKey(key);
        System.out.printf("Write path. Frequency incremented. key=%s, freq=%s \n", key, newFreq.freq);
    }


    @Override
    public void preRead(K key) {
        FreqNode<K> newFreq = incrementFrequencyForKey(key);
        System.out.printf("Read path. Frequency incremented. key=%s, freq=%s \n", key, newFreq.freq);
    }
}
