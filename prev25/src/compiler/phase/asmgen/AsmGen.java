package compiler.phase.asmgen;

import java.util.*;
import compiler.phase.*;
import compiler.phase.abstr.*;
import compiler.phase.memory.*;
import compiler.phase.imcgen.*;
import compiler.phase.imclin.*;
import compiler.common.report.*;

/**TO DO COMMENT*/
public class AsmGen extends Phase  {

    /**TO DO COMMENT*/
    public AsmGen(){
        super("asmgen");
    }

    /**TO DO COMMENT*/
    private MEM.Temp FP = null;

    /**TO DO COMMENT*/
    private long odmik = 0;

    /**TO DO COMMENT*/
    private String lastUsedTemp = "";

    /**novi temp */
    private MEM.Temp tem = new MEM.Temp();

    /**boolean temp */
    private boolean Btemp = false; 

    /** Counter for temporary registers */
    private long tempCounter = tem.temp;

    /** Current function frame for stack operations */
    private MEM.Frame currentFrame = null;

    /**TO DO COMMENT*/
    private static ArrayList<CommandType.Command> asmUkazi = new ArrayList<>();

    /**TO DO COMMENT
    * @return nekaj
    */
    public static ArrayList<CommandType.Command> ukazi(){
        return asmUkazi;
    }

    /**TO DO COMMENT */
    public static HashMap<CommandType.Command, CommandType.Useable> defUseVariable = new HashMap<>();

    /**TO DO COMMENT */
    public static HashMap<CommandType.Command, String> conditions = new HashMap<>();

    /**TO DO COMMENT*/
    public void makeAsmCommand(){
        asmUkazi = new ArrayList<>();;
        dataCommand();
        codeCommand();
    }

    /**
    * Pretvori dani Java string v escape-an string, ki je varen za uporabo v RISC-V asemblerju (.data sekcija).
    * @param input input
    * @return string
    */
    public static String escapeForRiscV(String input) {
        StringBuilder sb = new StringBuilder();

        for (char c : input.toCharArray()) {
            switch (c) {
                case '\"':
                    sb.append("\\\""); // escaped dvojni narekovaj
                    break;
                case '\\':
                    sb.append("\\\\"); // escaped backslash
                    break;
                case '\n':
                    sb.append("\\n");  // newline escape
                    break;
                case '\t':
                    sb.append("\\t");  // tab escape
                    break;
                case '\r':
                    sb.append("\\r");  // carriage return
                    break;
                default:
                    if (c < 32 || c > 126) {
                        // ne-printabilni ASCII znaki -> escape kot oktalno
                        sb.append(String.format("\\%03o", (int) c));
                    } else {
                        sb.append(c); // običajni znaki
                    }
                    break;
            }
        }

        return sb.toString();
    }
    
    /** 
     * Generates RISC-V data section commands with automatic type detection.
     * Handles: numbers, booleans, characters, strings (both quoted and unquoted).
     */
    public void dataCommand() {
        asmUkazi.add(new CommandType.Decorator(".data"));
        
        for (LIN.DataChunk chunk : ImcLin.dataChunks()) {
            String label = chunk.label.name;
            long size = chunk.size;
            String init = chunk.init;
            boolean asciz = false;

            // if (init != null && init.charAt(init.length() - 1) == '\n') {
            //    init = init.substring(0, init.length() - 1);
            //     asciz = true;
            // }
            
            if (init == null) {  // VIDI KAJ JE .space
                if(size == 8){
                    asmUkazi.add(new CommandType.DataDirective(label, ".dword", "0"));
                    continue;
                }
                else if(size == 4){
                    asmUkazi.add(new CommandType.DataDirective(label, ".word", "0"));
                }
                else if(size > 8){
                    long i = size;
                    asmUkazi.add(new CommandType.DataDirective(label, ".dword", "0"));
                    i -= 8;
                    while(i >= 8){
                        asmUkazi.add(new CommandType.DataDirective(".dword", "0"));    
                        i -= 8;
                    }
                    while(i >= 4){
                        asmUkazi.add(new CommandType.DataDirective(".word", "0"));    
                        i -= 4;
                    }
                    if(i > 0)
                        asmUkazi.add(new CommandType.DataDirective("# NIJE POTENCA 2", "0"));
                    continue;
                }
                else{
                    asmUkazi.add(new CommandType.DataDirective(label, ".space", String.valueOf(size)));
                    continue;
                }
            }

            //if(asciz){
                asmUkazi.add(new CommandType.DataDirective(label, ".asciz", "\"" + escapeForRiscV(init) + "\""));
            //}
            // else{
            //     asmUkazi.add(new CommandType.DataDirective(label, ".asci", "\"" + init + "\""));
            // }
        }
    }

 

    /** Generate RISC-V assembly code */
    public void codeCommand() {
        asmUkazi.add(new CommandType.Decorator(".text"));
        
        for (LIN.CodeChunk chunk : ImcLin.codeChunks()) {
            currentFrame = chunk.frame;
            

            FP = currentFrame.FP;
            System.out.println(currentFrame.FP);

            // Function prologue
            // asmUkazi.add(new CommandType.Label(chunk.frame.label.name));
            // if (currentFrame.size > 0) {
            //     asmUkazi.add(new CommandType.Operation("addi", "sp", "sp", 
            //         String.valueOf(-currentFrame.size)));
            // }

            CommandType.Label label = new CommandType.Label(currentFrame.label.name);
            asmUkazi.add(label);
            
            // Save return address if needed
            CommandType.Operation command = new CommandType.Operation("sw", "ra", String.valueOf(currentFrame.size - 4) + "(sp)", null); 
            // CommandType.Useable useable = new CommandType.Useable(); 
            // useable.def.add("ra");
            // useable.use.add("sp");
            asmUkazi.add(command);
            //defUseVariable.put(command, useable)
            
            // Process statements
            for (IMC.Stmt stmt : chunk.stmts()) {
                convertStmtToRiscV(stmt);
            }
            
            // Function epilogue
            // asmUkazi.add(new CommandType.Label(chunk.exitLabel.name));
            // asmUkazi.add(new CommandType.Operation("lw", "ra", 
            //     String.valueOf(currentFrame.size - 4) + "(sp)", null));
            
            // if (currentFrame.size > 0) {
            //     asmUkazi.add(new CommandType.Operation("addi", "sp", "sp", String.valueOf(currentFrame.size)));
            // }
            

            CommandType.Operation operation = new CommandType.Operation("jalr", "zero", "ra", "0"); 
            asmUkazi.add(operation);
            conditions.put(operation, "# (return to caller)");
        }
    }

    /**TO DO COMMENT
    * @param stmt stmt
    */
    private void convertStmtToRiscV(IMC.Stmt stmt) {
        if (stmt instanceof IMC.LABEL) {
            IMC.LABEL label = (IMC.LABEL)stmt;
            asmUkazi.add(new CommandType.Label(label.label.name));
        }
        else if (stmt instanceof IMC.MOVE) {
            handleMoveInstruction((IMC.MOVE)stmt);
        }
        else if (stmt instanceof IMC.ESTMT) {
            convertExprToRiscV(((IMC.ESTMT)stmt).expr);
        }
        else if (stmt instanceof IMC.JUMP) {
            IMC.JUMP jump = (IMC.JUMP)stmt;
            String cilj = convertExprToOperand(jump.addr);
            CommandType.Useable useable = new CommandType.Useable();

            
            // Dodavanje return dela zapis na sklad zadnje uporabljen register
            if(lastUsedTemp.equals(FP.toString())){
                lastUsedTemp = "s0";
            }
            CommandType.Operation ret = new CommandType.Operation("sd", lastUsedTemp, "8(s0)", null, null);
            //odmik = 0;
            asmUkazi.add(ret);




            CommandType.Operation operation = new CommandType.Operation("jal", "zero", cilj, null);
            if(Btemp){
                useable.use.add(cilj);
                Btemp = false;
            }
            asmUkazi.add(operation);
            defUseVariable.put(operation, useable);
            conditions.put(operation, "# (uncond. jump)");
        }
        else if (stmt instanceof IMC.CJUMP) {
            handleCjumpInstruction((IMC.CJUMP)stmt);
        }
        else if (stmt instanceof IMC.STMTS) {
            for (IMC.Stmt s : ((IMC.STMTS)stmt).stmts) {
                convertStmtToRiscV(s);
            }
        }
    }

    /**TO DO COMMENT
    * @param move move
    */
    private void handleMoveInstruction(IMC.MOVE move) {
        if (move.dst instanceof IMC.TEMP) {
            if (move.src instanceof IMC.CALL) {
                handleCallInstruction((IMC.CALL)move.src, (IMC.TEMP)move.dst);
            } 
            else if (move.src instanceof IMC.BINOP) {
                handleBinopInstruction((IMC.BINOP)move.src, (IMC.TEMP)move.dst);
            }
            else {
                CommandType.Useable useable = new CommandType.Useable();
                String dest = convertExprToOperand(move.dst);
                if(dest.equals(FP.toString())){
                    dest = "s0";
                }
                if(Btemp && !dest.equals("s0")){
                    useable.def.add(dest);
                    lastUsedTemp = dest;
                    Btemp = false;
                }
                String src = convertExprToOperand(move.src);
                if(src.equals(FP.toString())){
                    src = "s0";
                }
                if(Btemp && !src.equals("s0")){
                    useable.use.add(src);
                    Btemp = false;
                }
                
                CommandType.Move move2 = new CommandType.Move("mv", dest, src); 
                asmUkazi.add(move2);
                defUseVariable.put(move2, useable);
            }
        }
        else if (move.dst instanceof IMC.MEM1 || move.dst instanceof IMC.MEM8) {
            handleStoreInstruction(move);
        }
    }

    /** Modified version that passes arguments on stack and reads result from stack
    * @param call call instruction
    * @param destTemp destination temporary if result is needed
    */
    private void handleCallInstruction(IMC.CALL call, IMC.TEMP destTemp) {
        // Push arguments onto stack (in reverse order for some calling conventions)
        // RISC-V typically pushes arguments in reverse order (right-to-left)
        int stackOffset = 0;
        
        // First calculate total space needed for arguments (each takes 8 bytes)
        int argSpace = call.args.size() * 8;
        
        // Allocate space on stack
        if (argSpace > 0) {
            CommandType.Operation adjustStack = new CommandType.Operation("addi", "sp", "sp", "-" + argSpace);
            asmUkazi.add(adjustStack);
        }

        
        // Store arguments on stack
        for (int i = 0; i < call.args.size(); i++) {
            String arg = convertExprToOperand(call.args.get(i));
            CommandType.Useable useable = new CommandType.Useable();
            
            if(arg.equals(FP.toString())){
                arg = "s0";
            }
            if (Btemp && !arg.equals("s0")) {
                useable.use.add(arg);
                Btemp = false;
            }

            
            // Store argument at sp + offset (each argument takes 8 bytes)
            CommandType.Operation storeArg = new CommandType.Operation(
                "sd", 
                arg, 
                stackOffset + "(sp)"
                // stackOffset + "(s0)"
            );
            asmUkazi.add(storeArg);
            defUseVariable.put(storeArg, useable);
            
            stackOffset += 8;
            // odmik = stackOffset;
        }
        
        // Call function
        CommandType.Useable useable = new CommandType.Useable();
        String cilj = convertExprToOperand(call.addr);
        CommandType.Operation operation = new CommandType.Operation("jal", "ra", cilj, null); 
        if (Btemp) {
            useable.use.add(cilj);
            Btemp = false;
        }
        asmUkazi.add(operation);
        defUseVariable.put(operation, useable);
        conditions.put(operation, "# (uncond. jump)");
        
        // // Deallocate argument space // PROVERI TO MISLIM DA IMA SMISLA
        // if (argSpace > 0) {
        //     CommandType.Operation restoreStack = new CommandType.Operation("addi", "sp", "sp", "" + argSpace);
        //     asmUkazi.add(restoreStack);
        // }
        
        // Save return value if needed (read from stack at offset 8 from sp)
        if (destTemp != null) {
            CommandType.Useable useable2 = new CommandType.Useable();
            String cilj2 = convertExprToOperand(destTemp);
            

            if(call.offs.get(0) == 1){
                // Load return value from stack (assuming it was stored at sp+8)
                CommandType.Operation loadResult = new CommandType.Operation(
                    "lb", 
                    cilj2, 
                    // "0(sp)" // PREVERI
                    "0(s0)"
                );
                
                if (Btemp) {
                    useable2.def.add(cilj2);
                    lastUsedTemp = cilj2;
                    Btemp = false;
                }
                asmUkazi.add(loadResult);
                defUseVariable.put(loadResult, useable2);

                CommandType.Operation loadResult2 = new CommandType.Operation("addi", "sp", "sp", "8");
                asmUkazi.add(loadResult2);

            }
            else{

                // Load return value from stack (assuming it was stored at sp+8)
                CommandType.Operation loadResult = new CommandType.Operation(
                    "ld", 
                    cilj2, 
                    // "8(sp)"
                    "8(s0)"
                );
                
                if (Btemp) {
                    useable2.def.add(cilj2);
                    lastUsedTemp = cilj2;
                    Btemp = false;
                }
                asmUkazi.add(loadResult);
                defUseVariable.put(loadResult, useable2);

                CommandType.Operation loadResult2 = new CommandType.Operation("addi", "sp", "sp", String.valueOf(argSpace));
                asmUkazi.add(loadResult2);
            }

            
            
        }
    }

    /**TO DO COMMENT
    * @param binop binop
    * @param destTemp destTemp
    */
    private void handleBinopInstruction(IMC.BINOP binop, IMC.TEMP destTemp) {
        CommandType.Useable useable = new CommandType.Useable();
        CommandType.Useable useable2 = new CommandType.Useable();

        String dest = convertExprToOperand(destTemp);
        if(dest.equals(FP.toString())){
            dest = "s0";
        }
        if(Btemp && !dest.equals("s0")){
            useable.def.add(dest);
            useable2.def.add(dest);
            lastUsedTemp = dest;
            Btemp = false;
        }
        String src1 = convertExprToOperand(binop.fstExpr);
        if(src1.equals(FP.toString())){
            src1 = "s0";
        }
        if(Btemp && !src1.equals("s0")){
            useable.use.add(src1);
            useable2.use.add(src1);
            Btemp = false;
        }
        String src2 = convertExprToOperand(binop.sndExpr);
        if(src2.equals(FP.toString())){
            src2 = "s0";
        }
        if(Btemp && !src2.equals("s0")){
            useable2.use.add(src2);
            Btemp = false;
        }
        
        String riscvOp = convertBinOpToRiscV(binop.oper);
        
        if (binop.oper == IMC.BINOP.Oper.ADD && binop.sndExpr instanceof IMC.CONST) {
            IMC.CONST const1 = (IMC.CONST) binop.sndExpr;
            if(const1.value == 0){
                CommandType.Move move = new CommandType.Move("addi", dest, src1, src2, "tip2"); 
                asmUkazi.add(move);
                defUseVariable.put(move, useable2);
            }
            else{
                CommandType.Operation operation = new CommandType.Operation("addi", dest, src1, src2);
                asmUkazi.add(operation);
                defUseVariable.put(operation, useable2);
            }
        }
        // Poseben primer za SUB s konstanto (negativna vrednost)
        else if (binop.oper == IMC.BINOP.Oper.SUB && binop.sndExpr instanceof IMC.CONST) {
            long constValue = ((IMC.CONST)binop.sndExpr).value;
            CommandType.Operation operation = new CommandType.Operation("addi", dest, src1, String.valueOf(-constValue)); 
            asmUkazi.add(operation);
            defUseVariable.put(operation, useable);
        }
        // MUL da se kreira kao MOVE ukaz ako se registar mnozi sa 1
        else if (binop.oper == IMC.BINOP.Oper.MUL && binop.sndExpr instanceof IMC.CONST) {
            IMC.CONST const1 = (IMC.CONST) binop.sndExpr;
            if(const1.value == 1){
                CommandType.Move move = new CommandType.Move("mul", dest, src1, src2, "tip2"); 
                asmUkazi.add(move);
                defUseVariable.put(move, useable2);
            }
            else{
                CommandType.Operation operation = new CommandType.Operation("mul", dest, src1, src2); 
                asmUkazi.add(operation);
                defUseVariable.put(operation, useable2);
            }
        }
        // za operacijo AND in konstanto
        else if (binop.oper == IMC.BINOP.Oper.AND && binop.sndExpr instanceof IMC.CONST) {
            long constValue = ((IMC.CONST)binop.sndExpr).value;
            CommandType.Operation operation = new CommandType.Operation("andi", dest, src1, String.valueOf(constValue)); 
            asmUkazi.add(operation);
            defUseVariable.put(operation, useable);
        }
        // za operacijo OR in konstanto
        else if (binop.oper == IMC.BINOP.Oper.OR && binop.sndExpr instanceof IMC.CONST) {
            long constValue = ((IMC.CONST)binop.sndExpr).value;
            CommandType.Operation operation = new CommandType.Operation("ori", dest, src1, String.valueOf(constValue));
            asmUkazi.add(operation);
            defUseVariable.put(operation, useable);
        }
        // za operacijo OR in konstanto
        else if (binop.oper == IMC.BINOP.Oper.LTH && binop.sndExpr instanceof IMC.CONST) {
            long constValue = ((IMC.CONST)binop.sndExpr).value;
            CommandType.Operation operation = new CommandType.Operation("slti", dest, src1, String.valueOf(constValue));
            asmUkazi.add(operation);
            defUseVariable.put(operation, useable);
        }
        else{
            if(riscvOp.equals("sgt")){
                CommandType.Operation operation = new CommandType.Operation("slt", dest, src2, src1);
                asmUkazi.add(operation);
                defUseVariable.put(operation, useable2);
            }
            else {
                CommandType.Operation operation = new CommandType.Operation(riscvOp, dest, src1, src2);
                asmUkazi.add(operation);
                defUseVariable.put(operation, useable2);
            }
        }
    }

    /**TO DO COMMENT
    * @param cjump cjump
    */
    private void handleCjumpInstruction(IMC.CJUMP cjump) {
        CommandType.Useable useable = new CommandType.Useable();
        CommandType.Useable useable2 = new CommandType.Useable();
        String cond = convertExprToOperand(cjump.cond);
        if(Btemp){
            useable.use.add(cond);
            Btemp = false;
        }
        String trueLabel = convertExprToOperand(cjump.posAddr);
        if(Btemp){
            useable.use.add(trueLabel);
            Btemp = false;
        }
        String falseLabel = convertExprToOperand(cjump.negAddr);
        if(Btemp){
            useable2.use.add(falseLabel);
            Btemp = false;
        }
        
        // For simplicity, assuming condition is boolean (0/1)
        CommandType.Operation operation = new CommandType.Operation("bne", cond, "zero", trueLabel); 
        asmUkazi.add(operation);
        defUseVariable.put(operation, useable);
        conditions.put(operation, "# T -> " + trueLabel + " F -> " + falseLabel + " ");

        
        CommandType.Operation operation2 = new CommandType.Operation("jal", "zero", falseLabel, null);
        asmUkazi.add(operation2);
        defUseVariable.put(operation2, useable2);
        conditions.put(operation2, "# (uncond. jump)");
    }

    /**TO DO COMMENT
    * @param move move
    */
    private void handleStoreInstruction(IMC.MOVE move) {
        CommandType.Useable useable = new CommandType.Useable();
        String value = convertExprToOperand(move.src);
        if(value.equals(FP.toString())){
            value = "s0";
        }
        if(Btemp && !value.equals("s0")){
            useable.use.add(value);
            Btemp = false;
        }
        String addr = null;
        if(move.dst instanceof IMC.MEM1){
            addr = convertExprToOperand(((IMC.MEM1)move.dst).addr);
            if(addr.equals(FP.toString())){
                addr = "s0";
            }
            if(Btemp && !addr.equals("s0")){
                useable.use.add(addr);
                Btemp = false;
            }
        }
        else{
            addr = convertExprToOperand(((IMC.MEM8)move.dst).addr);
            if(addr.equals(FP.toString())){
                addr = "s0";
            }
            if(Btemp && !addr.equals("s0")){
                useable.use.add(addr);
                Btemp = false;
            }
        }
        String offset = "0";
        
        String storeOp = (move.dst instanceof IMC.MEM8) ? "sd" : "sw";
        CommandType.Operation operation = new CommandType.Operation(storeOp, value, offset + "(" + addr + ")", null, addr); 
        asmUkazi.add(operation);
        defUseVariable.put(operation, useable);
    }

    /**TO DO COMMENT
    * @param expr expr
    * @return string 
    */
    private String convertExprToOperand(IMC.Expr expr) {
        if (expr instanceof IMC.TEMP) {
            Btemp = true;
            return ((IMC.TEMP)expr).temp.toString(); // Uses TEMP.toString() which returns "T0", "T1", etc.
        }
        else if (expr instanceof IMC.CONST) {
            return String.valueOf(((IMC.CONST)expr).value);
        }
        else if (expr instanceof IMC.NAME) {
            return ((IMC.NAME)expr).label.name;
        }
        else if (expr instanceof IMC.MEM1 || expr instanceof IMC.MEM8) {
            // Shranimo trenutni tempCounter
            long currentTemp = tempCounter;
            String temp = "T" + currentTemp;
            Btemp = true;
            // Samo enkrat povečamo števec
            tempCounter++;
            // Generiramo load ukaz
            convertExprToRiscV(expr);
            Btemp = true;
            return temp;
        }
        else if (expr instanceof IMC.UNOP /*|| expr instanceof IMC.BINOP || 
             expr instanceof IMC.CALL || expr instanceof IMC.SEXPR*/) {
            long currentTemp = tempCounter;
            Btemp = true;
            String temp = "T" + currentTemp;
            tempCounter++;
            convertExprToRiscV(expr);
            Btemp = true;
            return temp;
        }
        throw new Report.Error("Unsupported expression type: " + expr.getClass().getSimpleName());
    }

    /**TO DO COMMENT
    * @param expr expr
    */
    private void convertExprToRiscV(IMC.Expr expr) {
        CommandType.Useable useable = new CommandType.Useable();
        if (expr instanceof IMC.BINOP) {
            IMC.BINOP binop = (IMC.BINOP)expr;
            handleBinopInstruction(binop, new IMC.TEMP(new MEM.Temp()));
        }
        else if (expr instanceof IMC.UNOP) {
            IMC.UNOP unop = (IMC.UNOP)expr;
            String op = (unop.oper == IMC.UNOP.Oper.NEG) ? "neg" : "not";
            String src = convertExprToOperand(unop.subExpr);
            if(Btemp){
                useable.use.add(src);
                Btemp = false;
            }
            String temp = "T" + (tempCounter-1);
            useable.def.add(temp);
            lastUsedTemp = temp;
            if(temp.equals(FP.toString())){
                temp = "s0";
            }
            CommandType.Operation operation = new CommandType.Operation(op, temp, src, null); 
            asmUkazi.add(operation);
            defUseVariable.put(operation, useable);
        }
        else if (expr instanceof IMC.MEM1 || expr instanceof IMC.MEM8) {
            String addr = null;
            if(expr instanceof IMC.MEM1){
                addr = convertExprToOperand(((IMC.MEM1)expr).addr);
                if(Btemp){
                    useable.use.add(addr);
                    Btemp = false;
                }
            }
            else{
                addr = convertExprToOperand(((IMC.MEM8)expr).addr);
                if(Btemp){
                    useable.use.add(addr);
                    Btemp = false;
                }
            }
            String temp = "T" + (tempCounter-1);
            useable.def.add(temp);
            lastUsedTemp = temp;
            String loadOp = (expr instanceof IMC.MEM8) ? "ld" : "lw";
            if(temp.equals(FP.toString())){
                temp = "s0";
            }
            CommandType.Operation operation = new CommandType.Operation(loadOp, temp, "0(" + addr + ")", null, addr); 
            asmUkazi.add(operation);
            defUseVariable.put(operation, useable);
        }
        else if (expr instanceof IMC.CALL) {
            handleCallInstruction((IMC.CALL)expr, new IMC.TEMP(new MEM.Temp()));
        }
    }

    /**TO DO COMMENT
    * @param oper oper
    * @return string 
    */
    private String convertBinOpToRiscV(IMC.BINOP.Oper oper) {
        switch (oper) {
            case ADD: return "add";
            case SUB: return "sub";
            case MUL: return "mul";
            case DIV: return "div";
            case MOD: return "rem";
            case AND: return "and";
            case OR:  return "or";
            case LTH: return "slt";
            case LEQ: return "sle";
            case GTH: return "sgt";
            case GEQ: return "sge";
            case EQU: return "seq";
            case NEQ: return "sne";
            default: throw new Report.Error("Unknown binary operator");
        }
    }

}