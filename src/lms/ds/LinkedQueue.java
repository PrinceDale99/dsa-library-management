package lms.ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * DSA TOPIC: QUEUES
 * A FIFO (first in, first out) queue built from linked nodes.
 *
 * Used for: the reshelving cart. A returned book goes into the cart; staff
 * put books back on the shelf in the order they were returned. A copy only
 * becomes "available" again once it is reshelved.
 *
 * Why a queue? First returned = first reshelved. That is fair and matches
 * how a real returns cart works.
 *
 * Complexity: enqueue / dequeue / peek ... O(1)
 */
public class LinkedQueue<T> implements Iterable<T> {

    private static class Node<T> {
        T value;
        Node<T> next;

        Node(T value) {
            this.value = value;
        }
    }

    private Node<T> front; // dequeue from here
    private Node<T> rear;  // enqueue here
    private int size;

    public void enqueue(T value) {
        Node<T> node = new Node<>(value);
        if (rear == null) {
            front = rear = node;
        } else {
            rear.next = node;
            rear = node;
        }
        size++;
    }

    public T dequeue() {
        if (front == null) throw new NoSuchElementException("Queue is empty");
        T frontValue = front.value;
        front = front.next;
        if (front == null) rear = null;
        size--;
        return frontValue;
    }

    public T peek() {
        if (front == null) throw new NoSuchElementException("Queue is empty");
        return front.value;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node<T> current = front;

            public boolean hasNext() {
                return current != null;
            }

            public T next() {
                if (current == null) throw new NoSuchElementException();
                T frontValue = current.value;
                current = current.next;
                return frontValue;
            }
        };
    }
}
