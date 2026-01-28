package compiler.phase.regall;

import java.util.*;
import compiler.phase.*;
import compiler.phase.abstr.*;
import compiler.phase.memory.*;
import compiler.phase.imcgen.*;
import compiler.phase.imclin.*;
import compiler.phase.asmgen.*;
import compiler.common.report.*;
import compiler.phase.livean.*;
import java.util.stream.Collectors;

/**TO DO COMMENT*/
public class Regall extends Phase {

    /**TO DO COMMENT*/
    public Regall() {
        super("regall");
    }
    
    /**TO DO COMMENT*/
    public boolean result = false;
    
    /**TO DO COMMENT*/
    public int numRegister;

    /**TO DO COMMENT*/
    public Map<String, Integer> coloring;
    
    // Razred za hranjenje informacij med barvanjem
    /**TO DO COMMENT*/
    private static class NodeInfo {
        /**TO DO COMMENT*/
        int degree;
        
        /**TO DO COMMENT*/
        boolean removed;
        
        /**TO DO COMMENT*/
        Set<String> adjacent;
        
        /**TO DO COMMENT
        * @param adjacent adjacent
        */
        public NodeInfo(Set<String> adjacent) {
            this.adjacent = new HashSet<>(adjacent);
            this.degree = adjacent.size();
            this.removed = false;
        }
    }

    /** NAME
    * @param interferenceGraph interferenceGraph
    * @return return
    */
    public ArrayList<CommandType.Command> dodeliRegistre(InterferenceGraph interferenceGraph) {
        // 1. Inicializacija
        Map<String, NodeInfo> graph = new HashMap<>();
        Stack<String> stack = new Stack<>();
        MoveConnections moveConnections = interferenceGraph.getMoveConnections();
        
        // 2. Kopiranje grafa - samo vozlišča iz temporaries
        for (String temp : interferenceGraph.temporaries) {
            Set<String> neighbors = new HashSet<>();
            for (String neighbor : interferenceGraph.adjacencyList.getOrDefault(temp, Collections.emptySet())) {
                if (interferenceGraph.temporaries.contains(neighbor)) {
                    neighbors.add(neighbor);
                }
            }
            graph.put(temp, new NodeInfo(neighbors));
        }
        
        // Debug izpis začetnega stanja
        // System.out.println("Začetni graf (" + graph.size() + " vozlišč):");
        // System.out.println(interferenceGraph.toString());
        
        // 3. Glavna zanka za barvanje
        int iteration = 0;
        int maxIterations = graph.size() * 2; // Varnostni mehanizem
        while (!graph.isEmpty() && iteration++ < maxIterations) {
            // System.out.println("Iteracija " + iteration + ", velikost grafa: " + graph.size());
            
            // Faza 1: Simplify
            if (simplifyPhase(graph, stack, moveConnections)) {
                // System.out.println("Simplify uspešen");
                continue;
            }
            
            // Faza 2: Coalesce
            if (coalescePhase(graph, stack, moveConnections)) {
                // System.out.println("Coalesce uspešen");
                continue;
            }
            
            // Faza 3: Freeze
            if (freezePhase(graph, stack, moveConnections)) {
                // System.out.println("Freeze uspešen");
                continue;
            }
            
            // Faza 4: Spill
            spillPhase(graph, stack);
            // System.out.println("Spill izveden");
        }
        
        // if (iteration >= maxIterations) {
        //     System.err.println("Opozorilo: Dosežena največja število iteracij!");
        // }
        
        // 4. Dodeljevanje registrov
        coloring = assignColors(stack, interferenceGraph.adjacencyList);
        result = !coloring.values().contains(-1); // true, če ni spillov

        if(result){
            // Debug izpis barvanja
            // System.out.println("Rezultat barvanja:");
            // coloring.forEach((k, v) -> System.out.println(k + " -> " + (v == -1 ? "SPILL" : "x" + v)));
            
            // 5. Posodobitev ukazov z registri
            return updateCommands(coloring);
        }
        
        return null;
    }

    /** NAME
    * @param graph graph
    * @param stack stack
    * @param moveConnections moveConnections
    * @return return
    */
    private boolean simplifyPhase(Map<String, NodeInfo> graph, Stack<String> stack, MoveConnections moveConnections) {
        // Najdemo prvo vozlišče s stopnjo < numRegister brez MOVE povezav
        for (Map.Entry<String, NodeInfo> entry : graph.entrySet()) {
            String temp = entry.getKey();
            NodeInfo info = entry.getValue();
            
            if (!info.removed && info.degree < numRegister && 
                !hasMoveEdges(temp, graph, moveConnections)) {
                
                // System.out.println("Simplify: odstranjujem " + temp + " (stopnja " + info.degree + ")");
                stack.push(temp);
                info.removed = true;
                decrementNeighborsDegree(graph, temp);
                
                // Fizično odstranimo vozlišče iz grafa
                graph.remove(temp);
                return true;
            }
        }
        return false;
    }

    /** NAME
    * @param graph graph
    * @param stack stack
    * @param moveConnections moveConnections
    * @return return
    */
    private boolean coalescePhase(Map<String, NodeInfo> graph, Stack<String> stack, MoveConnections moveConnections) {
        // Najdemo vse MOVE povezave med vozlišči, ki so še v grafu
        for (MoveConnections.Pair<String, String> edge : moveConnections.moveEdges) {
            String u = edge.first;
            String v = edge.second;
            
            // Preverimo, če obe vozlišči še obstajata v grafu
            if (!graph.containsKey(u) || !graph.containsKey(v)) {
                continue;
            }
            
            NodeInfo uInfo = graph.get(u);
            NodeInfo vInfo = graph.get(v);
            
            // Preskočimo že odstranjena vozlišča
            if (uInfo.removed || vInfo.removed) {
                continue;
            }
            
            // Ustvarimo množico vseh skupnih sosedov, ki so še v grafu
            Set<String> unionNeighbors = new HashSet<>();
            
            // Dodaj sosede od u, če še obstajajo v grafu
            for (String neighbor : uInfo.adjacent) {
                if (graph.containsKey(neighbor) && !graph.get(neighbor).removed) {
                    unionNeighbors.add(neighbor);
                }
            }
            
            // Dodaj sosede od v, če še obstajajo v grafu
            for (String neighbor : vInfo.adjacent) {
                if (graph.containsKey(neighbor) && !graph.get(neighbor).removed) {
                    unionNeighbors.add(neighbor);
                }
            }
            
            // Odstranimo u in v iz sosedov (če sta bila dodana)
            unionNeighbors.remove(u);
            unionNeighbors.remove(v);
            
            // Preverimo Briggsovo pravilo
            if (unionNeighbors.size() < numRegister) {
                // System.out.println("Coalesce: združujem " + u + " in " + v + ", skupni sosedje: " + unionNeighbors.size() + "/" + numRegister);
                
                // Ustvarimo novo združeno vozlišče
                String merged = u + "," + v;
                NodeInfo mergedInfo = new NodeInfo(unionNeighbors);
                
                // Posodobimo vse sosede
                for (String neighbor : unionNeighbors) {
                    NodeInfo neighborInfo = graph.get(neighbor);
                    
                    // Odstranimo stare povezave
                    neighborInfo.adjacent.remove(u);
                    neighborInfo.adjacent.remove(v);
                    
                    // Dodamo novo povezavo
                    neighborInfo.adjacent.add(merged);
                    
                    // Posodobimo stopnjo
                    neighborInfo.degree = neighborInfo.adjacent.size();
                }
                
                // Odstranimo stari vozlišči iz grafa
                graph.remove(u);
                graph.remove(v);
                
                // Dodamo novo združeno vozlišče
                graph.put(merged, mergedInfo);
                
                return true;
            }
        }
        return false;
    }

    /** NAME
    * @param graph graph
    * @param stack stack
    * @param moveConnections moveConnections
    * @return return
    */
    private boolean freezePhase(Map<String, NodeInfo> graph, Stack<String> stack, MoveConnections moveConnections) {
        // Najdemo prvo vozlišče z MOVE povezavami in stopnjo < numRegister
        for (Map.Entry<String, NodeInfo> entry : graph.entrySet()) {
            String temp = entry.getKey();
            NodeInfo info = entry.getValue();
            
            if (!info.removed && info.degree < numRegister && 
                hasMoveEdges(temp, graph, moveConnections)) {
                
                // System.out.println("Freeze: odstranjujem " + temp + " (stopnja " + info.degree + ")");
                stack.push(temp);
                info.removed = true;
                decrementNeighborsDegree(graph, temp);
                
                // Fizično odstranimo vozlišče iz grafa
                graph.remove(temp);
                return true;
            }
        }
        return false;
    }

    /** NAME
    * @param graph graph
    * @param stack stack
    */
    private void spillPhase(Map<String, NodeInfo> graph, Stack<String> stack) {
        // Izberemo vozlišče z največjo stopnjo
        String toSpill = null;
        int maxDegree = -1;
        
        for (Map.Entry<String, NodeInfo> entry : graph.entrySet()) {
            if (!entry.getValue().removed && entry.getValue().degree > maxDegree) {
                toSpill = entry.getKey();
                maxDegree = entry.getValue().degree;
            }
        }
        
        if (toSpill != null) {
            // System.out.println("Spill: odstranjujem " + toSpill + " (stopnja " + maxDegree + ")");
            stack.push(toSpill);
            graph.get(toSpill).removed = true;
            decrementNeighborsDegree(graph, toSpill);
            
            // Fizično odstranimo vozlišče iz grafa
            graph.remove(toSpill);
        }
    }

    /** NAME
    * @param stack stack
    * @param originalAdjacencyList originalAdjacencyList
    * @return return
    */        
    private Map<String, Integer> assignColors(Stack<String> stack, Map<String, Set<String>> originalAdjacencyList) {
        Map<String, Integer> coloring = new HashMap<>();
        Set<Integer> usedColors = new HashSet<>();
        
        while (!stack.isEmpty()) {
            String temp = stack.pop();
            usedColors.clear();
            
            // Ustvarimo kopijo originalnega grafa za varno iteracijo
            Set<String> neighbors = new HashSet<>(originalAdjacencyList.getOrDefault(temp, Collections.emptySet()));
            
            // Poiščemo vse barve sosedov (ki so bili že pobarvani)
            for (String neighbor : neighbors) {
                if (coloring.containsKey(neighbor)) {
                    usedColors.add(coloring.get(neighbor));
                }
            }
            
            // Poiščemo prvo razpoložljivo barvo
            int color = 0;
            while (color < numRegister) {
                if (!usedColors.contains(color)) {
                    coloring.put(temp, color);
                    break;
                }
                color++;
            }
            
            // Če ne najdemo barve, je spilling
            if (color >= numRegister) {
                coloring.put(temp, -1); // Označimo za spilling
                result = false;
            }
        }
        
        return coloring;
    }
    
    /** NAME
    * @param coloring2 graph
    * @return return
    */
    private ArrayList<CommandType.Command> updateCommands(Map<String, Integer> coloring2) {
        // TODO: Implementiraj posodobitev ukazov z registri
        // To bo odvisno od vaše specifične implementacije ukazov

        Map<String, Integer> coloring = new HashMap<>();

        for (Map.Entry<String, Integer> entry : coloring2.entrySet()) {
            String[] keys = entry.getKey().split(",");
            for (String key : keys) {
                coloring.put(key.trim(), entry.getValue() + 3); // Dodeljevanje registrov se zacne z x3
            }
        }

        ArrayList<CommandType.Command> regUkazi = new ArrayList<>();
        for(CommandType.Command cmd : AsmGen.ukazi()){
            if(cmd instanceof CommandType.Decorator || cmd instanceof CommandType.Label || cmd instanceof CommandType.DataDirective){
                regUkazi.add(cmd);
            }
            else if(cmd instanceof CommandType.Move){
                CommandType.Move move = (CommandType.Move) cmd;
                if(coloring.get(move.dest) != null)
                    move.dest = "x" + coloring.get(move.dest);
                if(coloring.get(move.src) != null)
                    move.src = "x" + coloring.get(move.src);
                if(!move.dest.equals(move.src))
                    regUkazi.add(move);
            }
            else if(cmd instanceof CommandType.Operation){
                CommandType.Operation operation = (CommandType.Operation) cmd; 
                if(coloring.get(operation.dest) != null)
                    operation.dest = "x" + coloring.get(operation.dest);
                
                if(operation.tip != null){
                        if(coloring.get(operation.tip) != null)
                            operation.tip = "x" + coloring.get(operation.tip);
                }
                else{
                    if(coloring.get(operation.src1) != null)
                        operation.src1 = "x" + coloring.get(operation.src1);
                }
                if(operation.src2 != null){
                    if(coloring.get(operation.src2) != null)
                        operation.src2 = "x" + coloring.get(operation.src2);
                }
                regUkazi.add(operation);
            }
        }

        return regUkazi;
    }
    

    // Pomožne metode
    /** NAME
    * @param temp temp
    * @param graph graph
    * @param moveConnections gramoveConnectionsph
    * @return return
    */
    private boolean hasMoveEdges(String temp, Map<String, NodeInfo> graph, MoveConnections moveConnections) {
        for (MoveConnections.Pair<String, String> edge : moveConnections.moveEdges) {
            if ((edge.first.equals(temp) && graph.containsKey(edge.second)) || 
                (edge.second.equals(temp) && graph.containsKey(edge.first))) {
                return true;
            }
        }
        return false;
    }
    
    /** NAME
    * @param temp temp
    * @param graph graph
    */
    private void decrementNeighborsDegree(Map<String, NodeInfo> graph, String temp) {
        for (String neighbor : graph.get(temp).adjacent) {
            NodeInfo neighborInfo = graph.get(neighbor);
            if (neighborInfo != null && !neighborInfo.removed) {
                neighborInfo.degree--;
            }
        }
    }

    /** NAME
    * @param ukazi ukazi
    * @param coloring coloring
    * @param numRegisters numRegisters
    * @return return
    */
    public ArrayList<CommandType.Command> splitAndReallocate(ArrayList<CommandType.Command> ukazi, Map<String, Integer> coloring, int numRegisters) {
        // 1. Identify spilled temporaries
        Set<String> spilledTemps = coloring.entrySet().stream()
            .filter(e -> e.getValue() == -1)
            .map(Map.Entry::getKey)
            .collect(Collectors.toSet());

        if (spilledTemps.isEmpty()) {
            return ukazi;
        }

        // 2. For each spilled temp, find split points
        for (String temp : spilledTemps) {
            ukazi = splitTempLiveRange(ukazi, temp, numRegisters);
        }

        return ukazi;
    }

    /** NAME
    * @param ukazi ukazi
    * @param temp temp
    * @param numRegisters numRegisters
    * @return return
    */
    private ArrayList<CommandType.Command> splitTempLiveRange(ArrayList<CommandType.Command> ukazi, String temp, int numRegisters) {
        ArrayList<CommandType.Command> newUkazi = new ArrayList<>();
        String currentVersion = temp;
        int versionCounter = 0;

        for (CommandType.Command cmd : ukazi) {
            // Skip non-instruction commands
            if (cmd instanceof CommandType.Decorator || 
                cmd instanceof CommandType.Label || 
                cmd instanceof CommandType.DataDirective) {
                newUkazi.add(cmd);
                continue;
            }

            CommandType.Useable useDef = AsmGen.defUseVariable.get(cmd);
            if (useDef == null) {
                newUkazi.add(cmd);
                continue;
            }

            // Check if this instruction uses or defines our spilled temp
            boolean usesTemp = useDef.use != null && useDef.use.contains(temp);
            boolean definesTemp = useDef.def != null && useDef.def.contains(temp);

            if (usesTemp || definesTemp) {
                // Create new version
                String newVersion = temp + "_" + (versionCounter++);
                
                // Modify the command to use new version
                CommandType.Command modifiedCmd = replaceTempInCommand(cmd, currentVersion, newVersion);
                newUkazi.add(modifiedCmd);
                
                // If this was a use (not definition), insert move from previous version
                if (usesTemp && !definesTemp) {
                    CommandType.Move move = new CommandType.Move("mv", newVersion, currentVersion);
                    newUkazi.add(move);
                    
                    // Update DEF/USE for the move
                    CommandType.Useable moveUseDef = new CommandType.Useable();
                    moveUseDef.def.add(newVersion);
                    moveUseDef.use.add(currentVersion);
                    AsmGen.defUseVariable.put(move, moveUseDef);
                }
                
                currentVersion = newVersion;
            } else {
                newUkazi.add(cmd);
            }
        }

        return newUkazi;
    }

    /** NAME
    * @param cmd cmd
    * @param oldTemp oldTemp
    * @param newTemp newTemp
    * @return return
    */
    private CommandType.Command replaceTempInCommand(CommandType.Command cmd, String oldTemp, String newTemp) {
        if (cmd instanceof CommandType.Move) {
            CommandType.Move move = (CommandType.Move) cmd;
            String dest = move.dest.equals(oldTemp) ? newTemp : move.dest;
            String src = move.src.equals(oldTemp) ? newTemp : move.src;
            return new CommandType.Move(move.name, dest, src);
        }
        else if (cmd instanceof CommandType.Operation) {
            CommandType.Operation op = (CommandType.Operation) cmd;
            String dest = (op.dest != null && op.dest.equals(oldTemp)) ? newTemp : op.dest;
            String src1 = (op.src1 != null && op.src1.equals(oldTemp)) ? newTemp : op.src1;
            String src2 = (op.src2 != null && op.src2.equals(oldTemp)) ? newTemp : op.src2;
            return new CommandType.Operation(op.op, dest, src1, src2, op.tip);
        }
        return cmd;
    }

}