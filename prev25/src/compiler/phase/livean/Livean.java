package compiler.phase.livean;

import java.util.*;
import compiler.phase.*;
import compiler.phase.abstr.*;
import compiler.phase.memory.*;
import compiler.phase.imcgen.*;
import compiler.phase.imclin.*;
import compiler.phase.asmgen.*;
import compiler.common.report.*;
import java.util.stream.Collectors;


/**TO DO COMMENT*/
public class Livean extends Phase  {

    /**TO DO COMMENT*/
    public static ArrayList<CommandType.Command> asmUkazi = new ArrayList<>();

    /**TO DO COMMENT*/
    public Livean(){
        super("livean");
    }

    /**TO DO COMMENT */
    public static HashMap<CommandType.Command, CommandType.LiveanType> inOutVariable = new HashMap<>();

    /**TO DO COMMENT
    * @param  asmUkazi asmUkazi
    * @return return
    */
    public HashMap<CommandType.Command, CommandType.LiveanType> getTableInOut(ArrayList<CommandType.Command> asmUkazi) {
        // 1. Initialization - only for relevant commands
        initializeInOutSets(asmUkazi, inOutVariable);
        
        // 2. Iterative algorithm
        boolean changed;
        int iterationCount = 0;
        final int MAX_ITERATIONS = asmUkazi.size() * 2;
        
        do {
            changed = false;
            iterationCount++;
            
            // Process instructions in reverse order
            for (int i = asmUkazi.size() - 1; i >= 0; i--) {
                CommandType.Command cmd = asmUkazi.get(i);
                
                if (!AsmGen.defUseVariable.containsKey(cmd)) {
                    continue;
                }
                
                CommandType.Useable useDef = AsmGen.defUseVariable.get(cmd);
                CommandType.LiveanType live = inOutVariable.get(cmd);
                
                // Store old values for comparison (using TreeSet for consistent ordering)
                Set<String> oldIn = new TreeSet<>(live.in);
                Set<String> oldOut = new TreeSet<>(live.out);
                
                // Calculate new OUT set - ensure no duplicates
                Set<String> newOut = new TreeSet<>();
                for (CommandType.Command succ : getSuccessors(cmd, i, asmUkazi)) {
                    if (inOutVariable.containsKey(succ)) {
                        newOut.addAll(inOutVariable.get(succ).in);
                    }
                }
                live.out = new ArrayList<>(newOut);
                
                // Calculate new IN set: IN = USE ∪ (OUT - DEF) - ensure no duplicates
                Set<String> newIn = new TreeSet<>();
                
                // Add used temporaries (filtered and deduplicated)
                if (useDef.use != null) {
                    newIn.addAll(useDef.use.stream()
                        .filter(this::isTemporaryRegister)
                        .collect(Collectors.toSet()));
                }
                
                // Add OUT-DEF (filtered and deduplicated)
                Set<String> outMinusDef = newOut.stream()
                    .filter(reg -> useDef.def == null || !useDef.def.contains(reg))
                    .collect(Collectors.toSet());
                newIn.addAll(outMinusDef);
                
                live.in = new ArrayList<>(newIn);
                
                // Check for changes using TreeSets for consistent comparison
                if (!new TreeSet<>(live.in).equals(oldIn) || 
                    !new TreeSet<>(live.out).equals(oldOut)) {
                    changed = true;
                }
            }
            
            if (iterationCount >= MAX_ITERATIONS) {
                Report.warning("Live analysis exceeded maximum iterations");
                break;
            }
        } while (changed);
        
        return inOutVariable;
    }

    /**TO DO COMMENT
    * @param  asmUkazi asmUkazi
    * @param inOutVariable inOutVariable
    */
    private void initializeInOutSets(ArrayList<CommandType.Command> asmUkazi,
                                HashMap<CommandType.Command, CommandType.LiveanType> inOutVariable) {
        for (CommandType.Command cmd : asmUkazi) {
            // Initialize for all commands that could affect flow or use registers
            if (AsmGen.defUseVariable.containsKey(cmd) || 
                (cmd instanceof CommandType.Operation && 
                (isJumpOperation(((CommandType.Operation)cmd).op) ||
                isMemoryOperation(((CommandType.Operation)cmd).op)))) {
                inOutVariable.putIfAbsent(cmd, new CommandType.LiveanType());
            }
        }
    }

    /**TO DO COMMENT
    * @param  cmd cmd
    * @param currentIndex currentIndex
    * @param asmUkazi asmUkazi
    * @return nekaj
    */
    private List<CommandType.Command> getSuccessors(CommandType.Command cmd, int currentIndex, 
                                                ArrayList<CommandType.Command> asmUkazi) {
        List<CommandType.Command> successors = new ArrayList<>();
        
        // 1. Fall-through successor
        if (!isUnconditionalJump(cmd)) {
            int nextIndex = currentIndex + 1;
            while (nextIndex < asmUkazi.size() && shouldSkipCommand(asmUkazi.get(nextIndex))) {
                nextIndex++;
            }
            if (nextIndex < asmUkazi.size()) {
                successors.add(asmUkazi.get(nextIndex));
            }
        }
        
        // 2. Jump/branch successors
        if (cmd instanceof CommandType.Operation) {
            CommandType.Operation op = (CommandType.Operation) cmd;
            if (isJumpOperation(op.op)) {
                String targetLabel = extractJumpTarget(op);
                if (targetLabel != null) {
                    // Find label and add next non-skipped instruction
                    for (int i = 0; i < asmUkazi.size(); i++) {
                        if (asmUkazi.get(i) instanceof CommandType.Label &&
                            ((CommandType.Label)asmUkazi.get(i)).name.equals(targetLabel + ":")) {
                            int labelNext = i + 1;
                            while (labelNext < asmUkazi.size() && 
                                shouldSkipCommand(asmUkazi.get(labelNext))) {
                                labelNext++;
                            }
                            if (labelNext < asmUkazi.size()) {
                                successors.add(asmUkazi.get(labelNext));
                            }
                            break;
                        }
                    }
                }
            }
        }
        
        return successors;
    }

    /**TO DO COMMENT
    * @param  cmd cmd
    * @return boolean
    */
    private boolean shouldSkipCommand(CommandType.Command cmd) {
        return cmd instanceof CommandType.Decorator || 
               cmd instanceof CommandType.DataDirective;
    }

    // private boolean isTemporaryRegister(String reg) {
    //     return reg != null && reg.startsWith("T");
    // }


    /**TO DO COMMENT
    * @param  op op
    * @return boolean
    */
    private boolean isJumpOperation(String op) {
        return op.equals("beq") || op.equals("bne") || 
               op.equals("blt") || op.equals("bge") || 
               op.equals("jal");
    }

    /**TO DO COMMENT
    * @param  live live
    * @param  useDef useDef
    * @param  cmd cmd
    */
    private void calculateInSet(CommandType.LiveanType live, CommandType.Useable useDef, 
                            CommandType.Command cmd) {
        live.in.clear();
        
        // 1. Add all used temporaries
        if (useDef != null && useDef.use != null) {
            live.in.addAll(useDef.use.stream()
                .filter(this::isTemporaryRegister)
                .collect(Collectors.toSet()));
        }
        
        // 2. For memory operations, add base address register
        if (cmd instanceof CommandType.Operation) {
            CommandType.Operation op = (CommandType.Operation) cmd;
            if (isMemoryOperation(op.op) && op.src2 != null) {
                String baseReg = extractBaseRegister(op.src2);
                if (baseReg != null && isTemporaryRegister(baseReg)) {
                    live.in.add(baseReg);
                }
            }
        }
        
        // 3. Add OUT-DEF
        Set<String> outMinusDef = live.out.stream()
            .filter(reg -> useDef == null || useDef.def == null || !useDef.def.contains(reg))
            .collect(Collectors.toSet());
        live.in.addAll(outMinusDef);
        
        // Remove duplicates and sort
        live.in = new ArrayList<>(new TreeSet<>(live.in));
    }

    /**TO DO COMMENT
    * @param  live live
    * @param  oldIn oldIn
    * @param  oldOut oldOut
    * @return boolean
    */
    private boolean hasChanged(CommandType.LiveanType live, Set<String> oldIn, Set<String> oldOut) {
        Set<String> currentIn = new HashSet<>(live.in);
        Set<String> currentOut = new HashSet<>(live.out);
        return !currentIn.equals(oldIn) || !currentOut.equals(oldOut);
    }

    /**TO DO COMMENT
    * @param  reg reg
    * @return boolean
    */
    private boolean isTemporaryRegister(String reg) {
        // Only track T-prefixed registers (T0, T1, etc.)
        return reg != null && reg.matches("T\\d+");
    }

    /**
    * Extracts the jump target label from a jump/branch operation
    * Handles both direct jumps (jal L1) and conditional branches (beq T1, T2, L1)
    * @param op op
    * @return String
    */
    private String extractJumpTarget(CommandType.Operation op) {
        if (op == null || op.op == null) {
            return null;
        }

        // For unconditional jumps (jal, jalr, j)
        if (op.op.equals("jal") || op.op.equals("j")) {
            return op.src1;  // Format: "jal L1" or "j L1"
        }
        
        // For conditional branches (beq, bne, etc.)
        if (isConditionalBranch(op.op)) {
            return op.src2;  // Format: "beq T1, T2, L1"
        }
        
        // For jalr (indirect jumps)
        if (op.op.equals("jalr")) {
            // jalr has no explicit label target (uses register)
            return null;
        }
        
        return null;
    }

    /** Helper to identify conditional branch operations 
    * @param opcode opcode
    * @return boolean boolean
    */
    private boolean isConditionalBranch(String opcode) {
        return opcode.equals("beq") || opcode.equals("bne") || 
            opcode.equals("blt") || opcode.equals("bge") ||
            opcode.equals("bltu") || opcode.equals("bgeu");
    }

    /**TO DO COMMENT
    * @param  cmd cmd
    * @return boolean
    */
    private boolean isUnconditionalJump(CommandType.Command cmd) {
        if (cmd instanceof CommandType.Operation) {
            String op = ((CommandType.Operation)cmd).op;
            return op.equals("jal") || op.equals("j") || op.equals("jalr");
        }
        return false;
    }

    /**TO DO COMMENT
    * @param  op op
    * @return boolean
    */
    private boolean isMemoryOperation(String op) {
        return op.equals("ld") || op.equals("sd") || op.equals("lw") || op.equals("sw");
    }

    /**TO DO COMMENT
    * @param  addr addr
    * @return String
    */
    private String extractBaseRegister(String addr) {
        // Extract register from formats like "8(sp)" or "0(T3)"
        if (addr.contains("(")) {
            return addr.substring(addr.indexOf("(") + 1, addr.indexOf(")"));
        }
        return null;
    }
}