package models;

import java.util.Objects;

/**
 * Representa un punto (interseccion) sobre el mapa.
 * Guarda unicamente su propia informacion: id y coordenadas visuales.
 * Las conexiones NO se guardan aqui, son responsabilidad de Graph.
 */
public class MapPoint {
    private String id;
    private int x;
    private int y;

    public MapPoint(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof MapPoint)) return false;
        MapPoint other = (MapPoint) obj;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return id;
    }
}