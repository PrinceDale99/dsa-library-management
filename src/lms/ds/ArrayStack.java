package lms.ds;

import java.util.NoSuchElementException;

/**
 * DSA TOPIC: STACKS
 * A LIFO (last in, first out) stack backed by an array.
 *
 * Used for: the Undo feature for add / edit / delete book.
 *
 * Why a stack? Undo must reverse the MOST RECENT change first, then the one
 * before it, and so on. That is exactly last-in, first-out.
 *
 * Complexity: push / pop / peek ... O(1) (push is amortized O(1))
 */
public class ArrayStack<T> {
    private Object[] data = new Object[8];
    private int top = 0; // number of items; next free slot

    public void push(T item) {
        if (top == data.length) {
            Object[] largerArray = new Object[data.length * 2];
            for (int i = 0; i < top; i++) largerArray[i] = data[i];
            data = largerArray;
        }
        data[top++] = item;
    }

    @SuppressWarnings("unchecked")
    public T pop() {
        if (isEmpty()) throw new NoSuchElementException("Stack is empty");
        T item = (T) data[--top];
        data[top] = null;
        return item;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (isEmpty()) throw new NoSuchElementException("Stack is empty");
        return (T) data[top - 1];
    }

    public boolean isEmpty() {
        return top == 0;
    }

    public int size() {
        return top;
    }
}
