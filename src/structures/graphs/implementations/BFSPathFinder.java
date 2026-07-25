package structures.graphs.implementations;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import structures.graphs.Graph;
import structures.graphs.PathFinder;
import structures.graphs.PathResult;
import structures.node.Node;

public class BFSPathFinder<T> implements PathFinder<T> {

    @Override
    public PathResult<T> find(Graph<T> graph, T start, T end) {
        Queue<T> queue = new LinkedList<>();
        // LinkedHashSet conserva el orden en que se visitaron los nodos (por niveles)
        Set<T> visitados = new LinkedHashSet<>();
        // Mapa de predecesores para reconstruir la ruta al finalizar
        Map<T, T> parent = new LinkedHashMap<>();

        queue.add(start);
        visitados.add(start);
        parent.put(start, null);

        while (!queue.isEmpty()) {
            T currente = queue.poll();

            if (currente.equals(end)) {
                return new PathResult<>(visitados, buildPath(parent, end));
            }

            for (Node<T> vecino : graph.getVecinos(currente)) {
                T valorVecino = vecino.getValue();
                if (!visitados.contains(valorVecino)) {
                    visitados.add(valorVecino);
                    parent.put(valorVecino, currente);
                    queue.add(valorVecino);
                }
            }
        }

        // No se encontro el destino: no hay ruta
        return new PathResult<>(visitados, new LinkedHashSet<>());
    }

    // Reconstruye la ruta caminando de destino a inicio por los predecesores
    // y la invierte para devolverla en orden de inicio a destino.
    private Set<T> buildPath(Map<T, T> parent, T end) {
        LinkedList<T> reversed = new LinkedList<>();
        for (T at = end; at != null; at = parent.get(at)) {
            reversed.addFirst(at);
        }
        return new LinkedHashSet<>(reversed);
    }
}