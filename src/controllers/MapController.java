package controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import models.AlgorithmType;
import models.MapPoint;
import models.VisualizationMode;
import persistence.GraphRepository;
import structures.graphs.Graph;
import structures.graphs.PathFinder;
import structures.graphs.PathResult;
import structures.graphs.implementations.BFSPathFinder;
import structures.graphs.implementations.DFSPathFinder;
import structures.node.Node;
import views.MapPanel;

/**
 * Controlador de la aplicacion.
 * Se encarga de: interpretar la interaccion del usuario, ejecutar BFS/DFS,
 * leer/guardar la configuracion mediante GraphRepository y enviar los
 * eventos correspondientes a la vista (MapPanel) segun el modo de
 * visualizacion elegido. No dibuja nada directamente ni contiene logica
 * de interfaz grafica.
 *
 * La animacion (mostrar nodo por nodo) se hace con un Thread separado que
 * usa Thread.sleep() para esperar entre pasos, y SwingUtilities.invokeLater
 * para actualizar la interfaz de forma segura desde ese hilo.
 */
public class MapController {

    // Tiempo de espera (en milisegundos) entre cada paso de la animacion
    private static final int TIEMPO_ESPERA_MS = 500;

    private Graph<MapPoint> graph;
    private final GraphRepository repository;
    private MapPanel view;

    private Thread hiloAnimacion;

    // La vista (MainFrame) se registra aqui para saber cuando termino la busqueda
    private SearchListener searchListener;

    // Interfaz simple para avisar cuando la animacion termino
    public interface SearchListener {
        void onSearchFinished();
    }

    public MapController(GraphRepository repository) {
        this.repository = repository;
        this.graph = new Graph<>();
    }

    public void setSearchListener(SearchListener listener) {
        this.searchListener = listener;
    }

    public void setView(MapPanel view) {
        this.view = view;
        this.view.setGraph(graph);
    }

    public Graph<MapPoint> getGraph() {
        return graph;
    }

    // ---------------- Persistencia ----------------

    public void loadConfiguration() throws IOException {
        this.graph = repository.load();
        if (view != null) {
            view.setGraph(graph);
            view.clearHighlights();
            view.refresh();
        }
    }

    public void saveConfiguration() throws IOException {
        repository.save(graph);
    }

    // ---------------- Edicion del grafo ----------------

    public boolean addNode(String id, int x, int y) {
        if (id == null || id.isBlank() || graph.contains(new MapPoint(id, x, y))) {
            return false;
        }
        graph.add(new MapPoint(id, x, y));
        refreshView();
        return true;
    }

    public void removeNode(MapPoint point) {
        graph.remove(point);
        refreshView();
    }

    public void addEdge(MapPoint from, MapPoint to, boolean bidirectional) {
        if (from == null || to == null || from.equals(to)) return;
        if (bidirectional) {
            graph.addEdge(from, to);
        } else {
            graph.addEdgeUni(from, to);
        }
        refreshView();
    }

    public void removeEdge(MapPoint from, MapPoint to, boolean bidirectional) {
        if (bidirectional) {
            graph.removeEdge(from, to);
        } else {
            graph.removeEdgeUni(from, to);
        }
        refreshView();
    }

    public List<String> getNodeIds() {
        List<String> ids = new ArrayList<>();
        for (Node<MapPoint> n : graph.getNodes()) {
            ids.add(n.getValue().getId());
        }
        return ids;
    }

    public MapPoint findById(String id) {
        for (Node<MapPoint> n : graph.getNodes()) {
            if (n.getValue().getId().equals(id)) {
                return n.getValue();
            }
        }
        return null;
    }

    private void refreshView() {
        if (view != null) {
            view.refresh();
        }
    }

    // ---------------- Ejecucion de busquedas ----------------

    /**
     * Ejecuta BFS o DFS entre startId y endId y envia los eventos
     * correspondientes a la vista segun el modo de visualizacion.
     * La logica de BFS/DFS es identica en ambos modos; solo cambian
     * los eventos que se disparan hacia la vista.
     */
    public void runSearch(String startId, String endId, AlgorithmType algorithm,
                           VisualizationMode mode) {
        // Si ya hay una animacion corriendo, se detiene primero
        if (hiloAnimacion != null && hiloAnimacion.isAlive()) {
            hiloAnimacion.interrupt();
        }

        MapPoint start = findById(startId);
        MapPoint end = findById(endId);
        if (start == null || end == null || view == null) return;

        PathFinder<MapPoint> finder;
        if (algorithm == AlgorithmType.BFS) {
            finder = new BFSPathFinder<MapPoint>();
        } else {
            finder = new DFSPathFinder<MapPoint>();
        }

        PathResult<MapPoint> result = finder.find(graph, start, end);

        view.clearHighlights();

        List<MapPoint> visitados = new ArrayList<MapPoint>(result.getVisitados());
        List<MapPoint> ruta = new ArrayList<MapPoint>(result.getPath());

        // La animacion se ejecuta en un hilo separado para no congelar la
        // interfaz mientras se espera entre cada paso.
        hiloAnimacion = new Thread(new AnimacionBusqueda(visitados, ruta, mode));
        hiloAnimacion.start();
    }

    /**
     * Tarea que recorre los nodos visitados y luego la ruta final, esperando
     * TIEMPO_ESPERA_MS milisegundos entre cada paso.
     */
    private class AnimacionBusqueda implements Runnable {
        private final List<MapPoint> visitados;
        private final List<MapPoint> ruta;
        private final VisualizationMode modo;

        public AnimacionBusqueda(List<MapPoint> visitados, List<MapPoint> ruta, VisualizationMode modo) {
            this.visitados = visitados;
            this.ruta = ruta;
            this.modo = modo;
        }

        @Override
        public void run() {
            // Modo EXPLORATION: se muestra cada nodo visitado antes de la ruta.
            // Modo FINAL_PATH: este bloque simplemente no se ejecuta.
            if (modo == VisualizationMode.EXPLORATION) {
                for (int i = 0; i < visitados.size(); i++) {
                    try {
                        Thread.sleep(TIEMPO_ESPERA_MS);
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    mostrarVisitado(visitados.get(i));
                }
            }

            for (int i = 0; i < ruta.size(); i++) {
                try {
                    Thread.sleep(TIEMPO_ESPERA_MS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return;
                }
                mostrarPasoDeRuta(ruta.get(i));
            }

            avisarQueTermino();
        }
    }

    // Los siguientes metodos actualizan la vista desde el hilo de Swing (EDT),
    // usando clases anonimas de Runnable en vez de expresiones lambda.

    private void mostrarVisitado(final MapPoint punto) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                view.highlightVisited(punto);
            }
        });
    }

    private void mostrarPasoDeRuta(final MapPoint punto) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                view.highlightPathStep(punto);
            }
        });
    }

    private void avisarQueTermino() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                if (searchListener != null) {
                    searchListener.onSearchFinished();
                }
            }
        });
    }

    public void clearRun() {
        if (hiloAnimacion != null && hiloAnimacion.isAlive()) {
            hiloAnimacion.interrupt();
        }
        if (view != null) {
            view.clearHighlights();
        }
    }
}