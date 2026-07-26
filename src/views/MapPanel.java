package views;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;
import javax.swing.JPanel;

import models.MapPoint;
import structures.graphs.Graph;
import structures.node.Node;

/**
 * Panel encargado unicamente de DIBUJAR el mapa: imagen de fondo, nodos,
 * aristas y los eventos de exploracion/ruta que le envia el controlador.
 * No implementa BFS ni DFS.
 */
public class MapPanel extends JPanel {

    private static final int NODE_RADIUS = 9;
    private static final int CLICK_TOLERANCE = 14;

    public interface MapPanelListener {
        void onNodeClicked(MapPoint point, boolean rightClick);
        void onEmptySpaceClicked(int imageX, int imageY);
    }

    private BufferedImage backgroundImage;
    private Graph<MapPoint> graph;
    private MapPanelListener listener;

    private final Set<MapPoint> visitedHighlight = new LinkedHashSet<>();
    private final java.util.List<MapPoint> pathHighlight = new java.util.ArrayList<>();
    private MapPoint startNode;
    private MapPoint endNode;

    // Transformacion imagen <-> pantalla (para mantener proporciones al redimensionar)
    private double scale = 1.0;
    private int offsetX = 0;
    private int offsetY = 0;

    public MapPanel(String imagePath) {
        setBackground(Color.DARK_GRAY);
        loadImage(imagePath);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e);
            }
        });
    }

    /**
     * Carga la imagen de fondo desde un archivo normal del disco (con
     * ImageIO.read(new File(...))). La ruta es relativa a la carpeta desde
     * la que se ejecuta el programa: por eso siempre hay que ejecutar el
     * programa desde la raiz del proyecto (donde esta la carpeta
     * "resources"), tanto en VS Code como en la consola.
     */
    private void loadImage(String imagePath) {
        java.io.File archivo = new java.io.File(imagePath);
        System.out.println("Buscando el mapa en: " + archivo.getAbsolutePath());

        if (!archivo.exists()) {
            System.out.println("No se encontro el archivo. Verifica que la carpeta 'resources/maps'");
            System.out.println("este al mismo nivel que 'src', y que ejecutes el programa desde la raiz del proyecto.");
            backgroundImage = null;
            return;
        }

        try {
            backgroundImage = ImageIO.read(archivo);
            System.out.println("Mapa cargado correctamente.");
        } catch (Exception ex) {
            System.out.println("Error al leer la imagen: " + ex.getMessage());
            backgroundImage = null;
        }
    }

    public void setListener(MapPanelListener listener) {
        this.listener = listener;
    }

    public void setGraph(Graph<MapPoint> graph) {
        this.graph = graph;
        repaint();
    }

    public void refresh() {
        repaint();
    }

    public void setStartEnd(MapPoint start, MapPoint end) {
        this.startNode = start;
        this.endNode = end;
        repaint();
    }

    public void highlightVisited(MapPoint point) {
        visitedHighlight.add(point);
        repaint();
    }

    public void highlightPathStep(MapPoint point) {
        pathHighlight.add(point);
        repaint();
    }

    public void clearHighlights() {
        visitedHighlight.clear();
        pathHighlight.clear();
        repaint();
    }

    // ---------------- Interaccion con el mouse ----------------

    private void handleClick(MouseEvent e) {
        if (listener == null || graph == null) return;

        MapPoint clicked = findNodeAt(e.getX(), e.getY());
        boolean rightClick = javax.swing.SwingUtilities.isRightMouseButton(e);

        if (clicked != null) {
            listener.onNodeClicked(clicked, rightClick);
        } else {
            int[] imgCoords = screenToImage(e.getX(), e.getY());
            listener.onEmptySpaceClicked(imgCoords[0], imgCoords[1]);
        }
    }

    private MapPoint findNodeAt(int screenX, int screenY) {
        if (graph == null) return null;
        for (Node<MapPoint> n : graph.getNodes()) {
            MapPoint p = n.getValue();
            int[] s = imageToScreen(p.getX(), p.getY());
            double dist = Math.hypot(s[0] - screenX, s[1] - screenY);
            if (dist <= CLICK_TOLERANCE) {
                return p;
            }
        }
        return null;
    }

    // ---------------- Transformacion de coordenadas ----------------

    private void recomputeTransform() {
        if (backgroundImage == null) {
            scale = 1.0;
            offsetX = 0;
            offsetY = 0;
            return;
        }
        int imgW = backgroundImage.getWidth();
        int imgH = backgroundImage.getHeight();
        double scaleX = (double) getWidth() / imgW;
        double scaleY = (double) getHeight() / imgH;
        scale = Math.min(scaleX, scaleY);
        if (scale <= 0) scale = 1.0;

        int drawnW = (int) (imgW * scale);
        int drawnH = (int) (imgH * scale);
        offsetX = (getWidth() - drawnW) / 2;
        offsetY = (getHeight() - drawnH) / 2;
    }

    private int[] imageToScreen(int x, int y) {
        return new int[]{(int) (offsetX + x * scale), (int) (offsetY + y * scale)};
    }

    private int[] screenToImage(int screenX, int screenY) {
        if (scale == 0) return new int[]{screenX, screenY};
        int x = (int) ((screenX - offsetX) / scale);
        int y = (int) ((screenY - offsetY) / scale);
        return new int[]{x, y};
    }

    // ---------------- Dibujo ----------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        recomputeTransform();

        if (backgroundImage != null) {
            int drawnW = (int) (backgroundImage.getWidth() * scale);
            int drawnH = (int) (backgroundImage.getHeight() * scale);
            g2.drawImage(backgroundImage, offsetX, offsetY, drawnW, drawnH, null);
        }

        if (graph == null) return;

        drawEdges(g2);
        drawVisited(g2);
        drawPath(g2);
        drawNodes(g2);
        drawStartEnd(g2);
        dibujarLeyenda(g2);
    }

    // Leyenda fija en la esquina del panel para que quede claro que
    // color representa cada tipo de conexion, y asi el usuario sepa
    // que esta borrando al eliminar una arista. Version compacta: un
    // punto de color por cada tipo, en una sola linea.
    private void dibujarLeyenda(Graphics2D g2) {
        Font original = g2.getFont();
        Font fuenteLeyenda = new Font("SansSerif", Font.PLAIN, 11);
        g2.setFont(fuenteLeyenda);
        FontMetrics fm = g2.getFontMetrics();

        int dotR = 4;
        int gapDotTexto = 6;
        int gapEntreItems = 14;

        String texto1 = "Bidireccional";
        String texto2 = "Unidireccional";
        int ancho1 = dotR * 2 + gapDotTexto + fm.stringWidth(texto1);
        int ancho2 = dotR * 2 + gapDotTexto + fm.stringWidth(texto2);
        int anchoTotal = ancho1 + gapEntreItems + ancho2;

        int paddingH = 10;
        int paddingV = 6;
        int cajaAncho = anchoTotal + paddingH * 2;
        int cajaAlto = fm.getHeight() + paddingV * 2;

        int x = 10;
        int y = getHeight() - cajaAlto - 10;

        g2.setColor(new Color(20, 20, 20, 160));
        g2.fillRoundRect(x, y, cajaAncho, cajaAlto, 10, 10);

        int cy = y + cajaAlto / 2;
        int cx = x + paddingH;

        // Punto bidireccional
        g2.setColor(COLOR_BIDIRECCIONAL);
        g2.fillOval(cx, cy - dotR, dotR * 2, dotR * 2);
        g2.setColor(Color.WHITE);
        int textoBaseY = cy + fm.getAscent() / 2 - 1;
        g2.drawString(texto1, cx + dotR * 2 + gapDotTexto, textoBaseY);

        // Punto unidireccional
        cx += ancho1 + gapEntreItems;
        g2.setColor(COLOR_UNIDIRECCIONAL);
        g2.fillOval(cx, cy - dotR, dotR * 2, dotR * 2);
        g2.setColor(Color.WHITE);
        g2.drawString(texto2, cx + dotR * 2 + gapDotTexto, textoBaseY);

        g2.setFont(original);
    }

    // Colores para diferenciar el tipo de conexion a simple vista.
    private static final Color COLOR_BIDIRECCIONAL = new Color(255, 255, 255, 210);
    private static final Color COLOR_UNIDIRECCIONAL = new Color(255, 196, 0, 235);

    private void drawEdges(Graphics2D g2) {
        g2.setStroke(new BasicStroke(2f));

        // Evita procesar dos veces la misma conexion bidireccional (existe como
        // A->B y B->A en el mapa de adyacencia), y evita re-dibujar una
        // unidireccional ya pintada.
        java.util.Set<String> yaDibujadas = new java.util.HashSet<>();

        for (Map.Entry<Node<MapPoint>, Set<Node<MapPoint>>> entry : graph.getGraph().entrySet()) {
            MapPoint from = entry.getKey().getValue();

            for (Node<MapPoint> vecino : entry.getValue()) {
                MapPoint to = vecino.getValue();

                // Una conexion es bidireccional si el vecino "to" tambien
                // tiene a "from" entre sus propios vecinos.
                boolean esBidireccional = graph.getVecinos(to).stream()
                        .anyMatch(n -> n.getValue().equals(from));

                String clave = esBidireccional
                        ? claveOrdenada(from.getId(), to.getId())
                        : from.getId() + ">" + to.getId();

                if (yaDibujadas.contains(clave)) {
                    continue;
                }
                yaDibujadas.add(clave);

                int[] p1 = imageToScreen(from.getX(), from.getY());
                int[] p2 = imageToScreen(to.getX(), to.getY());

                if (esBidireccional) {
                    g2.setColor(COLOR_BIDIRECCIONAL);
                    g2.drawLine(p1[0], p1[1], p2[0], p2[1]);
                } else {
                    g2.setColor(COLOR_UNIDIRECCIONAL);
                    g2.drawLine(p1[0], p1[1], p2[0], p2[1]);
                    dibujarFlecha(g2, p1[0], p1[1], p2[0], p2[1]);
                }
            }
        }
    }

    // Clave sin importar el orden de los ids, para que A-B y B-A cuenten
    // como la misma conexion bidireccional y no se dibuje/valide dos veces.
    private String claveOrdenada(String a, String b) {
        return (a.compareTo(b) <= 0) ? (a + "-" + b) : (b + "-" + a);
    }

    // Dibuja la punta de flecha en el punto MEDIO de la linea (no cerca del
    // nodo destino), porque los circulos de los nodos se pintan encima de
    // las lineas (drawNodes se ejecuta despues de drawEdges) y tapaban la
    // flecha cuando estaba pegada al nodo. En el medio queda siempre visible.
    private void dibujarFlecha(Graphics2D g2, int x1, int y1, int x2, int y2) {
        double angulo = Math.atan2(y2 - y1, x2 - x1);
        int largo = 16;
        double aberturaGrados = Math.toRadians(28);

        int puntaX = (x1 + x2) / 2;
        int puntaY = (y1 + y2) / 2;

        int x3 = (int) (puntaX - largo * Math.cos(angulo - aberturaGrados));
        int y3 = (int) (puntaY - largo * Math.sin(angulo - aberturaGrados));
        int x4 = (int) (puntaX - largo * Math.cos(angulo + aberturaGrados));
        int y4 = (int) (puntaY - largo * Math.sin(angulo + aberturaGrados));

        int[] xs = {puntaX, x3, x4};
        int[] ys = {puntaY, y3, y4};

        // Contorno oscuro para que la flecha se distinga tanto sobre el
        // asfalto claro como sobre techos oscuros del mapa satelital.
        Color colorRelleno = g2.getColor();
        g2.setColor(new Color(60, 40, 0));
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawPolygon(xs, ys, 3);

        g2.setColor(colorRelleno);
        g2.fillPolygon(xs, ys, 3);
    }

    private void drawNodes(Graphics2D g2) {
        Font fuenteEtiqueta = new Font("SansSerif", Font.BOLD, 13);
        g2.setFont(fuenteEtiqueta);
        FontMetrics metricas = g2.getFontMetrics();

        for (Node<MapPoint> n : graph.getNodes()) {
            MapPoint p = n.getValue();
            int[] s = imageToScreen(p.getX(), p.getY());

            // Circulo del nodo
            g2.setColor(new Color(40, 40, 40));
            g2.fillOval(s[0] - NODE_RADIUS, s[1] - NODE_RADIUS, NODE_RADIUS * 2, NODE_RADIUS * 2);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(s[0] - NODE_RADIUS, s[1] - NODE_RADIUS, NODE_RADIUS * 2, NODE_RADIUS * 2);

            // Fondo oscuro semitransparente detras del texto para que se lea
            // bien encima de la foto del mapa, en vez de texto suelto.
            String texto = p.getId();
            int anchoTexto = metricas.stringWidth(texto);
            int altoTexto = metricas.getHeight();
            int etiquetaX = s[0] + NODE_RADIUS + 3;
            int etiquetaY = s[1] - NODE_RADIUS - altoTexto / 2;

            g2.setColor(new Color(20, 20, 20, 190));
            g2.fillRoundRect(etiquetaX - 3, etiquetaY, anchoTexto + 6, altoTexto, 6, 6);

            g2.setColor(Color.YELLOW);
            g2.drawString(texto, etiquetaX, etiquetaY + metricas.getAscent());
        }
    }

    private void drawVisited(Graphics2D g2) {
        g2.setColor(new Color(255, 165, 0, 200)); // naranja
        for (MapPoint p : visitedHighlight) {
            int[] s = imageToScreen(p.getX(), p.getY());
            int r = NODE_RADIUS + 4;
            g2.fillOval(s[0] - r, s[1] - r, r * 2, r * 2);
        }
    }

    private void drawPath(Graphics2D g2) {
        if (pathHighlight.isEmpty()) return;

        g2.setStroke(new BasicStroke(4f));
        g2.setColor(new Color(220, 20, 60)); // rojo carmesi
        for (int i = 0; i < pathHighlight.size() - 1; i++) {
            int[] p1 = imageToScreen(pathHighlight.get(i).getX(), pathHighlight.get(i).getY());
            int[] p2 = imageToScreen(pathHighlight.get(i + 1).getX(), pathHighlight.get(i + 1).getY());
            g2.drawLine(p1[0], p1[1], p2[0], p2[1]);
        }
        for (MapPoint p : pathHighlight) {
            int[] s = imageToScreen(p.getX(), p.getY());
            int r = NODE_RADIUS + 2;
            g2.fillOval(s[0] - r, s[1] - r, r * 2, r * 2);
        }
    }

    private void drawStartEnd(Graphics2D g2) {
        if (startNode != null) {
            int[] s = imageToScreen(startNode.getX(), startNode.getY());
            g2.setColor(new Color(0, 200, 0));
            g2.setStroke(new BasicStroke(3f));
            g2.drawOval(s[0] - NODE_RADIUS - 5, s[1] - NODE_RADIUS - 5, (NODE_RADIUS + 5) * 2, (NODE_RADIUS + 5) * 2);
        }
        if (endNode != null) {
            int[] s = imageToScreen(endNode.getX(), endNode.getY());
            g2.setColor(new Color(30, 100, 255));
            g2.setStroke(new BasicStroke(3f));
            g2.drawOval(s[0] - NODE_RADIUS - 5, s[1] - NODE_RADIUS - 5, (NODE_RADIUS + 5) * 2, (NODE_RADIUS + 5) * 2);
        }
    }
}