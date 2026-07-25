package persistence;

import java.io.IOException;

import models.MapPoint;
import structures.graphs.Graph;

public interface GraphRepository {
    Graph<MapPoint> load() throws IOException;

    void save(Graph<MapPoint> graph) throws IOException;
}