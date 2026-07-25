package app;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import controllers.MapController;
import persistence.FileGraphRepository;
import persistence.GraphRepository;
import views.MainFrame;

public class App {
    public static void main(String[] args) {

        // Usar el look and feel del sistema operativo en vez del gris por
        // defecto de Java (Metal). Si algo falla, se sigue con el normal.
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception excepcionEstilo) {
            System.out.println("No se pudo aplicar el estilo del sistema, se usa el estilo por defecto.");
        }

        // Todas las rutas son relativas a la carpeta desde la que se
        // ejecuta el programa. Por eso "resources" debe estar al mismo
        // nivel que "src" (fuera de src), y siempre hay que ejecutar el
        // programa desde la raiz del proyecto.
        String imagePath = "resources/maps/map.png";
        String nodesPath = "resources/data/nodes.csv";
        String edgesPath = "resources/data/edges.csv";

        GraphRepository repository = new FileGraphRepository(nodesPath, edgesPath);
        MapController controller = new MapController(repository);

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                MainFrame frame = new MainFrame(controller, imagePath);
                frame.setVisible(true);
            }
        });
    }
}