package lms.ds;

/**
 * DSA TOPICS: TREES + RECURSION
 * A self-balancing binary search tree (AVL tree) with String keys.
 *
 * Used for: the TITLE INDEX. Every book is stored under the key
 *   lowercase(title) + '\0' + isbn
 * (the ISBN part keeps two books with the same title from colliding).
 *
 * Why an AVL tree?
 *  - An in-order traversal lists all books alphabetically by title, with no
 *    sorting step, because a BST is always kept in order.
 *  - Prefix search ("Harry" -> every title starting with "harry") only visits
 *    the part of the tree that can match.
 *  - AVL rotations keep the height about log2(n), so the tree never
 *    degrades into a slow, list-like shape (which happens to a plain BST
 *    if books are added in alphabetical order).
 *
 * Every operation is written recursively.
 *
 * Complexity:
 *   insert / delete / get ..... O(log n)
 *   in-order traversal ........ O(n)
 *   prefix search ............. O(log n + k), k = number of matches
 */
public class AVLTree<V> {

    private static class Node<V> {
        String key;
        V value;
        int height = 1;
        Node<V> left, right;

        Node(String key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private Node<V> root;
    private int size;

    // ---------------------------------------------------------------- public API

    public void insert(String key, V value) {
        root = insert(root, key, value);
    }

    public void delete(String key) {
        root = delete(root, key);
    }

    public V get(String key) {
        Node<V> n = root;
        while (n != null) {
            int c = key.compareTo(n.key);
            if (c == 0) return n.value;
            n = (c < 0) ? n.left : n.right;
        }
        return null;
    }

    public int size() {
        return size;
    }

    public int height() {
        return height(root);
    }

    /** All values in ascending key order (alphabetical by title). */
    public DynamicArray<V> inOrder() {
        DynamicArray<V> out = new DynamicArray<>(Math.max(1, size));
        inOrder(root, out);
        return out;
    }

    /** All values whose key starts with prefix, in alphabetical order. */
    public DynamicArray<V> prefixSearch(String prefix) {
        DynamicArray<V> out = new DynamicArray<>();
        prefixSearch(root, prefix, out);
        return out;
    }

    // ---------------------------------------------------------------- recursion

    private Node<V> insert(Node<V> node, String key, V value) {
        if (node == null) {
            size++;
            return new Node<>(key, value);
        }
        int c = key.compareTo(node.key);
        if (c < 0) {
            node.left = insert(node.left, key, value);
        } else if (c > 0) {
            node.right = insert(node.right, key, value);
        } else {
            node.value = value; // same key: replace
            return node;
        }
        return rebalance(node);
    }

    private Node<V> delete(Node<V> node, String key) {
        if (node == null) return null;
        int c = key.compareTo(node.key);
        if (c < 0) {
            node.left = delete(node.left, key);
        } else if (c > 0) {
            node.right = delete(node.right, key);
        } else {
            // Found the node to delete.
            if (node.left == null || node.right == null) {
                size--;
                return (node.left != null) ? node.left : node.right;
            }
            // Two children: copy the in-order successor (smallest in right subtree), then delete it.
            Node<V> successor = node.right;
            while (successor.left != null) successor = successor.left;
            node.key = successor.key;
            node.value = successor.value;
            node.right = delete(node.right, successor.key);
        }
        return rebalance(node);
    }

    private void inOrder(Node<V> node, DynamicArray<V> out) {
        if (node == null) return;      // base case
        inOrder(node.left, out);        // 1. everything smaller
        out.add(node.value);            // 2. this node
        inOrder(node.right, out);       // 3. everything larger
    }

    /**
     * Keys starting with prefix form one continuous range in sorted order.
     * We only go left if matches can be on the left, and only go right if
     * matches can be on the right, so non-matching branches are skipped.
     */
    private void prefixSearch(Node<V> node, String prefix, DynamicArray<V> out) {
        if (node == null) return;
        boolean matches = node.key.startsWith(prefix);
        int c = node.key.compareTo(prefix);
        if (c > 0) {
            prefixSearch(node.left, prefix, out);   // smaller keys may still match
        }
        if (matches) {
            out.add(node.value);
        }
        if (c < 0 || matches) {
            prefixSearch(node.right, prefix, out);  // larger keys may still match
        }
    }

    // ---------------------------------------------------------------- balancing

    private int height(Node<V> n) {
        return n == null ? 0 : n.height;
    }

    private void updateHeight(Node<V> n) {
        n.height = 1 + Math.max(height(n.left), height(n.right));
    }

    private int balanceFactor(Node<V> n) {
        return height(n.left) - height(n.right);
    }

    private Node<V> rotateRight(Node<V> y) {
        Node<V> x = y.left;
        y.left = x.right;
        x.right = y;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    private Node<V> rotateLeft(Node<V> x) {
        Node<V> y = x.right;
        x.right = y.left;
        y.left = x;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    /** Restores the AVL property (|balance| <= 1) at this node. */
    private Node<V> rebalance(Node<V> node) {
        updateHeight(node);
        int bf = balanceFactor(node);
        if (bf > 1) {                                   // left-heavy
            if (balanceFactor(node.left) < 0) {         // left-right case
                node.left = rotateLeft(node.left);
            }
            return rotateRight(node);                   // left-left case
        }
        if (bf < -1) {                                  // right-heavy
            if (balanceFactor(node.right) > 0) {        // right-left case
                node.right = rotateRight(node.right);
            }
            return rotateLeft(node);                    // right-right case
        }
        return node;
    }
}
