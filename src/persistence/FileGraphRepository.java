package persistence;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import models.MapPoint;
import structures.graphs.Graph;
import structures.node.Node;

/**
 * Persistencia basada en dos archivos de texto plano (CSV):
 * nodes.csv  -> id,x,y
 * edges.csv  -> from,to,bidirectional
 *
 * El controlador y los algoritmos no leen estos archivos directamente,
 * solo interactuan con esta clase a traves de GraphRepository.
 */
public class FileGraphRepository implements GraphRepository {

    private final File nodesFile;
    private final File edgesFile;

    public FileGraphRepository(String nodesPath, String edgesPath) {
        this.nodesFile = new File(nodesPath);
        this.edgesFile = new File(edgesPath);
    }

    @Override
    public Graph<MapPoint> load() throws IOException {
        Graph<MapPoint> graph = new Graph<>();
        Map<String, MapPoint> byId = new LinkedHashMap<>();

        if (!nodesFile.exists() || !edgesFile.exists()) {
            // No hay configuracion previa: se devuelve un grafo vacio
            return graph;
        }

        // ---- Cargar nodos ----
        Set<String> idsVistos = new HashSet<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(nodesFile))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first && line.toLowerCase().startsWith("id,")) {
                    first = false;
                    continue; // saltar encabezado si existe
                }
                first = false;
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split(",");
                if (parts.length < 3) continue; // dato incompleto, se ignora

                String id = parts[0].trim();
                if (id.isEmpty() || idsVistos.contains(id)) continue; // vacio o repetido

                try {
                    int x = Integer.parseInt(parts[1].trim());
                    int y = Integer.parseInt(parts[2].trim());
                    MapPoint point = new MapPoint(id, x, y);
                    graph.add(point);
                    byId.put(id, point);
                    idsVistos.add(id);
                } catch (NumberFormatException e) {
                    // coordenadas invalidas: se ignora la fila
                }
            }
        }

        // ---- Cargar conexiones ----
        try (BufferedReader reader = new BufferedReader(new FileReader(edgesFile))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first && line.toLowerCase().startsWith("from,")) {
                    first = false;
                    continue;
                }
                first = false;
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split(",");
                if (parts.length < 3) continue;

                String fromId = parts[0].trim();
                String toId = parts[1].trim();
                boolean bidirectional = Boolean.parseBoolean(parts[2].trim());

                MapPoint from = byId.get(fromId);
                MapPoint to = byId.get(toId);
                if (from == null || to == null) {
                    // referencia a un nodo inexistente: se ignora la conexion
                    continue;
                }

                if (bidirectional) {
                    graph.addEdge(from, to);
                } else {
                    graph.addEdgeUni(from, to);
                }
            }
        }

        return graph;
    }

    @Override
    public void save(Graph<MapPoint> graph) throws IOException {
        nodesFile.getParentFile().mkdirs();

        // ---- Guardar nodos ----
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(nodesFile))) {
            writer.write("id,x,y");
            writer.newLine();
            for (Node<MapPoint> node : graph.getNodes()) {
                MapPoint p = node.getValue();
                writer.write(p.getId() + "," + p.getX() + "," + p.getY());
                writer.newLine();
            }
        }

        // ---- Guardar conexiones ----
        // Se recorren las conexiones dirigidas evitando escribir dos veces
        // el mismo par cuando la conexion es bidireccional.
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(edgesFile))) {
            writer.write("from,to,bidirectional");
            writer.newLine();

            Set<String> procesados = new HashSet<>();
            Map<Node<MapPoint>, Set<Node<MapPoint>>> data = graph.getGraph();

            for (Map.Entry<Node<MapPoint>, Set<Node<MapPoint>>> entry : data.entrySet()) {
                MapPoint from = entry.getKey().getValue();
                for (Node<MapPoint> vecino : entry.getValue()) {
                    MapPoint to = vecino.getValue();
                    String key = from.getId() + "->" + to.getId();
                    if (procesados.contains(key)) continue;

                    String reverseKey = to.getId() + "->" + from.getId();
                    boolean reciproco = data.getOrDefault(new Node<>(to), new HashSet<>())
                            .contains(new Node<>(from));

                    if (reciproco) {
                        writer.write(from.getId() + "," + to.getId() + ",true");
                        writer.newLine();
                        procesados.add(key);
                        procesados.add(reverseKey);
                    } else {
                        writer.write(from.getId() + "," + to.getId() + ",false");
                        writer.newLine();
                        procesados.add(key);
                    }
                }
            }
        }
    }
}