package views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import controllers.MapController;
import models.AlgorithmType;
import models.MapPoint;
import models.VisualizationMode;

/**
 * Ventana principal. Contiene los controles (selectores y botones) y
 * coordina la interaccion del usuario llamando al MapController.
 * No implementa BFS ni DFS aqui.
 */
public class MainFrame extends JFrame implements MapPanel.MapPanelListener, MapController.SearchListener {

    // Modo de edicion actual del mapa
    private enum EditMode { NONE, ADD_NODE, ADD_EDGE, REMOVE_NODE, REMOVE_EDGE }

    private final MapController controller;
    private final MapPanel mapPanel;

    private JComboBox<String> comboAlgorithm;
    private JComboBox<String> comboMode;
    private JComboBox<String> comboStart;
    private JComboBox<String> comboEnd;
    private JButton btnRun;
    private JButton btnClear;

    private JButton btnAddNode;
    private JButton btnAddEdge;
    private JButton btnRemoveNode;
    private JButton btnRemoveEdge;
    private JButton btnSave;
    private JButton btnLoad;
    private JLabel statusLabel;

    private EditMode editMode = EditMode.NONE;
    private MapPoint pendingEdgeNode;

    // Estilo compartido por los controles para que la interfaz se vea
    // mas ordenada, compacta y agradable. El objetivo principal es dejar
    // el maximo espacio posible para el mapa, que es lo mas importante
    // para el usuario.
    private static final Font FUENTE_NORMAL = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font FUENTE_BOTON = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font FUENTE_BOTON_PRINCIPAL = new Font("SansSerif", Font.BOLD, 12);
    private static final Color COLOR_PANEL_BUSQUEDA = new Color(247, 249, 252);
    private static final Color COLOR_PANEL_EDICION = new Color(247, 249, 252);
    private static final Color COLOR_BORDE = new Color(214, 220, 228);
    private static final Color COLOR_ACENTO = new Color(37, 99, 235);
    private static final Color COLOR_TEXTO_TITULO = new Color(55, 65, 81);

    public MainFrame(MapController controller, String imagePath) {
        super("Rutas en el mapa - BFS y DFS");
        this.controller = controller;
        this.mapPanel = new MapPanel(imagePath);
        this.mapPanel.setListener(this);
        controller.setView(mapPanel);
        controller.setSearchListener(this);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setMinimumSize(new java.awt.Dimension(1000, 650));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        // Abrir maximizada para aprovechar toda la pantalla: el mapa es
        // lo mas importante y necesita todo el espacio posible.
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        add(buildTopPanel(), BorderLayout.NORTH);
        add(mapPanel, BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);

        tryLoadConfiguration();
        refreshNodeCombos();
    }

    // ---------------- Construccion de la interfaz ----------------

    private JPanel buildTopPanel() {
        // Fila unica, compacta, con poco espacio vertical para no restarle
        // altura al mapa.
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        panel.setBackground(COLOR_PANEL_BUSQUEDA);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDE),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        comboAlgorithm = new JComboBox<String>(new String[]{"BFS", "DFS"});
        comboMode = new JComboBox<String>(new String[]{"Exploracion completa", "Ruta final"});
        comboStart = new JComboBox<String>();
        comboEnd = new JComboBox<String>();
        btnRun = new JButton("Ejecutar busqueda");
        btnClear = new JButton("Limpiar");

        aplicarEstiloControl(comboAlgorithm);
        aplicarEstiloControl(comboMode);
        aplicarEstiloControl(comboStart);
        aplicarEstiloControl(comboEnd);
        aplicarEstiloBoton(btnClear);
        aplicarEstiloBotonPrincipal(btnRun);

        panel.add(crearEtiqueta("Algoritmo:"));
        panel.add(comboAlgorithm);
        panel.add(crearEtiqueta("Modo:"));
        panel.add(comboMode);
        panel.add(crearEtiqueta("Inicio:"));
        panel.add(comboStart);
        panel.add(crearEtiqueta("Destino:"));
        panel.add(comboEnd);
        panel.add(new JLabel("   ")); // pequeño espaciador antes de los botones de accion
        panel.add(btnRun);
        panel.add(btnClear);

        btnRun.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onRunSearch();
            }
        });

        btnClear.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onClearRun();
            }
        });

        comboStart.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateStartEndPreview();
            }
        });

        comboEnd.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateStartEndPreview();
            }
        });

        return panel;
    }

    private JPanel buildBottomPanel() {
        // Todo en una sola fila (edicion + estado) para no restarle altura
        // al mapa, que es el elemento principal de la pantalla.
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(COLOR_PANEL_EDICION);
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDE));

        JPanel editPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        editPanel.setBackground(COLOR_PANEL_EDICION);
        editPanel.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 6));

        JLabel editTitulo = crearEtiqueta("Edicion:");
        editTitulo.setFont(new Font("SansSerif", Font.BOLD, 12));
        editTitulo.setForeground(COLOR_TEXTO_TITULO);
        editPanel.add(editTitulo);

        btnAddNode = new JButton("Agregar nodo");
        btnAddEdge = new JButton("Agregar conexion");
        btnRemoveNode = new JButton("Eliminar nodo");
        btnRemoveEdge = new JButton("Eliminar conexion");
        btnSave = new JButton("Guardar");
        btnLoad = new JButton("Cargar");

        aplicarEstiloBoton(btnAddNode);
        aplicarEstiloBoton(btnAddEdge);
        aplicarEstiloBoton(btnRemoveNode);
        aplicarEstiloBoton(btnRemoveEdge);
        aplicarEstiloBoton(btnSave);
        aplicarEstiloBoton(btnLoad);

        editPanel.add(btnAddNode);
        editPanel.add(btnAddEdge);
        editPanel.add(btnRemoveNode);
        editPanel.add(btnRemoveEdge);
        editPanel.add(btnSave);
        editPanel.add(btnLoad);

        btnAddNode.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setEditMode(EditMode.ADD_NODE);
            }
        });

        btnAddEdge.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setEditMode(EditMode.ADD_EDGE);
            }
        });

        btnRemoveNode.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setEditMode(EditMode.REMOVE_NODE);
            }
        });

        btnRemoveEdge.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setEditMode(EditMode.REMOVE_EDGE);
            }
        });

        btnSave.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onSave();
            }
        });

        btnLoad.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onLoad();
            }
        });

        // Barra de estado delgada, de una sola linea, en vez de un area de
        // texto grande: ocupa poco espacio vertical y es facil de leer.
        statusLabel = new JLabel("Modo: ninguno. Clic sobre el mapa para agregar nodos y conexiones.");
        statusLabel.setFont(FUENTE_NORMAL);
        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(255, 251, 235));
        statusLabel.setForeground(new Color(120, 90, 10));
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, COLOR_BORDE),
                BorderFactory.createEmptyBorder(4, 12, 4, 12)));

        panel.add(editPanel, BorderLayout.WEST);
        panel.add(statusLabel, BorderLayout.CENTER);
        return panel;
    }

    // ---------------- Metodos de ayuda para el estilo visual ----------------

    private JLabel crearEtiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(FUENTE_NORMAL);
        return etiqueta;
    }

    private void aplicarEstiloControl(JComboBox<String> combo) {
        combo.setFont(FUENTE_NORMAL);
    }

    private void aplicarEstiloBoton(JButton boton) {
        boton.setFont(FUENTE_BOTON);
        boton.setMargin(new java.awt.Insets(4, 10, 4, 10));
        boton.setFocusPainted(false);
        boton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    // Estilo destacado para la accion principal (Ejecutar busqueda), para
    // que el usuario la identifique de inmediato entre el resto de botones.
    private void aplicarEstiloBotonPrincipal(JButton boton) {
        boton.setFont(FUENTE_BOTON_PRINCIPAL);
        boton.setMargin(new java.awt.Insets(5, 16, 5, 16));
        boton.setFocusPainted(false);
        boton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        boton.setBackground(COLOR_ACENTO);
        boton.setForeground(Color.WHITE);
        boton.setOpaque(true);
        boton.setBorderPainted(false);
    }

    // ---------------- Edicion del grafo ----------------

    private void setEditMode(EditMode mode) {
        this.editMode = mode;
        this.pendingEdgeNode = null;

        String texto;
        switch (mode) {
            case ADD_NODE:
                texto = "Modo: agregar nodo. Haz clic en el mapa para crear una interseccion.";
                break;
            case ADD_EDGE:
                texto = "Modo: agregar conexion. Haz clic en dos nodos para conectarlos.";
                break;
            case REMOVE_NODE:
                texto = "Modo: eliminar nodo. Haz clic en el nodo que deseas eliminar.";
                break;
            case REMOVE_EDGE:
                texto = "Modo: eliminar conexion. Haz clic en dos nodos conectados.";
                break;
            default:
                texto = "Modo: ninguno.";
                break;
        }
        statusLabel.setText(texto);
    }

    @Override
    public void onEmptySpaceClicked(int imageX, int imageY) {
        if (editMode != EditMode.ADD_NODE) {
            return;
        }

        String id = JOptionPane.showInputDialog(this, "Identificador del nuevo nodo:");
        if (id == null || id.isBlank()) {
            return;
        }

        boolean ok = controller.addNode(id.trim(), imageX, imageY);
        if (!ok) {
            JOptionPane.showMessageDialog(this, "Ya existe un nodo con ese identificador.",
                    "Identificador repetido", JOptionPane.WARNING_MESSAGE);
        } else {
            refreshNodeCombos();
        }
    }

    @Override
    public void onNodeClicked(MapPoint point, boolean rightClick) {
        if (editMode == EditMode.REMOVE_NODE) {
            controller.removeNode(point);
            refreshNodeCombos();
        } else if (editMode == EditMode.ADD_EDGE) {
            handlePairSelection(point, true);
        } else if (editMode == EditMode.REMOVE_EDGE) {
            handlePairSelection(point, false);
        }
        // en modo NONE no se hace nada
    }

    private void handlePairSelection(MapPoint point, boolean adding) {
        if (pendingEdgeNode == null) {
            pendingEdgeNode = point;
            statusLabel.setText("Nodo '" + point.getId() + "' seleccionado. Haz clic en el segundo nodo.");
            return;
        }
        if (pendingEdgeNode.equals(point)) {
            pendingEdgeNode = null;
            return;
        }

        if (adding) {
            // Al CREAR una conexion nueva si hace falta preguntar el tipo,
            // porque todavia no existe en el grafo.
            int opt = JOptionPane.showConfirmDialog(this, "¿La conexion es bidireccional?",
                    "Tipo de calle", JOptionPane.YES_NO_OPTION);
            boolean bidirectional = (opt == JOptionPane.YES_OPTION);
            controller.addEdge(pendingEdgeNode, point, bidirectional);
        } else {
            // Al ELIMINAR no se le pregunta nada al usuario: el tipo real
            // (bidireccional o unidireccional) ya existe en el grafo, asi
            // que se detecta solo. Esto evita el problema de que el usuario
            // tenga que recordar como la creo originalmente, y evita dejar
            // una conexion "fantasma" a medio borrar si se contesta mal.
            boolean eraBidireccional = esConexionBidireccional(pendingEdgeNode, point);
            controller.removeEdge(pendingEdgeNode, point, true); // true = borra en ambos sentidos siempre, es seguro aunque solo exista uno
            statusLabel.setText("Conexion entre '" + pendingEdgeNode.getId() + "' y '" + point.getId()
                    + "' eliminada (era " + (eraBidireccional ? "bidireccional" : "unidireccional") + ").");
        }
        pendingEdgeNode = null;
        if (adding) {
            setEditMode(editMode); // restaurar mensaje del modo
        }
    }

    // Determina si la conexion entre dos nodos es bidireccional consultando
    // directamente el grafo actual, en vez de depender de que el usuario lo recuerde.
    private boolean esConexionBidireccional(MapPoint a, MapPoint b) {
        boolean aHaciaB = controller.getGraph().getVecinos(a).stream()
                .anyMatch(n -> n.getValue().equals(b));
        boolean bHaciaA = controller.getGraph().getVecinos(b).stream()
                .anyMatch(n -> n.getValue().equals(a));
        return aHaciaB && bHaciaA;
    }

    // ---------------- Ejecucion de busqueda ----------------

    private void onRunSearch() {
        String startId = (String) comboStart.getSelectedItem();
        String endId = (String) comboEnd.getSelectedItem();
        if (startId == null || endId == null) {
            JOptionPane.showMessageDialog(this, "Selecciona un nodo de inicio y un nodo de destino.");
            return;
        }

        AlgorithmType algorithm;
        if (comboAlgorithm.getSelectedIndex() == 0) {
            algorithm = AlgorithmType.BFS;
        } else {
            algorithm = AlgorithmType.DFS;
        }

        VisualizationMode mode;
        if (comboMode.getSelectedIndex() == 0) {
            mode = VisualizationMode.EXPLORATION;
        } else {
            mode = VisualizationMode.FINAL_PATH;
        }

        setControlsEnabled(false);
        controller.runSearch(startId, endId, algorithm, mode);
    }

    // Este metodo lo llama el controlador (via SearchListener) cuando
    // termina la animacion de la busqueda.
    @Override
    public void onSearchFinished() {
        setControlsEnabled(true);
    }

    private void onClearRun() {
        controller.clearRun();
        setControlsEnabled(true);
    }

    private void setControlsEnabled(boolean enabled) {
        btnRun.setEnabled(enabled);
        comboAlgorithm.setEnabled(enabled);
        comboMode.setEnabled(enabled);
        comboStart.setEnabled(enabled);
        comboEnd.setEnabled(enabled);
    }

    private void updateStartEndPreview() {
        String startId = (String) comboStart.getSelectedItem();
        String endId = (String) comboEnd.getSelectedItem();
        MapPoint start = null;
        MapPoint end = null;
        if (startId != null) {
            start = controller.findById(startId);
        }
        if (endId != null) {
            end = controller.findById(endId);
        }
        mapPanel.setStartEnd(start, end);
    }

    // ---------------- Persistencia ----------------

    private void onSave() {
        try {
            controller.saveConfiguration();
            JOptionPane.showMessageDialog(this, "Configuracion guardada correctamente.");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error al guardar: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onLoad() {
        try {
            controller.loadConfiguration();
            refreshNodeCombos();
            JOptionPane.showMessageDialog(this, "Configuracion cargada correctamente.");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error al cargar: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tryLoadConfiguration() {
        try {
            controller.loadConfiguration();
        } catch (IOException ex) {
            // no existe configuracion previa: se continua con un grafo vacio
        }
    }

    private void refreshNodeCombos() {
        String prevStart = (String) comboStart.getSelectedItem();
        String prevEnd = (String) comboEnd.getSelectedItem();

        comboStart.removeAllItems();
        comboEnd.removeAllItems();
        for (String id : controller.getNodeIds()) {
            comboStart.addItem(id);
            comboEnd.addItem(id);
        }
        if (prevStart != null) {
            comboStart.setSelectedItem(prevStart);
        }
        if (prevEnd != null) {
            comboEnd.setSelectedItem(prevEnd);
        }
        updateStartEndPreview();
    }
}