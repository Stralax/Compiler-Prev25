package compiler.phase.livean;

import java.util.*;
import compiler.phase.asmgen.*;

/**TO DO COMMENT*/
public class InterferenceGraph {
    
    /**TO DO COMMENT*/
    public final Map<String, Set<String>> adjacencyList;
    
    /**TO DO COMMENT*/
    public final Set<String> temporaries;

    /**TO DO COMMENT*/
    private MoveConnections moveConnections;

    /**TO DO COMMENT*/
    public InterferenceGraph() {
        this.adjacencyList = new HashMap<>();
        this.temporaries = new HashSet<>();
        this.moveConnections = null;
    }

    /**TO DO COMMENT
    * @return return 
    */
    public MoveConnections getMoveConnections() {
        return this.moveConnections;
    }

    /**TO DO COMMENT
    * @param temp temp
    */
    public void addTemporary(String temp) {
        if (isTemporaryRegister(temp) && !temporaries.contains(temp)) {
            temporaries.add(temp);
            adjacencyList.put(temp, new HashSet<>());
        }
    }

    /**TO DO COMMENT
    * @param temp1 temp1
    * @param temp2 temp2
    */
    public void addInterference(String temp1, String temp2) {
        if (temp1 == null || temp2 == null || 
            !isTemporaryRegister(temp1) || 
            !isTemporaryRegister(temp2) || 
            temp1.equals(temp2)) {
            return;
        }
        
        // Ensure both temporaries exist in the graph
        addTemporary(temp1);
        addTemporary(temp2);
        
        // Safe to get since we just added them
        adjacencyList.get(temp1).add(temp2);
        adjacencyList.get(temp2).add(temp1);
    }

    /**TO DO COMMENT
    * @param asmUkazi asmUkazi
    * @param inOutVariable inOutVariable
    * @param defUseVariable defUseVariable
    * @return InterferenceGraph
    */
    public static InterferenceGraph buildFromLiveAnalysis(
            ArrayList<CommandType.Command> asmUkazi,
            HashMap<CommandType.Command, CommandType.LiveanType> inOutVariable,
            HashMap<CommandType.Command, CommandType.Useable> defUseVariable) {
        
        InterferenceGraph graph = new InterferenceGraph();
        graph.moveConnections = new MoveConnections();

        // First pass: Add all temporary variables
        for (CommandType.Command cmd : asmUkazi) {
            if (shouldSkipCommand(cmd)) continue;

            // Sledimo MOVE ukazom
            if (cmd instanceof CommandType.Move) {
                CommandType.Move moveCmd = (CommandType.Move)cmd;
                if (isTemporaryRegister(moveCmd.src) && isTemporaryRegister(moveCmd.dest)) {
                    graph.moveConnections.addMoveConnection(moveCmd.src, moveCmd.dest);
                }
            }
            
            CommandType.Useable useDef = defUseVariable.getOrDefault(cmd, new CommandType.Useable());
            CommandType.LiveanType live = inOutVariable.getOrDefault(cmd, new CommandType.LiveanType());

            // Add all DEF and USE temporaries
            addAllTemporaries(graph, useDef.def);
            addAllTemporaries(graph, useDef.use);
            addAllTemporaries(graph, live.in);
            addAllTemporaries(graph, live.out);
        }

        // Second pass: Add interference edges
        for (CommandType.Command cmd : asmUkazi) {
            if (shouldSkipCommand(cmd)) continue;

            CommandType.Useable useDef = defUseVariable.getOrDefault(cmd, new CommandType.Useable());
            CommandType.LiveanType live = inOutVariable.getOrDefault(cmd, new CommandType.LiveanType());

            // DEF-USE interference within instruction
            for (String def : useDef.def) {
                for (String use : useDef.use) {
                    graph.addInterference(def, use);
                }
            }

            // DEF-OUT interference
            for (String def : useDef.def) {
                for (String out : live.out) {
                    graph.addInterference(def, out);
                }
            }

            // Special handling for memory operations
            if (cmd instanceof CommandType.Operation) {
                handleMemoryOperations((CommandType.Operation)cmd, graph);
            }
        }

        // Third pass: Control flow interferences
        addControlFlowInterferences(asmUkazi, graph, inOutVariable);
        
        return graph;
    }

    /**TO DO COMMENT
    * @param op op
    * @param graph graph
    */
    private static void handleMemoryOperations(CommandType.Operation op, InterferenceGraph graph) {
        if (isMemoryOperation(op.op) && op.src2 != null) {
            String baseReg = extractBaseRegister(op.src2);
            if (isTemporaryRegister(baseReg)) {
                if (op.op.equals("ld") || op.op.equals("lw")) {
                    graph.addInterference(op.dest, baseReg);
                } else if (op.op.equals("sd") || op.op.equals("sw")) {
                    graph.addInterference(op.src1, baseReg);
                }
            }
        }
    }

    /**TO DO COMMENT
    * @param asmUkazi asmUkazi
    * @param graph graph
    * @param inOutVariable inOutVariable
    */
    private static void addControlFlowInterferences(ArrayList<CommandType.Command> asmUkazi,
                                                 InterferenceGraph graph,
                                                 HashMap<CommandType.Command, CommandType.LiveanType> inOutVariable) {
        
        for (CommandType.Command cmd : asmUkazi) {
            if (shouldSkipCommand(cmd)) continue;
            
            CommandType.LiveanType live = inOutVariable.getOrDefault(cmd, new CommandType.LiveanType());
            
            if (cmd instanceof CommandType.Operation && isJumpOperation(((CommandType.Operation)cmd).op)) {
                // Add interferences between all live variables at jump points
                Set<String> liveSet = new HashSet<>(live.in);
                for (String temp1 : liveSet) {
                    for (String temp2 : liveSet) {
                        graph.addInterference(temp1, temp2);
                    }
                }
            }
        }
    }

    /**TO DO COMMENT
    * @param op op
    * @return boolean  
    */
    private static boolean isMemoryOperation(String op) {
        return op.equals("ld") || op.equals("sd") || op.equals("lw") || op.equals("sw");
    }

    /**TO DO COMMENT
    * @param addr addr
    * @return String  
    */
    private static String extractBaseRegister(String addr) {
        if (addr.contains("(")) {
            return addr.substring(addr.indexOf("(") + 1, addr.indexOf(")"));
        }
        return null;
    }

    /**TO DO COMMENT
    * @param op op
    * @return boolean  
    */
    private static boolean isJumpOperation(String op) {
        return op.equals("beq") || op.equals("bne") || op.equals("jal") || op.equals("j");
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Interference Graph:\n");
        
        // Uporabi TreeSet za urejen izpis
        for (String temp : new TreeSet<>(temporaries)) {
            Set<String> interferences = adjacencyList.getOrDefault(temp, Collections.emptySet());
            sb.append(temp).append(": ");
            
            if (interferences.isEmpty()) {
                
            } else {
                sb.append(String.join(", ", interferences));
            }
            sb.append("\n");
        }
        
        return sb.toString();
    }

    /**TO DO COMMENT
    * @return nekaj 
    */
    private Map<String, Set<String>> findConnectedComponents() {
        Map<String, Set<String>> components = new HashMap<>();
        Set<String> visited = new HashSet<>();
        
        for (String temp : temporaries) {
            if (!visited.contains(temp)) {
                Set<String> component = new HashSet<>();
                dfs(temp, visited, component);
                components.put(temp, component);
            }
        }
        return components;
    }

    /**TO DO COMMENT
    * @param current current
    * @param visited visited
    * @param component component  
    */
    private void dfs(String current, Set<String> visited, Set<String> component) {
        visited.add(current);
        component.add(current);
        for (String neighbor : adjacencyList.getOrDefault(current, Collections.emptySet())) {
            if (!visited.contains(neighbor)) {
                dfs(neighbor, visited, component);
            }
        }
    }

    /**TO DO COMMENT
    * @param cmd cmd
    * @return boolean
    */
    private static boolean shouldSkipCommand(CommandType.Command cmd) {
        return cmd instanceof CommandType.Decorator || 
               cmd instanceof CommandType.DataDirective;
    }

    /**TO DO COMMENT
    * @param reg reg
    * @return boolean
    */
    private static boolean isTemporaryRegister(String reg) {
        return reg != null && reg.matches("T\\d+");
    }

    /**TO DO COMMENT
    * @param graph graph
    * @param temps temps
    */
    private static void addAllTemporaries(InterferenceGraph graph, List<String> temps) {
        if (temps == null) return;
        for (String temp : temps) {
            graph.addTemporary(temp);
        }
    }
}
