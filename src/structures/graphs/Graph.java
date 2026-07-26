package structures.graphs;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import structures.node.Node;

public class Graph<T> {
    // LinkedHashMap/LinkedHashSet en vez de HashMap/HashSet para conservar
    // un orden de recorrido reproducible (importante para visualizar BFS y DFS).
    Map<Node<T>, Set<Node<T>>> nodes;

    public Graph(){
        this.nodes = new LinkedHashMap<>();
    }

    public void add(T value){
        Node<T> node = new Node<>(value);
        nodes.putIfAbsent(node, new LinkedHashSet<>());
    }

    // Agregar una conexion bidireccional
    public void addEdge(T v1, T v2){
        Node<T> nV1 = new Node<>(v1);
        Node<T> nV2 = new Node<>(v2);
        add(v1);
        add(v2);
        nodes.get(nV1).add(nV2);
        nodes.get(nV2).add(nV1);
    }

    // Agrega una conexion unidireccional
    public void addEdgeUni(T v1, T v2){
        Node<T> nV1 = new Node<>(v1);
        Node<T> nV2 = new Node<>(v2);
        add(v1);
        add(v2);
        nodes.get(nV1).add(nV2);
    }

    public void print(){
        for(Map.Entry<Node<T>,Set<Node<T>>> entry : nodes.entrySet()){
            System.out.print(entry.getKey() + " -> ");
            for(Node<T> node : entry.getValue()){
                System.out.print(", " + node);
            }
            System.out.println();
        }
        System.out.println("Total de direcciones: " + addresses());
        System.out.println("Total de conexiones: " + connections());
    }

    public void removeEdge(T v1, T v2){
        Node<T> nV1 = new Node<>(v1);
        Node<T> nV2 = new Node<>(v2);
        if(nodes.containsKey(nV1) && nodes.containsKey(nV2)){
            nodes.get(nV1).remove(nV2);
            nodes.get(nV2).remove(nV1);
        }
    }

    public void removeEdgeUni(T v1, T v2){
        Node<T> nV1 = new Node<>(v1);
        Node<T> nV2 = new Node<>(v2);
        if(nodes.containsKey(nV1) && nodes.containsKey(nV2)){
            nodes.get(nV1).remove(nV2);
        }
    }

    // Elimina un nodo y todas las conexiones que apuntan hacia el
    public void remove(T value){
        Node<T> node = new Node<>(value);
        nodes.remove(node);
        for(Set<Node<T>> vecinos : nodes.values()){
            vecinos.remove(node);
        }
    }

    public boolean contains(T value){
        return nodes.containsKey(new Node<>(value));
    }

    // Metodos de consulta requeridos por la vista para poder dibujar
    // todos los puntos y todas las calles sin modificar el grafo.
    public Set<Node<T>> getNodes() {
        return nodes.keySet();
    }

    public Map<Node<T>, Set<Node<T>>> getGraph() {
        return nodes;
    }

    public int addresses(){
        return nodes.size();
    }

    public int connections(){
        int total = 0;
        for (Set<Node<T>> vecinos : nodes.values()) {
            total += vecinos.size();
        }
        return total;
    }

    public Set<Node<T>> getVecinos(T currente) {
        Node<T> node = new Node<>(currente);
        return nodes.getOrDefault(node, new LinkedHashSet<>());
    }
}