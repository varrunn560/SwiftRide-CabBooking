package util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Graph {
    private static final String[] LOCATIONS = {
        "Airport", "BusStand", "CityCenter", "Downtown", "ElectronicCity",
        "Suburb", "RailwayStation", "ITPark", "CentralMall", "MarinaBeach"
    };

    private static final int[][] DISTANCES = {
        {0,  5, 10, -1, -1, -1, -1, -1, -1, -1},
        {5,  0,  3,  8, -1, -1, -1, -1, -1, -1},
        {10, 3,  0, -1,  4, -1, -1, -1, -1, -1},
        {-1, 8, -1,  0,  2,  5, -1, -1, -1, -1},
        {-1, -1, 4,  2,  0, -1,  6, -1, -1, -1},
        {-1, -1, -1, 5, -1,  0,  3,  7, -1, -1},
        {-1, -1, -1, -1, 6,  3,  0, -1,  4, -1},
        {-1, -1, -1, -1, -1, 7, -1,  0,  5,  8},
        {-1, -1, -1, -1, -1, -1, 4,  5,  0,  3},
        {-1, -1, -1, -1, -1, -1, -1, 8,  3,  0}
    };

    public static void showLocations() {
        for (int i = 0; i < LOCATIONS.length; i++) {
            System.out.println((i + 1) + ". " + LOCATIONS[i]);
        }
    }

    public static int locationCount() {
        return LOCATIONS.length;
    }

    public static String getLocation(int index) {
        return LOCATIONS[index];
    }

    public static int getLocationIndex(String name) {
        for (int i = 0; i < LOCATIONS.length; i++) {
            if (LOCATIONS[i].equalsIgnoreCase(name)) {
                return i;
            }
        }
        return -1;
    }

    public static java.util.List<String[]> getRouteOptions(int src, int dest) {
        java.util.List<String[]> options = new java.util.ArrayList<>();
        java.util.List<Integer> currentPath = new java.util.ArrayList<>();
        boolean[] visited = new boolean[LOCATIONS.length];
        
        findAllPathsDFS(src, dest, visited, currentPath, 0, options);
        
        // Sort paths by distance (ascending)
        options.sort((a, b) -> Double.compare(Double.parseDouble(a[0]), Double.parseDouble(b[0])));
        
        // Assign contextual reasoning
        for (int i = 0; i < options.size(); i++) {
            String[] option = options.get(i);
            if (i == 0) {
                option[2] = "Optimal route. Standard traffic. Recommended by GPS.";
            } else if (i == 1) {
                option[2] = "Alternative route. Lesser traffic (5 mins slower but smoother).";
            } else {
                option[2] = "Scenic route. Fewer traffic signals (10 mins slower).";
            }
        }
        
        return options;
    }

    private static void findAllPathsDFS(int u, int dest, boolean[] visited, java.util.List<Integer> currentPath, int currentDist, java.util.List<String[]> options) {
        visited[u] = true;
        currentPath.add(u);
        
        if (u == dest) {
            java.util.List<String> pathNames = new java.util.ArrayList<>();
            for (int node : currentPath) {
                pathNames.add(LOCATIONS[node]);
            }
            options.add(new String[] {
                String.valueOf(currentDist),
                String.join(" -> ", pathNames),
                "" // Placeholder for reasoning
            });
        } else {
            for (int v = 0; v < LOCATIONS.length; v++) {
                if (DISTANCES[u][v] != -1 && !visited[v]) {
                    findAllPathsDFS(v, dest, visited, currentPath, currentDist + DISTANCES[u][v], options);
                }
            }
        }
        
        currentPath.remove(currentPath.size() - 1);
        visited[u] = false;
    }

    public static String[] findShortestRoute(int src, int dest) {
        int n = LOCATIONS.length;
        int[] dist = new int[n];
        int[] prev = new int[n];
        boolean[] visited = new boolean[n];

        Arrays.fill(dist, Integer.MAX_VALUE);
        Arrays.fill(prev, -1);
        dist[src] = 0;

        for (int i = 0; i < n; i++) {
            int u = -1;

            for (int v = 0; v < n; v++) {
                if (!visited[v] && (u == -1 || dist[v] < dist[u])) {
                    u = v;
                }
            }

            if (u == -1 || dist[u] == Integer.MAX_VALUE) {
                break;
            }

            visited[u] = true;

            for (int v = 0; v < n; v++) {
                if (DISTANCES[u][v] != -1 && !visited[v]) {
                    int newDist = dist[u] + DISTANCES[u][v];
                    if (newDist < dist[v]) {
                        dist[v] = newDist;
                        prev[v] = u;
                    }
                }
            }
        }

        List<String> path = new ArrayList<>();
        for (int at = dest; at != -1; at = prev[at]) {
            path.add(0, LOCATIONS[at]);
        }

        return new String[] {String.valueOf(dist[dest]), String.join(" -> ", path)};
    }
}
