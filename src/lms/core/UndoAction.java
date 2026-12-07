package lms.core;

import lms.ds.DynamicArray;
import lms.model.Book;

/**
 * One entry on the Undo stack.
 *
 * @param type        what was done
 * @param snapshot    ADD: the added book; EDIT: the book BEFORE the edit;
 *                    DELETE: the deleted book
 * @param neighbours  DELETE only: the book's "also borrowed" graph edges, so
 *                    undo can restore them (null otherwise)
 */
public record UndoAction(Type type, Book snapshot, DynamicArray<String> neighbours) {

    public enum Type { ADD, EDIT, DELETE }
}
