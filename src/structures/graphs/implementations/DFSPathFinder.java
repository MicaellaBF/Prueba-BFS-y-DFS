package structures.graphs.implementations;
import java.util.LinkedHashSet;
import java.util.Set;
import structures.graphs.Graph;
import structures.graphs.PathFinder;
import structures.graphs.PathResult;
import structures.node.Node;

public class DFSPathFinder<T> implements PathFinder<T> {

    @Override
    public PathResult<T> find(Graph<T> graph, T start, T end) {
        // LinkedHashSet conserva el orden real de exploracion en profundidad
        Set<T> visited = new LinkedHashSet<>();
        Set<T> path = new LinkedHashSet<>();

        boolean encontrado = dfs(graph, start, end, visited, path);

        if (!encontrado) {
            path.clear();
        }
        return new PathResult<>(visited, path);
    }

    private boolean dfs(Graph<T> graph, T currente, T end, Set<T> visited, Set<T> path) {
        visited.add(currente);
        path.add(currente);

        if (currente.equals(end)) {
            return true;
        }

        for (Node<T> vecino : graph.getVecinos(currente)) {
            T valorVecino = vecino.getValue();
            if (!visited.contains(valorVecino)) {
                boolean encontrado = dfs(graph, valorVecino, end, visited, path);
                if (encontrado) {
                    return true;
                }
            }
        }

        // Retroceso: esta rama no condujo al destino
        path.remove(currente);
        return false;
    }
}