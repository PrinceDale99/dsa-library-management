package lms.ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * DSA TOPIC: LINKED LISTS
 * A singly linked list with head and tail pointers.
 *
 * Used for: each borrower's borrowing history.
 *
 * Why a linked list? A history only ever grows at the end and is read from
 * start to finish. With a tail pointer, appending is O(1) and never needs to
 * copy or resize anything (unlike an array).
 *
 * Complexity:
 *   addLast / addFirst ... O(1)
 *   traversal ............ O(n)
 */
public class SinglyLinkedList<T> implements Iterable<T> {

    private static class Node<T> {
        T value;
        Node<T> next;

        Node(T value) {
            this.value = value;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    /** Appends to the end in O(1) using the tail pointer. */
    public void addLast(T value) {
        Node<T> node = new Node<>(value);
        if (head == null) {
            head = tail = node;
        } else {
            tail.next = node;
            tail = node;
        }
        size++;
    }

    /** Inserts at the front in O(1). */
    public void addFirst(T value) {
        Node<T> node = new Node<>(value);
        node.next = head;
        head = node;
        if (tail == null) {
            tail = node;
        }
        size++;
    }

    public T getFirst() {
        if (head == null) throw new NoSuchElementException();
        return head.value;
    }

    public T getLast() {
        if (tail == null) throw new NoSuchElementException();
        return tail.value;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node<T> current = head;

            public boolean hasNext() {
                return current != null;
            }

            public T next() {
                if (current == null) throw new NoSuchElementException();
                T itemValue = current.value;
                current = current.next;
                return itemValue;
            }
        };
    }
}
