package com.transit.trip;

import com.transit.model.CityMap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Rouler sur le réseau routier (les Uber). Chaque tronçon coûte une minute simulée.
 */
public final class Roads {

    /** Prédécesseur d'un nœud que le parcours n'a pas encore atteint. */
    private static final int UNVISITED = -1;

    private Roads() {
    }

    // FAIT Q14 (★★★) : trouver la route par un parcours en largeur (BFS) au lieu de Dijkstra — voir docs/QUESTIONS.md
    /** @return les nœuds de {@code from} à {@code to}, les deux inclus (le réseau est connexe) */
    public static List<Integer> fastestRoute(CityMap map, int from, int to) {
        return bfsRoute(map, from, to);
    }

    /**
     * Un plus court chemin par un parcours en largeur, sans file de priorité : tous les tronçons coûtent
     * pareil (une minute), donc le premier chemin qui atteint {@code to} est un plus court chemin.
     * Avec des coûts différents, il pourrait se tromper : un chemin de 2 tronçons coûteux battrait
     * un chemin de 3 tronçons bon marché, et seul Dijkstra le sait.
     *
     * <p>Le tableau {@code previous} sert à la fois de « déjà visité » (le nœud est marqué quand on
     * l'ajoute à la file, pas quand on le retire) et de mémoire du chemin : {@code previous[n]} est le nœud
     * d'où l'on a atteint {@code n}. Complexité : O(nœuds + tronçons), contre O((n + t) log n) pour Dijkstra.
     *
     * @return les nœuds de {@code from} à {@code to}, les deux inclus ({@code [from]} si {@code from == to})
     * @throws NoSuchElementException si {@code to} est inatteignable depuis {@code from}
     */
    public static List<Integer> bfsRoute(CityMap map, int from, int to) {
        int[] previous = new int[map.nodeCount()];
        Arrays.fill(previous, UNVISITED);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        previous[from] = from; // la source est son propre prédécesseur : elle compte comme visitée
        queue.addLast(from);
        while (!queue.isEmpty() && previous[to] == UNVISITED) {
            int node = queue.pollFirst();
            for (int next : map.neighbors(node)) {
                if (previous[next] == UNVISITED) {
                    previous[next] = node;
                    queue.addLast(next);
                }
            }
        }
        if (previous[to] == UNVISITED) {
            throw new NoSuchElementException("Aucune route du nœud " + from + " au nœud " + to);
        }
        return pathFromPredecessors(previous, from, to);
    }

    /** Remonte les prédécesseurs de {@code to} jusqu'à {@code from}, puis inverse pour aller de {@code from} à {@code to}. */
    private static List<Integer> pathFromPredecessors(int[] previous, int from, int to) {
        List<Integer> nodes = new ArrayList<>();
        for (int node = to; node != from; node = previous[node]) {
            nodes.add(node);
        }
        nodes.add(from);
        Collections.reverse(nodes);
        return nodes;
    }
}
