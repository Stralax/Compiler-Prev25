package compiler.phase.livean;

import java.util.*;
import compiler.phase.asmgen.*;

// MoveConnections razred (lahko ga postavite v isto datoteko ali ločeno)
/**TO DO COMMENT*/
public class MoveConnections {

    /**TO DO COMMENT*/
    public final Set<Pair<String, String>> moveEdges;
    
    /**TO DO COMMENT*/
    public MoveConnections() {
        this.moveEdges = new HashSet<>();
    }
    
    /**TO DO COMMENT
    * @param temp1 temp1
    * @param temp2 temp2
    */
    public void addMoveConnection(String temp1, String temp2) {
        if (temp1.compareTo(temp2) < 0) {
            moveEdges.add(new Pair<>(temp1, temp2));
        } else {
            moveEdges.add(new Pair<>(temp2, temp1));
        }
    }
    
    /**TO DO COMMENT
    * @param temp1 temp1
    * @param temp2 temp2
    * @return return
    */
    public boolean isMoveConnected(String temp1, String temp2) {
        return moveEdges.contains(new Pair<>(temp1, temp2)) || 
               moveEdges.contains(new Pair<>(temp2, temp1));
    }

    @Override
    public String toString() {
        if (moveEdges.isEmpty()) {
            return "No MOVE connections";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("MOVE connections:\n");
        
        // Uredi povezave za lepši izpis
        List<Pair<String, String>> sortedEdges = new ArrayList<>(moveEdges);
        sortedEdges.sort((a, b) -> {
            int cmp = a.first.compareTo(b.first);
            return cmp != 0 ? cmp : a.second.compareTo(b.second);
        });
        
        for (Pair<String, String> edge : sortedEdges) {
            sb.append("  ").append(edge.first).append(" <-> ").append(edge.second).append("\n");
        }
        
        return sb.toString();
    }
    
    /**TO DO COMMENT
    * @param <T> T
    * @param <U> U 
    */
    public static class Pair<T, U> {
        
        /**TO DO COMMENT*/
        public final T first;
        
        /**TO DO COMMENT*/
        public final U second;
        
        /**TO DO COMMENT
        * @param first first
        * @param second second
        */
        Pair(T first, U second) {
            this.first = first;
            this.second = second;
        }
        
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Pair<?, ?> pair = (Pair<?, ?>) o;
            return first.equals(pair.first) && second.equals(pair.second);
        }
        
        @Override
        public int hashCode() {
            return Objects.hash(first, second);
        }
    }
}