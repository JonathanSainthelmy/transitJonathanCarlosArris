package com.transit.trip;

import com.transit.model.CityMap;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Optional;

/**
 * La zone desservie autour d'un arrêt : jusqu'où peut-on aller en quelques minutes ?
 *
 * <p>Chaque tronçon coûte exactement une minute simulée : « K tronçons » veut donc dire « K minutes », et
 * un simple parcours en largeur (BFS) suffit, sans file de priorité.
 */
public final class ServiceArea {

    /** Distance d'un nœud que le parcours n'a pas atteint (il sert aussi de « pas encore visité »). */
    public static final int UNREACHED = -1;

    /**
     * @param stop          l'arrêt de départ
     * @param minutes       la taille de la zone, en minutes (donc en tronçons)
     * @param intersections le nombre d'intersections à {@code minutes} tronçons ou moins, l'arrêt compris
     */
    public record Zone(int stop, int minutes, int intersections) {
    }

    private ServiceArea() {
    }

    /**
     * Parcours en largeur depuis {@code start}.
     *
     * <p>Le nœud est marqué (distance connue) au moment où on l'<em>ajoute</em> à la file, pas quand on
     * le retire : chaque nœud entre donc dans la file une seule fois. La file rend les nœuds dans l'ordre
     * de leur distance, car tous ceux à d tronçons sont servis avant ceux à d + 1.
     * Complexité : O(nœuds + tronçons).
     *
     * @return pour chaque nœud, sa distance en tronçons depuis {@code start}, ou {@link #UNREACHED}
     */
    public static int[] distancesFrom(CityMap map, int start) {
        int[] distances = new int[map.nodeCount()];
        Arrays.fill(distances, UNREACHED);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        distances[start] = 0;
        queue.addLast(start);
        while (!queue.isEmpty()) {
            int node = queue.pollFirst();
            for (int next : map.neighbors(node)) {
                if (distances[next] == UNREACHED) {
                    distances[next] = distances[node] + 1;
                    queue.addLast(next);
                }
            }
        }
        return distances;
    }

    /**
     * L'arrêt desservi par le plus de lignes (le plus petit numéro de nœud en cas d'égalité).
     *
     * @return son numéro de nœud, ou -1 si la carte n'a aucun arrêt
     */
    public static int busiestStop(CityMap map) {
        int busiest = -1;
        int mostLines = 0;
        for (int id : map.intersectionIds()) {
            int lines = map.linesAt(id).size();
            if (lines > mostLines) {
                busiest = id;
                mostLines = lines;
            }
        }
        return busiest;
    }

    /** Le nombre d'intersections (pas les points de route) à {@code minutes} tronçons ou moins. */
    public static int intersectionsWithin(CityMap map, int[] distances, int minutes) {
        int count = 0;
        for (int id : map.intersectionIds()) {
            if (distances[id] != UNREACHED && distances[id] <= minutes) {
                count++;
            }
        }
        return count;
    }

    /**
     * La zone de {@code minutes} minutes autour de l'arrêt le plus desservi. À calculer une seule fois,
     * au démarrage : la ville ne change jamais.
     *
     * @return la zone, ou rien si la carte n'a aucun arrêt
     */
    public static Optional<Zone> aroundBusiestStop(CityMap map, int minutes) {
        int stop = busiestStop(map);
        if (stop == -1) {
            return Optional.empty();
        }
        int[] distances = distancesFrom(map, stop);
        return Optional.of(new Zone(stop, minutes, intersectionsWithin(map, distances, minutes)));
    }
}
