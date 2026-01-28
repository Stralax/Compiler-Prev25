package compiler.phase.compiler_phase;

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
public class CompilerPhase extends Phase{

    /**TO DO COMMENT*/
    public CompilerPhase() {
        super("compiler");
    }

    public static boolean jeInt(String s) {
        try {
            Integer.parseInt(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }


    public static boolean jeLabel(String s) {
        return s != null && !s.isEmpty() && s.charAt(0) == '_';
    }

    public static boolean jeLabelString(String s) {
        return s != null && !s.isEmpty() && (s.charAt(0) == 'L' || s.charAt(0) == '_') ;
    }


    public ArrayList<CommandType.Command>  preurediKodo(ArrayList<CommandType.Command>  ukazi){
        ArrayList<CommandType.Command> result = new ArrayList<>();
        for(CommandType.Command cmd : ukazi){

            if(cmd instanceof CommandType.Move){
                CommandType.Move move = (CommandType.Move) cmd;
                if(move.name.equals("mv")){
                    if(jeInt(move.src)){
                        CommandType.Operation krajnji = new CommandType.Operation("addi", move.dest, "zero", move.src);
                        result.add(krajnji);
                    }
                    else{
                        result.add(cmd);    
                    }
                }
                else{
                    result.add(cmd); 
                }
            }
            else if(cmd instanceof CommandType.Operation){
                CommandType.Operation operation = (CommandType.Operation) cmd;
                if(operation.op.equals("mul")){
                    if(jeInt(operation.src1)){
                        CommandType.Operation vmesni = new CommandType.Operation("addi", "t0", "zero", operation.src1);
                        CommandType.Operation krajnji = new CommandType.Operation("mul", operation.dest, "t0", operation.src2);
                        result.add(vmesni);
                        result.add(krajnji);
                    }
                    else if(jeInt(operation.src2)){
                        CommandType.Operation vmesni = new CommandType.Operation("addi", "t0", "zero", operation.src2);
                        CommandType.Operation krajnji = new CommandType.Operation("mul", operation.dest, operation.src1, "t0");
                        result.add(vmesni);
                        result.add(krajnji);
                    }
                }
                else if(operation.op.equals("sle")){
                    CommandType.Operation prvi = new CommandType.Operation("addi", "t0", "zero", operation.src2);
                    CommandType.Operation drugi = new CommandType.Operation("slt", operation.dest, "t0", operation.src1);
                    CommandType.Operation treci = new CommandType.Operation("xori", operation.dest, operation.dest, "1");
                    result.add(prvi);
                    result.add(drugi);
                    result.add(treci);
                }
                else if(operation.op.equals("seq")){
                    CommandType.Operation prvi = new CommandType.Operation("sub", operation.dest, operation.src1, operation.src2);
                    CommandType.Operation drugi = new CommandType.Operation("addi", "t0", "zero", "1");
                    CommandType.Operation treci = new CommandType.Operation("sltu", operation.dest, operation.dest, "t0");
                    result.add(prvi);
                    result.add(drugi);
                    result.add(treci);
                }
                else if(operation.op.equals("sd")){
                    if(jeInt(operation.dest) && jeLabel(operation.tip)){ // PREVERI
                        CommandType.Operation vmesni = new CommandType.Operation("addi", "t0", "zero", operation.dest);
                        CommandType.Operation vmesni2 = new CommandType.Operation("la", "t1", operation.tip);
                        CommandType.Operation krajnji = new CommandType.Operation("sd", "t0", "0(t1)", operation.src2, "t1");
                        result.add(vmesni);
                        result.add(vmesni2);
                        result.add(krajnji);
                    }
                    else if(jeInt(operation.dest)){
                        CommandType.Operation vmesni = new CommandType.Operation("addi", "t0", "zero", operation.dest);
                        CommandType.Operation krajnji = new CommandType.Operation("sd", "t0", operation.src1, operation.src2, operation.tip);
                        result.add(vmesni);
                        result.add(krajnji);
                    }
                    else if(jeLabel(operation.tip)){    // PREVERI
                        CommandType.Operation vmesni = new CommandType.Operation("la", "t0", operation.tip);
                        CommandType.Operation krajnji = new CommandType.Operation("sd", "t0", operation.src1, operation.src2, "t0");
                        result.add(vmesni);
                        result.add(krajnji);
                    }
                    else if(jeLabelString(operation.dest)){    // PREVERI
                        CommandType.Operation vmesni = new CommandType.Operation("la", "t0", operation.dest);
                        CommandType.Operation krajnji = new CommandType.Operation("sd", "t0", operation.src1, operation.src2, null);
                        result.add(vmesni);
                        result.add(krajnji);
                    }
                    else {
                        result.add(cmd);
                    }
                }
                else if(operation.op.equals("sw")){
                    if(jeInt(operation.dest) && jeLabel(operation.tip)){ // PREVERI
                        CommandType.Operation vmesni = new CommandType.Operation("addi", "t0", "zero", operation.dest);
                        CommandType.Operation vmesni2 = new CommandType.Operation("la", "t1", operation.tip);
                        CommandType.Operation krajnji = new CommandType.Operation("sw", "t0", "0(t1)", operation.src2, "t1");
                        result.add(vmesni);
                        result.add(vmesni2);
                        result.add(krajnji);
                    }
                    else if(jeInt(operation.dest)){
                        CommandType.Operation vmesni = new CommandType.Operation("addi", "t0", "zero", operation.dest);
                        CommandType.Operation krajnji = new CommandType.Operation("sw", "t0", operation.src1, operation.src2, operation.tip);
                        result.add(vmesni);
                        result.add(krajnji);
                    }
                    else if(jeLabel(operation.tip)){    // PREVERI
                        CommandType.Operation vmesni = new CommandType.Operation("la", "t0", operation.tip);
                        CommandType.Operation krajnji = new CommandType.Operation("sw", operation.dest, "0(t0)", operation.src2, "t0");
                        result.add(vmesni);
                        result.add(krajnji);
                    }
                    else {
                        result.add(cmd);
                    }
                }
                else if(operation.op.equals("ld")){
                    if(jeLabel(operation.tip)){
                        CommandType.Operation vmesni = new CommandType.Operation("la", "t0", operation.tip);
                        CommandType.Operation krajnji = new CommandType.Operation("ld", operation.dest, "0(t0)", operation.src2, "t0");
                        result.add(vmesni);
                        result.add(krajnji);
                    }
                    else{
                        result.add(cmd);
                    }
                
                }
                else if(operation.op.equals("addi")){
                    if(operation.src1.equals("s0") && Integer.parseInt(operation.src2)<0){

                    }
                    else{
                        result.add(cmd);    
                    }
                }
                else{
                    result.add(cmd);
                }
            }
            else{
                result.add(cmd);
            }
        }
        return result;
    }

    public ArrayList<CommandType.Command> dodajPrologEpilog(ArrayList<CommandType.Command> ukazi){
        ArrayList<CommandType.Command> result = new ArrayList<>();

        for(CommandType.Command cmd : ukazi){
            if(cmd instanceof CommandType.Label){
                CommandType.Label lab = (CommandType.Label) cmd;
                if(ImcGenerator.prologue.contains(lab.name)){
                    result.add(cmd); // Label za zacetek
                    CommandType.Operation fp  = new CommandType.Operation("add", "s0", "zero", "sp");    // add s0, zero, sp 
                    CommandType.Operation prvi  = new CommandType.Operation("addi", "sp", "sp", "-56");
                    CommandType.Operation prvi2 = new CommandType.Operation("sd", "ra", "0(sp)", null, null);
                    CommandType.Operation prvi3 = new CommandType.Operation("sd", "x3", "8(sp)", null, null);
                    CommandType.Operation prvi4 = new CommandType.Operation("sd", "x4", "16(sp)", null, null);
                    CommandType.Operation prvi5 = new CommandType.Operation("sd", "x5", "24(sp)", null, null);
                    CommandType.Operation prvi6 = new CommandType.Operation("sd", "x6", "32(sp)", null, null);
                    CommandType.Operation prvi7 = new CommandType.Operation("sd", "x7", "40(sp)", null, null);
                    CommandType.Operation prvi8 = new CommandType.Operation("sd", "x8", "48(sp)", null, null);

                    result.add(fp);
                    result.add(prvi);
                    result.add(prvi2);
                    result.add(prvi3);
                    result.add(prvi4);
                    result.add(prvi5);
                    result.add(prvi6);
                    result.add(prvi7);
                    result.add(prvi8);

                }
                else if(ImcGenerator.epilogue.contains(lab.name)){
                    result.add(cmd);
                    CommandType.Operation prvi2 = new CommandType.Operation("ld", "ra", "0(sp)", null, null);
                    CommandType.Operation prvi3 = new CommandType.Operation("ld", "x3", "8(sp)", null, null);
                    CommandType.Operation prvi4 = new CommandType.Operation("ld", "x4", "16(sp)", null, null);
                    CommandType.Operation prvi5 = new CommandType.Operation("ld", "x5", "24(sp)", null, null);
                    CommandType.Operation prvi6 = new CommandType.Operation("ld", "x6", "32(sp)", null, null);
                    CommandType.Operation prvi7 = new CommandType.Operation("ld", "x7", "40(sp)", null, null);
                    CommandType.Operation prvi8 = new CommandType.Operation("ld", "x8", "48(sp)", null, null);
                    CommandType.Operation prvi  = new CommandType.Operation("addi", "sp", "sp", "56");
                    // CommandType.Decorator pomoc = new CommandType.Decorator("ret"); // MISLIM DA MI TO NE TREBA
                    
                    result.add(prvi2);
                    result.add(prvi3);
                    result.add(prvi4);
                    result.add(prvi5);
                    result.add(prvi6);
                    result.add(prvi7);
                    result.add(prvi8);
                    result.add(prvi);
                    // result.add(pomoc);

                }
                else{
                    result.add(cmd);    
                }
            }
            else{
                result.add(cmd);
            }
        }
        return result;
    }

}