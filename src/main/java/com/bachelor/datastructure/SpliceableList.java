package com.bachelor.datastructure;

import java.util.*;
import java.util.function.Consumer;

/**
 * Doubly-linked list that supports O(1) concatenation via {@link #splice(SpliceableList)}.
 * Not thread-safe (by design: one thread owns one list per round).
 */
public class SpliceableList<E> extends AbstractSequentialList<E> {

    private static final class Node<E> {
        E item;
        Node<E> prev;
        Node<E> next;

        Node(Node<E> prev, E item, Node<E> next) {
            this.prev = prev;
            this.item = item;
            this.next = next;
        }
    }

    private Node<E> head;
    private Node<E> tail;
    private int size;

    // ---------------------------------------------------------------- O(1) ops

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public boolean add(E e) {
        linkLast(e);
        return true;
    }

    @Override
    public void addFirst(E e) {
        Node<E> h = head;
        Node<E> n = new Node<>(null, e, h);
        head = n;
        if (h == null) tail = n; else h.prev = n;
        size++;
        modCount++;
    }

    @Override
    public E getFirst() {
        if (head == null) throw new NoSuchElementException();
        return head.item;
    }

    @Override
    public E getLast() {
        if (tail == null) throw new NoSuchElementException();
        return tail.item;
    }

    /**
     * Moves all elements of {@code other} to the end of this list in O(1).
     * No elements are copied: this list's last node is linked to other's first node.
     * After the call {@code other} is empty (ownership of the nodes is transferred).
     */
    public void splice(SpliceableList<E> other) {
        if (other == this) {
            throw new IllegalArgumentException("Cannot splice a list into itself");
        }
        if (other.size == 0) return;

        if (this.size == 0) {
            this.head = other.head;
        } else {
            this.tail.next = other.head;
            other.head.prev = this.tail;
        }
        this.tail = other.tail;
        this.size += other.size;
        this.modCount++;

        other.clear();
    }

    @Override
    public void clear() {
        head = tail = null;
        size = 0;
        modCount++;
    }

    private void linkLast(E e) {
        Node<E> t = tail;
        Node<E> n = new Node<>(t, e, null);
        tail = n;
        if (t == null) head = n; else t.next = n;
        size++;
        modCount++;
    }

    private void linkBefore(E e, Node<E> succ) {
        Node<E> pred = succ.prev;
        Node<E> n = new Node<>(pred, e, succ);
        succ.prev = n;
        if (pred == null) head = n; else pred.next = n;
        size++;
        modCount++;
    }

    private void unlink(Node<E> x) {
        Node<E> prev = x.prev;
        Node<E> next = x.next;
        if (prev == null) head = next; else { prev.next = next; x.prev = null; }
        if (next == null) tail = prev; else { next.prev = prev; x.next = null; }
        x.item = null;
        size--;
        modCount++;
    }

    private Node<E> node(int index) {
        // walk from the closer end
        if (index < (size >> 1)) {
            Node<E> x = head;
            for (int i = 0; i < index; i++) x = x.next;
            return x;
        } else {
            Node<E> x = tail;
            for (int i = size - 1; i > index; i--) x = x.prev;
            return x;
        }
    }

    @Override
    public ListIterator<E> listIterator(int index) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        }
        return new Itr(index);
    }

    @Override
    public void forEach(Consumer<? super E> action) {
        Objects.requireNonNull(action);
        for (Node<E> x = head; x != null; x = x.next) action.accept(x.item);
    }

    private final class Itr implements ListIterator<E> {
        private Node<E> next;
        private Node<E> lastReturned;
        private int nextIndex;
        private int expectedModCount = modCount;

        Itr(int index) {
            this.next = (index == size) ? null : node(index);
            this.nextIndex = index;
        }

        @Override public boolean hasNext()     { return nextIndex < size; }
        @Override public boolean hasPrevious() { return nextIndex > 0; }
        @Override public int nextIndex()       { return nextIndex; }
        @Override public int previousIndex()   { return nextIndex - 1; }

        @Override
        public E next() {
            checkForComodification();
            if (!hasNext()) throw new NoSuchElementException();
            lastReturned = next;
            next = next.next;
            nextIndex++;
            return lastReturned.item;
        }

        @Override
        public E previous() {
            checkForComodification();
            if (!hasPrevious()) throw new NoSuchElementException();
            lastReturned = next = (next == null) ? tail : next.prev;
            nextIndex--;
            return lastReturned.item;
        }

        @Override
        public void remove() {
            checkForComodification();
            if (lastReturned == null) throw new IllegalStateException();
            Node<E> lastNext = lastReturned.next;
            unlink(lastReturned);
            if (next == lastReturned) next = lastNext;   // after previous()
            else nextIndex--;                            // after next()
            lastReturned = null;
            expectedModCount++;
        }

        @Override
        public void set(E e) {
            if (lastReturned == null) throw new IllegalStateException();
            checkForComodification();
            lastReturned.item = e;
        }

        @Override
        public void add(E e) {
            checkForComodification();
            lastReturned = null;
            if (next == null) linkLast(e); else linkBefore(e, next);
            nextIndex++;
            expectedModCount++;
        }

        private void checkForComodification() {
            if (modCount != expectedModCount) throw new ConcurrentModificationException();
        }
    }
}