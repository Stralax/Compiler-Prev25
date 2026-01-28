package compiler.phase.asmgen;

import java.util.*;

import compiler.common.logger.*;
import compiler.common.report.*;
import compiler.phase.memory.*;

/** 
 * Represents different types of commands (labels, moves, operations) 
 * for RISC-V assembly code generation.
 */
public class CommandType {

    /**TO DO COMMENT*/
    public CommandType(){

    }

    /** Base class for all command types. */
    public static abstract class Command {
        
        /** Default constructor. */
        public Command() {}
        
        /** Converts the command to its string representation. */
        @Override
        public abstract String toString();
    }

    /**TO DO COMMENT*/
    public static class Decorator extends Command {

        /** The name. */
        public final String name;

        /** Creates a new Decorator with the given name. 
        * @param name name 
        */
        public Decorator(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }

    }

    /** Represents a label in the assembly code. */
    public static class Label extends Command {
        
        /** The name of the label. */
        public final String name;
        
        /** Creates a new label with the given name. 
        * @param name name 
        */
        public Label(String name) {
            this.name = name;
        }
        
        /** Returns the string representation of the label (e.g., "LABEL:"). */
        @Override
        public String toString() {
            return name + ":";
        }
    }

    /** Base class for operational commands (move, arithmetic/logic operations, etc.). */
    public static abstract class Oper extends Command {
        
        /** Default constructor. */
        public Oper() {}
    }

    /** Represents a move operation (e.g., moving data between registers/temporaries). */
    public static class Move extends Oper {
        
        /** The name of the MOVE. */
        public String name;

        /** Source operand. */
        public String src;
        
        /** Destination operand. */
        public String dest;

        /** The second source operand (if applicable). */
        public String tip2;

        /** The const operand (if applicable). */
        public String const1;
        
        /** Creates a new move operation. 2 variable dest in src
        * @param name op
        * @param dest dest
        * @param src src
        */
        public Move(String name, String dest, String src) {
            this.name = name;
            this.dest = dest;
            this.src = src;
            this.const1 = null;
            this.tip2 = null;
        }
        
        /** Creates a new move operation. 
        * @param name op
        * @param dest dest
        * @param src src
        * @param const1 src1
        * @param tip2 src2
        */
        public Move(String name, String dest, String src, String const1, String tip2) {
            this.name = name;
            this.dest = dest;
            this.src = src;
            this.const1 = const1;
            this.tip2 = tip2;
        }

        /** Returns the string representation of the move (e.g., "MOVE dest, src"). */
        @Override
        public String toString() {
            if(tip2 == null){
                return name + " " + dest + ", " + src;
            }
            else{
                return name + " " + dest + ", " + src + ", " + const1;
            }
        }
    }

    /** Represents an arithmetic/logical operation (e.g., ADD, SUB, etc.). */
    public static class Operation extends Oper {
        
        /** The operation type (e.g., "ADD", "SUB"). */
        public String op;
        
        /** The destination operand. */
        public String dest;
        
        /** The first source operand. */
        public String src1;
        
        /** The second source operand (if applicable). */
        public String src2;

        /**Za moznosti razlikovanja ld ili sd kje imammo 0(T1) */
        public String tip;
        
        /** Creates a new operation with two operands (e.g., ADD, SUB).
        * @param op op
        * @param dest dest
        * @param src1 src1
        * @param src2 src2
        */
        public Operation(String op, String dest, String src1, String src2) {
            this.op = op;
            this.dest = dest;
            this.src1 = src1;
            this.src2 = src2;
            this.tip = null;
        }
        
        /** Creates a new operation with one operand (e.g., NEG).
        * @param op op
        * @param dest dest
        * @param src1 src1
        */
        public Operation(String op, String dest, String src1) {
            this(op, dest, src1, null);
        }
         
        /** Creates a new operation with two operands (e.g., ADD, SUB).
        * @param op op
        * @param dest dest
        * @param src1 src1
        * @param src2 src2
        * @param tip tip
        */
        public Operation(String op, String dest, String src1, String src2, String tip) {
            this.op = op;
            this.dest = dest;
            this.src1 = src1;
            this.src2 = src2;
            this.tip = tip;    // Uzme vrednost drugog T oz. tog u oklepajima pomoc za get metodu pri coloringu
        }

        /** Returns the string representation of the operation (e.g., "ADD dest, src1, src2"). */
        @Override
        public String toString() {
            if (src2 != null) {
                return op + " " + dest + ", " + src1 + ", " + src2;
            } else {
                if(tip == null){
                    return op + " " + dest + ", " + src1;
                }
                else{
                    return op + " " + dest + ", 0(" + tip + ")";
                }
            }
        }
    }

    /** Represents a data directive in the .data section (e.g., .word, .byte, .asciz). */
    public static class DataDirective extends Command {
        
        /**TO DO COMMENT*/
        private final String label;  // Ime spremenljivke
        
        /**TO DO COMMENT*/
        private final String directive; // Tip (npr. ".word", ".asciz")
        
        /**TO DO COMMENT*/
        private final String value;  // Vrednost (npr. "42")

        /**TO DO COMMENT
        * @param label label
        * @param directive directive
        * @param value value
        */
        public DataDirective(String label, String directive, String value) {
            this.label = label;
            this.directive = directive;
            this.value = value;
        }

        public DataDirective(String directive, String value) {
            this.label = null;
            this.directive = directive;
            this.value = value;
        }

        @Override
        public String toString() {
            if(label != null){
                return label + ": " + directive + " " + value;
            }
            return "      " + directive + " " + value;
        }
    }

    /**TO DO COMMENT*/
    public static class Useable {

        /**TO DO COMMENT*/
        public ArrayList<String> def = new ArrayList<>();

        /**TO DO COMMENT*/
        public ArrayList<String> use = new ArrayList<>();

        /**TO DO COMMENT*/
        public Useable(){

        }

        @Override
        public String toString() {
            String ispis = "";
            int n = this.def.size();
            int m = this.use.size();
            int i = 1;
            if(n > 0){
                ispis += "DEF: ";
                for(String var : def){
                    ispis += var ;
                    if(i != n){
                        ispis += ", ";
                    }
                    else{
                        ispis += " ";    
                    }
                    i++;
                }
            }
            i = 1;
            if(m > 0){
                ispis += "USE: ";
                for(String var : use){
                    ispis += var;
                    if(i != m){
                        ispis += ", ";
                    }
                    else{
                        ispis += " ";    
                    }
                    i++;
                }
            }
            return ispis;
        }
    }

        /**TO DO COMMENT*/
    public static class LiveanType {

        /**TO DO COMMENT*/
        public ArrayList<String> in = new ArrayList<>();

        /**TO DO COMMENT*/
        public ArrayList<String> out = new ArrayList<>();

        /**TO DO COMMENT*/
        public LiveanType(){

        }

        @Override
        public String toString() {
            String ispis = "";
            int n = this.in.size();
            int m = this.out.size();
            int i = 1;
            if(n > 0){
                ispis += "in: ";
                for(String var : in){
                    ispis += var ;
                    if(i != n){
                        ispis += ", ";
                    }
                    else{
                        ispis += " ";    
                    }
                    i++;
                }
            }
            i = 1;
            if(m > 0){
                ispis += "out: ";
                for(String var : out){
                    ispis += var;
                    if(i != m){
                        ispis += ", ";
                    }
                    else{
                        ispis += " ";    
                    }
                    i++;
                }
            }
            return ispis;
        }
    }
}