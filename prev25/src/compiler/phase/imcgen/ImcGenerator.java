package compiler.phase.imcgen;

import java.util.Vector;
import compiler.phase.abstr.*;
import compiler.phase.memory.*;
import java.util.*;
import compiler.phase.seman.*;
import compiler.common.report.*;

/**
 * Intermediate code generator.
 * 
 * @author bostjan.slivnik@fri.uni-lj.si
 */
public class ImcGenerator implements AST.FullVisitor<IMC.Instr, Object> {

    /** Constructs a new intermediate code generator. */
    public ImcGenerator() {

    }
    
    /**TO DO COMMENT */
    private final SizeEvaluator sizeEvaluator = new SizeEvaluator();

    /**TO DO COMMENT */
    public MEM.Temp FP = null; //new MEM.Temp();     // TO BO DOBILO VREDNOST KADA BUDES DEFINISAO FUNKCIJU    

    /**TO DO COMMENT */
    public MEM.Temp RV = null; //new MEM.Temp();    // TO BO DOBILO VREDNOST KADA BUDES DEFINISAO FUNKCIJU

    /**TO DO COMMENT */
    public MEM.Label entry = null;

    /**TO DO COMMENT */
    public MEM.Label exit = null;

    /**TO DO COMMENT */
    public static List<AST.ParDefn> parDefns = new ArrayList<>();

    /**TO DO COMMENT */
    public static HashMap<String, Vector<IMC.Stmt>> line = new HashMap<>();
   
    /**TO DO COMMENT */
    private long sizeExprSize = 8;

    /**TO DO COMMENT */
    private long funDepth = 0;

    /**TO DO COMMENT */
    private boolean call = false;

    /**TO DO COMMENT */
    private long currentDepth = 0;

    /**TO DO COMMENT */
    private long globinaFunckije = -1;

    /**TO DO COMMENT */
    public static ArrayList<String> prologue = new ArrayList<>(); // ZA EPILOG ZA FUNCKISKE KLICE ZA ZADNJU FAZU
    
    /**TO DO COMMENT */
    public static ArrayList<String> epilogue = new ArrayList<>(); // ZA PROLOG ZA FUNCKISKE KLICE ZA ZADNJU FAZU

    /**TO DO COMMENT 
    * @param ime ime 
    * @return Defn
    */
    public static AST.Defn find(String ime){
        for(AST.VarDefn defn : MemEvaluator.varDefns){
            if(defn.name.equals(ime)){
                return defn;
            }
        }
        for(AST.ParDefn defn : parDefns){
            if(defn.name.equals(ime)){
                return defn;
            }
        }
        //System.out.println("ALO");
        return null;
    }

    /**TO DO COMMENT */
    public void print(){
        for(AST.VarDefn defn : MemEvaluator.varDefns){
            
            System.out.println(defn.name);
            
        }
    }
    

    @Override
    public IMC.Instr visit(AST.Nodes<? extends AST.Node> nodes, Object visArg) {
        for (final AST.Node node : nodes) {
            if ((node != null) || (!compiler.Compiler.devMode())) {
                node.accept(this, visArg);
            }
        }
        return null;
    }

    // ----- Definitions -----

    @Override
    public IMC.Instr visit(AST.TypDefn typDefn, Object visArg) {
        if ((typDefn.type != null) || (!compiler.Compiler.devMode())) {
            typDefn.type.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.VarDefn varDefn, Object visArg) {
        if ((varDefn.type != null) || (!compiler.Compiler.devMode())) {
            varDefn.type.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.DefFunDefn defFunDefn, Object visArg) {

        MEM.Frame frame = Memory.frames.get(defFunDefn);

        MEM.Label oldEntry = entry;
        MEM.Label oldExit = exit;

        entry = new MEM.Label();
        exit = new MEM.Label();
        ImcGen.entryLabel.put(defFunDefn, entry);
        ImcGen.exitLabel.put(defFunDefn, exit);

        prologue.add(entry.name);
        epilogue.add(exit.name);

        MEM.Temp oldFP = FP;
        MEM.Temp oldRV = RV;

        FP = frame.FP;
        RV = frame.RV;

        long oldDepth = currentDepth; 
        currentDepth = frame.depth;

        globinaFunckije++;

        IMC.Expr exprPar = (IMC.Expr) defFunDefn.pars.accept(this, visArg);
        IMC.Expr exprTyp = (IMC.Expr) defFunDefn.type.accept(this, visArg);

        Vector<IMC.Stmt> stmts = new Vector<IMC.Stmt>();
        for(var st : defFunDefn.stmts){
            IMC.Stmt exprStmt = (IMC.Stmt) st.accept(this, visArg);
            stmts.add(exprStmt);
        }
        
        line.put(defFunDefn.name, stmts);
        //ImcGen.stmt.put(defFunDefn, new IMC.STMTS(stmts));

        globinaFunckije--;
        FP = oldFP;
        RV = oldRV;
        currentDepth = oldDepth;
        entry = oldEntry;
        exit = oldExit;

        return null;
    }

    @Override
    public IMC.Instr visit(AST.ExtFunDefn extFunDefn, Object visArg) {
        if ((extFunDefn.pars != null) || (!compiler.Compiler.devMode())) {
            extFunDefn.pars.accept(this, visArg);
        }
        if ((extFunDefn.type != null) || (!compiler.Compiler.devMode())) {
            extFunDefn.type.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.ParDefn parDefn, Object visArg) {
        parDefns.add(parDefn);
        if ((parDefn.type != null) || (!compiler.Compiler.devMode())) {
            parDefn.type.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.CompDefn compDefn, Object visArg) {
        if ((compDefn.type != null) || (!compiler.Compiler.devMode())) {
            //System.out.println("NAME (CompDefn): " + compDefn.name);
            compDefn.type.accept(this, visArg);
        }
        return null;
    }

    // ----- Statements -----

    @Override
    public IMC.Instr visit(AST.LetStmt letStmt, Object visArg) {
        if ((letStmt.defns != null) || (!compiler.Compiler.devMode())) {
            letStmt.defns.accept(this, visArg);
        }
        
        Vector<IMC.Stmt> stmts = new Vector<IMC.Stmt>();
        //letStmt.stmts.accept(this, visArg);
        for(AST.Stmt st : letStmt.stmts){
            IMC.Stmt expr2 = (IMC.Stmt) st.accept(this, visArg);
            stmts.add(expr2);
        }
        IMC.STMTS stm = new IMC.STMTS(stmts);
        ImcGen.stmt.put(letStmt, stm);
        return stm;
    }

    @Override
    public IMC.Instr visit(AST.AssignStmt assignStmt, Object visArg) {
        
        IMC.Instr expr11 = assignStmt.dstExpr.accept(this, visArg);
        IMC.Instr expr21 = assignStmt.srcExpr.accept(this, visArg);

        IMC.Expr expr1 = (IMC.Expr) expr11;
        IMC.Expr expr2 = (IMC.Expr) expr21;
        
        IMC.MOVE mov = new IMC.MOVE(expr1, expr2);
        ImcGen.stmt.put(assignStmt, mov);
        return mov;
    }

    @Override
    public IMC.Instr visit(AST.ExprStmt callStmt, Object visArg) {
        IMC.Expr expr1 = (IMC.Expr)  callStmt.expr.accept(this, visArg);
        IMC.ESTMT est = new IMC.ESTMT(expr1);
        ImcGen.stmt.put(callStmt, est);
        return est;
    }

    @Override
    public IMC.Instr visit(AST.IfThenStmt ifThenStmt, Object visArg) {

        Vector<IMC.Stmt> stmts = new Vector<IMC.Stmt>();

        IMC.Expr expr1 = (IMC.Expr) ifThenStmt.condExpr.accept(this, visArg);
        MEM.Label la1 = new MEM.Label();
        MEM.Label la2 = new MEM.Label();
        IMC.NAME name1 = new IMC.NAME(la1);
        IMC.NAME name2 = new IMC.NAME(la2);
        IMC.LABEL lab1 = new IMC.LABEL(la1);
        IMC.LABEL lab2 = new IMC.LABEL(la2);
        IMC.CJUMP cjump = new IMC.CJUMP(expr1, name1, name2);
        stmts.add(cjump);
        stmts.add(lab1);

        Vector<IMC.Stmt> stmts2 = new Vector<IMC.Stmt>();
        for(AST.Stmt st : ifThenStmt.thenStmt){
            IMC.Stmt expr2 = (IMC.Stmt) st.accept(this, visArg);
            stmts2.add(expr2);
        }
        
        stmts.add(new IMC.STMTS(stmts2));

        IMC.JUMP jump = new IMC.JUMP(name2);
        stmts.add(jump);
        stmts.add(lab2);
        IMC.STMTS stm = new IMC.STMTS(stmts);
        ImcGen.stmt.put(ifThenStmt, stm);
        return stm;
    }

    @Override
    public IMC.Instr visit(AST.IfThenElseStmt ifThenElseStmt, Object visArg) {

        Vector<IMC.Stmt> stmts = new Vector<IMC.Stmt>();

        MEM.Label la1 = new MEM.Label();
        MEM.Label la2 = new MEM.Label();
        MEM.Label la3 = new MEM.Label();
        IMC.NAME name1 = new IMC.NAME(la1);
        IMC.NAME name2 = new IMC.NAME(la2);
        IMC.NAME name3 = new IMC.NAME(la3);
        IMC.LABEL lab1 = new IMC.LABEL(la1);
        IMC.LABEL lab2 = new IMC.LABEL(la2);
        IMC.LABEL lab3 = new IMC.LABEL(la3);

        IMC.Expr expr1 = (IMC.Expr) ifThenElseStmt.condExpr.accept(this, visArg);
        // IMC.Stmt stmt1 = (IMC.Stmt) ifThenElseStmt.thenStmt.accept(this, visArg);
        // IMC.Stmt stmt2 = (IMC.Stmt) ifThenElseStmt.elseStmt.accept(this, visArg);

        IMC.CJUMP cjump = new IMC.CJUMP(expr1, name1, name2);
        stmts.add(cjump);
        stmts.add(lab1);

        Vector<IMC.Stmt> stmts2 = new Vector<IMC.Stmt>();
        for(AST.Stmt st : ifThenElseStmt.thenStmt){
            IMC.Stmt expr2 = (IMC.Stmt) st.accept(this, visArg);
            stmts2.add(expr2);
        }

        stmts.add(new IMC.STMTS(stmts2));
        stmts.add(new IMC.JUMP(name3));
        stmts.add(lab2);

        Vector<IMC.Stmt> stmts3 = new Vector<IMC.Stmt>();
        for(AST.Stmt st : ifThenElseStmt.elseStmt){
            IMC.Stmt expr2 = (IMC.Stmt) st.accept(this, visArg);
            stmts3.add(expr2);
        }
        stmts.add(new IMC.STMTS(stmts3));
        stmts.add(new IMC.JUMP(name3));
        stmts.add(lab3);

        IMC.STMTS st = new IMC.STMTS(stmts);
        ImcGen.stmt.put(ifThenElseStmt, st);
        return st;
    }

    @Override
    public IMC.Instr visit(AST.ReturnStmt returnStmt, Object visArg) {
        
        Vector<IMC.Stmt> stmts = new Vector<IMC.Stmt>();
        IMC.Expr expr1 = (IMC.Expr) returnStmt.retExpr.accept(this, visArg);
        IMC.TEMP temp = new IMC.TEMP(RV);
        IMC.MOVE mov = new IMC.MOVE(temp, expr1);
        IMC.JUMP jum = new IMC.JUMP(new IMC.NAME(exit));
        stmts.add(mov);
        stmts.add(jum);
        IMC.STMTS st = new IMC.STMTS(stmts);
        ImcGen.stmt.put(returnStmt, st);
        return st;
    }

    @Override
    public IMC.Instr visit(AST.WhileStmt whileStmt, Object visArg) {
        
        Vector<IMC.Stmt> stmts = new Vector<IMC.Stmt>();
        IMC.Expr expr1 = (IMC.Expr) whileStmt.condExpr.accept(this, visArg);
        
        MEM.Label la1 = new MEM.Label();
        MEM.Label la2 = new MEM.Label();
        MEM.Label la3 = new MEM.Label();
        IMC.NAME name1 = new IMC.NAME(la1);
        IMC.NAME name2 = new IMC.NAME(la2);
        IMC.NAME name3 = new IMC.NAME(la3);
        IMC.LABEL lab1 = new IMC.LABEL(la1);
        IMC.LABEL lab2 = new IMC.LABEL(la2);
        IMC.LABEL lab3 = new IMC.LABEL(la3);

        stmts.add(lab1);
        stmts.add(new IMC.CJUMP(expr1, name2, name3));    
        stmts.add(lab2);

        Vector<IMC.Stmt> stmts2 = new Vector<IMC.Stmt>();
        for(AST.Stmt st : whileStmt.stmts){
            IMC.Stmt expr2 = (IMC.Stmt) st.accept(this, visArg);
            stmts2.add(expr2);
        }

        stmts.add(new IMC.STMTS(stmts2));
        stmts.add(new IMC.JUMP(name1));
        stmts.add(lab3);
        
        IMC.STMTS st = new IMC.STMTS(stmts);
        ImcGen.stmt.put(whileStmt, st);
        return st;
    }

    // ----- Types -----

    @Override
    public IMC.Instr visit(AST.AtomType atomType, Object visArg) {
        return null;
    }

    @Override
    public IMC.Instr visit(AST.ArrType arrType, Object visArg) {
        if ((arrType.elemType != null) || (!compiler.Compiler.devMode())) {
            arrType.elemType.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.PtrType ptrType, Object visArg) {
        if ((ptrType.baseType != null) || (!compiler.Compiler.devMode())) {
            ptrType.baseType.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.StrType strType, Object visArg) {
        if ((strType.comps != null) || (!compiler.Compiler.devMode())) {
            strType.comps.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.UniType uniType, Object visArg) {
        if ((uniType.comps != null) || (!compiler.Compiler.devMode())) {
            uniType.comps.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.FunType funType, Object visArg) {
        if ((funType.parTypes != null) || (!compiler.Compiler.devMode())) {
            funType.parTypes.accept(this, visArg);
        }
        if ((funType.resType != null) || (!compiler.Compiler.devMode())) {
            funType.resType.accept(this, visArg);
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.NameType nameType, Object visArg) {
        
        
        AST.Defn def = null;
        // System.out.println(nameType.name);
        for(AST.TypDefn var : MemEvaluator.typeDefns){
            if(var.name.equals(nameType.name)){
                def = (AST.Defn) var; 
            }
        }

        //System.out.println(nameType.name);
        if(def != null){
            // System.out.println("ALO");
            TYP.Type semType = SemAn.isType.get(def);
            sizeExprSize = semType.accept(sizeEvaluator, null);
        }
        return null;
    }

    // ----- Expressions -----

    @Override
    public IMC.Instr visit(AST.ArrExpr arrExpr, Object visArg) {
        
        IMC.Expr expr = (IMC.Expr) arrExpr.arrExpr.accept(this, visArg);
        if(expr instanceof IMC.MEM8){
        
            IMC.MEM8 mem8 = (IMC.MEM8) expr;
            IMC.Expr expr2 = (IMC.Expr) arrExpr.idx.accept(this, visArg);   // index
            //if(expr2 instanceof IMC.CONST){
                //IMC.CONST const1 = (IMC.CONST) expr2;
                TYP.Type semType = SemAn.ofType.get(arrExpr);
                long size = semType.accept(sizeEvaluator, null);
                IMC.BINOP binMUL = new IMC.BINOP(IMC.BINOP.Oper.MUL, expr2, new IMC.CONST(size));

                IMC.BINOP binADD = new IMC.BINOP(IMC.BINOP.Oper.ADD, mem8.addr, binMUL);
                IMC.MEM8 mem = new IMC.MEM8(binADD);
                ImcGen.expr.put(arrExpr, mem);
                return mem;
            // }
            // else if(expr2 instanceof IMC.NameExpr){
            //     IMC.NameExpr name = (IMC.NameExpr) expr2;
            //     TYP.Type semType = SemAn.ofType.get(arrExpr);
            //     long size = semType.accept(sizeEvaluator, null);
            //     IMC.BINOP binMUL = new IMC.BINOP(IMC.BINOP.Oper.MUL, expr2, new IMC.CONST(size));
            // }
        }
        else{
            IMC.MEM8 mem1 = (IMC.MEM8) expr;
            IMC.Expr expr2 = (IMC.Expr) arrExpr.idx.accept(this, visArg);   // index
            //IMC.CONST const1 = (IMC.CONST) expr2;
            TYP.Type semType = SemAn.ofType.get(arrExpr);
            long size = semType.accept(sizeEvaluator, null);
            IMC.BINOP binMUL = new IMC.BINOP(IMC.BINOP.Oper.MUL, expr2, new IMC.CONST(size));

            IMC.BINOP binADD = new IMC.BINOP(IMC.BINOP.Oper.ADD, mem1.addr, binMUL);
            IMC.MEM8 mem = new IMC.MEM8(binADD);
            ImcGen.expr.put(arrExpr, mem);
            return mem;
        }   
    }

    @Override
    public IMC.Instr visit(AST.AtomExpr atomExpr, Object visArg) {

        if(atomExpr.type == AST.AtomExpr.Type.INT){
            IMC.CONST const1 = new IMC.CONST(Long.parseLong(atomExpr.value));
            ImcGen.expr.put((AST.Expr) atomExpr, const1);
            return const1;
        }
        else if(atomExpr.type == AST.AtomExpr.Type.CHAR){
            
            if(atomExpr.value.length() == 3){
                char num = atomExpr.value.charAt(1);
                IMC.CONST const1 = new IMC.CONST((long) num);
                ImcGen.expr.put((AST.Expr) atomExpr, const1);
                return const1;
            }
            else if(atomExpr.value.length() == 4){
                char num = atomExpr.value.charAt(2);
                IMC.CONST const1 = new IMC.CONST((long) num);
                ImcGen.expr.put((AST.Expr) atomExpr, const1);
                return const1;
            }
            else if(atomExpr.value.charAt(3) == 'x'){
                // char num = atomExpr.value.charAt(4);
                // char num2 = atomExpr.value.charAt(5);
                // IMC.CONST const1 = new IMC.CONST(((long) num - 48) * 16 + ((long) num2 - 48) );
                String hexStr = atomExpr.value.substring(4, atomExpr.value.length() - 1);
                long value = Long.parseLong(hexStr, 16);
                IMC.CONST const1 = new IMC.CONST(value);
                ImcGen.expr.put((AST.Expr) atomExpr, const1);
                return const1;
            }

        }
        else if(atomExpr.type == AST.AtomExpr.Type.BOOL){ 
            if(atomExpr.value.equals("true")){                      // SEM:7
                //IMC.MEM1 mem1 = new IMC.MEM1((Expr) atomExpr); 
                IMC.CONST const1 = new IMC.CONST(1);
                ImcGen.expr.put((AST.Expr) atomExpr, const1);
                return const1;
            }
            else{                                                   // SEM:8
                //IMC.MEM1 mem1 = new IMC.MEM1((Expr) atomExpr);    
                IMC.CONST const1 = new IMC.CONST(0);
                ImcGen.expr.put((AST.Expr) atomExpr, const1);
                return const1;
            }
        }
        else if(atomExpr.type == AST.AtomExpr.Type.STR){
            MEM.AbsAccess ab = Memory.strings.get(atomExpr);
            IMC.NAME name = new IMC.NAME(ab.label);
            //IMC.MEM1 mem1 = new IMC.MEM1(name);
            ImcGen.expr.put(atomExpr, name);
            return name;
        }
        else if(atomExpr.type == AST.AtomExpr.Type.PTR){
            if(atomExpr.value.equals("null")){                      // SEM:6
                //IMC.MEM1 mem1 = new IMC.MEM1((Expr) atomExpr); 
                IMC.CONST const1 = new IMC.CONST(0);
                ImcGen.expr.put((AST.Expr) atomExpr, const1);
                return const1;
            }
        }



        return null;
    }

    @Override
    public IMC.Instr visit(AST.BinExpr binExpr, Object visArg) {

        IMC.Instr expr11 = binExpr.fstExpr.accept(this, visArg);
        IMC.Instr expr21 = binExpr.sndExpr.accept(this, visArg);

        IMC.Expr expr1 = (IMC.Expr) expr11;
        IMC.Expr expr2 = (IMC.Expr) expr21;
        
        if(binExpr.oper == AST.BinExpr.Oper.OR){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.OR, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.AND){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.AND, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.EQU){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.EQU, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.NEQ){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.NEQ, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.LTH){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.LTH, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.GTH){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.GTH, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }   
        else if(binExpr.oper == AST.BinExpr.Oper.LEQ){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.LEQ, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.GEQ){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.GEQ, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.MUL){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.MUL, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.DIV){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.DIV, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.MOD){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.MOD, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.ADD){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.ADD, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }
        else if(binExpr.oper == AST.BinExpr.Oper.SUB){
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.SUB, expr1, expr2);
            ImcGen.expr.put(binExpr, bin);
            return bin;
        }

        
        return null;
    }

    @Override
    public IMC.Instr visit(AST.CallExpr callExpr, Object visArg) {
        
        Vector<Long> offs = new Vector<Long>();
        Vector<IMC.Expr> args= new Vector<IMC.Expr>(); 

        IMC.Expr expr1 = (IMC.Expr) callExpr.funExpr.accept(this, visArg);
        
        IMC.TEMP baseTemp = new IMC.TEMP(FP);
        IMC.Expr currentExpr = baseTemp;
                
        for (int i = 0; i < globinaFunckije ; i++) {
            currentExpr = new IMC.MEM8(currentExpr);  // Dereferenciraj trenutni izraz
        }

        call = true;
        args.add(currentExpr);
        for(var ex : callExpr.argExprs){
            IMC.Expr expr2 = (IMC.Expr) ex.accept(this, visArg);
            args.add(expr2);

        //     // MEM.RelAccess re = (MEM.RelAccess) Memory.accesses.get(ex);    //  ZA STA CE TU OFFSET  ?????
        //     // offs.add(re.offset);                                           //  DA LI JE UOPSTE POTREBNO
        //     if(ex instanceof AST.NameExpr){
        //         AST.Defn def = (AST.Defn) SemAn.defAt.get(ex);
        //         if(def != null){
        //             MEM.Access memAc = Memory.accesses.get(def);
        //             if(memAc instanceof MEM.RelAccess){
        //                 MEM.RelAccess re = (MEM.RelAccess) memAc;
        //                 offs.add(re.offset);
        //             }
        //         }
        //     }
        }

        TYP.Type tip = SemAn.ofType.get(callExpr);
        //System.out.println(tip);

        if(tip instanceof TYP.IntType ){
            offs.add(8l);
        }
        else if(tip instanceof TYP.CharType){
            offs.add(1l);
        }
        else if(tip instanceof TYP.BoolType){
            offs.add(1l);
        }
        else{
            offs.add(8l);
        }
        // else if(tip instanceof TYP.VoidType){    // Preveri ali to sploh rabim

        // }

        call = false;
        IMC.CALL call = new IMC.CALL(expr1, offs, args);
        ImcGen.expr.put(callExpr, call);
        return call;
    }

    @Override
    public IMC.Instr visit(AST.CastExpr castExpr, Object visArg) {
        if ((castExpr.type != null) || (!compiler.Compiler.devMode())) {
            castExpr.type.accept(this, visArg);
        }
        if ((castExpr.expr != null) || (!compiler.Compiler.devMode())) {
            //castExpr.expr.accept(this, visArg);
            IMC.Expr expr11 = (IMC.Expr) castExpr.expr.accept(this, visArg);
            ImcGen.expr.put(castExpr, expr11);
            return expr11;
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.CompExpr compExpr, Object visArg) {
       
        IMC.Expr expres = (IMC.Expr) compExpr.recExpr.accept(this, visArg);
        if(expres instanceof IMC.MEM8){
            IMC.MEM8 mem8 = (IMC.MEM8) expres;

            TYP.Type semType = SemAn.ofType.get(compExpr);
            // System.out.println("NAME (CompExpr): " + compExpr.name);
            // System.out.println(semType);
            // System.out.println();
            MEM.Access memi = null;
            for(AST.CompDefn com : MemEvaluator.CompDefns){         // Mogucnost za bug
                if(com.name.equals(compExpr.name)){
                   memi = Memory.accesses.get(com);
                }
            }
            MEM.RelAccess re = (MEM.RelAccess) memi;
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.ADD, mem8.addr, new IMC.CONST(re.offset));
            IMC.MEM8 mem = new IMC.MEM8(bin);
            ImcGen.expr.put(compExpr, mem);
            return mem; 
        }
        else{
            IMC.MEM1 mem1 = (IMC.MEM1) expres;

            MEM.Access memi = null;
            for(AST.CompDefn com : MemEvaluator.CompDefns){         // Mogucnost za bug
                if(com.name.equals(compExpr.name)){
                   memi = Memory.accesses.get(com);
                }
            }
            MEM.RelAccess re = (MEM.RelAccess) memi;
            IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.ADD, mem1.addr, new IMC.CONST(re.offset));

            IMC.MEM1 mem = new IMC.MEM1(bin);
            ImcGen.expr.put(compExpr, mem);
            return mem;
        }
    }

    @Override
    public IMC.Instr visit(AST.NameExpr nameExpr, Object visArg) {
        
        //AST.Defn def = find(nameExpr.name);     // FALI MISLIM ZA STRUKTURE DA SE POGLEDA
        
        AST.Defn def = SemAn.defAt.get(nameExpr);
        
        // System.out.println(def.name);
        // System.out.println();
        // print();
        if(def != null){
            MEM.Access memAc = null;
            if(def instanceof AST.ParDefn){
                memAc = Memory.accesses.get((AST.ParDefn) def);
            }
            else if(def instanceof AST.VarDefn){
                memAc = Memory.accesses.get((AST.VarDefn) def);
            }
            if(memAc instanceof MEM.AbsAccess){
                MEM.AbsAccess ab = (MEM.AbsAccess ) memAc;
                if(ab.size == 1){
                    IMC.NAME name = new IMC.NAME(ab.label);
                    IMC.MEM1 mem1 = new IMC.MEM1(name);
                    ImcGen.expr.put(nameExpr, mem1);
                    return mem1;
                }
                else{
                    IMC.NAME name= new IMC.NAME(ab.label);
                    IMC.MEM8 mem8 = new IMC.MEM8(name);
                    ImcGen.expr.put(nameExpr, mem8);
                    return mem8;
                }
            }
            else if(memAc instanceof MEM.RelAccess){   // PROVERI ZA DUBINU
                MEM.RelAccess re = (MEM.RelAccess) memAc;
                IMC.CONST const1 = new IMC.CONST(re.offset);

                IMC.TEMP baseTemp = new IMC.TEMP(FP);
                IMC.Expr currentExpr = baseTemp;
                
                if(call){
                    for (int i = 0; i < (globinaFunckije+1) - re.depth; i++) {
                            currentExpr = new IMC.MEM8(currentExpr);  // ZA DUBINU ALI NE ZNAM DA LI JE POTREBNO
                    }
                }


                IMC.BINOP bin = new IMC.BINOP(IMC.BINOP.Oper.ADD, currentExpr, const1);


                if(re.size == 1){
                    IMC.MEM1 mem1 = new IMC.MEM1(bin);
                    ImcGen.expr.put(nameExpr, mem1);
                    return mem1;
                }
                else{
                    IMC.MEM8 mem8 = new IMC.MEM8(bin);
                    ImcGen.expr.put(nameExpr, mem8);
                    return mem8;
                }
            }
        }

        if(MemEvaluator.FunDefns.get(nameExpr.name) != null){
            MEM.Frame frame = MemEvaluator.FunDefns.get(nameExpr.name);
            IMC.NAME name1 = new IMC.NAME(frame.label);
            funDepth = frame.depth;
            ImcGen.expr.put(nameExpr, name1);
            return name1;
        }
        else{
            IMC.NAME name1 = new IMC.NAME(new MEM.Label(nameExpr.name));
            ImcGen.expr.put(nameExpr, name1);
            funDepth = 0;
            return name1;
        }

        //return null;
    }

    @Override
    public IMC.Instr visit(AST.PfxExpr pfxExpr, Object visArg) {
        
        if(pfxExpr.oper == AST.PfxExpr.Oper.PTR){
            // TU TREBA DA SE KRATI MEM
            IMC.Expr expre = (IMC.Expr) pfxExpr.subExpr.accept(this, visArg);
            if(expre instanceof IMC.MEM8){
                IMC.MEM8 mem = (IMC.MEM8) expre;
                ImcGen.expr.put(pfxExpr, mem.addr);
                return mem.addr;
            }   
            else{
                IMC.MEM1 mem = (IMC.MEM1) expre;
                ImcGen.expr.put(pfxExpr, mem.addr);
                return mem.addr;
            }
        }
        else if(pfxExpr.oper == AST.PfxExpr.Oper.NOT){
            IMC.Expr ex = (IMC.Expr) pfxExpr.subExpr.accept(this, visArg);
            IMC.UNOP unp = new IMC.UNOP(IMC.UNOP.Oper.NOT, ex);
            ImcGen.expr.put(pfxExpr, unp);
            return unp;
        }
        else if(pfxExpr.oper == AST.PfxExpr.Oper.SUB){
            IMC.Expr ex = (IMC.Expr) pfxExpr.subExpr.accept(this, visArg);
            IMC.UNOP unp = new IMC.UNOP(IMC.UNOP.Oper.NEG, ex);
            ImcGen.expr.put(pfxExpr, unp);
            return unp;
        }
        return null;
    }

    @Override
    public IMC.Instr visit(AST.SfxExpr sfxExpr, Object visArg) {

        IMC.Instr expr11 = sfxExpr.subExpr.accept(this, visArg);
        IMC.Expr ex = (IMC.Expr) expr11;
        IMC.MEM8 mem = new IMC.MEM8(ex);
        ImcGen.expr.put(sfxExpr, mem);

        // if ((sfxExpr.subExpr != null) || (!compiler.Compiler.devMode())) {
        //     sfxExpr.subExpr.accept(this, visArg);
        // }
        return mem;
    }

    @Override
    public IMC.Instr visit(AST.SizeExpr sizeExpr, Object visArg) {
        if ((sizeExpr.type != null) || (!compiler.Compiler.devMode())) {
            sizeExpr.type.accept(this, visArg);
            //TYP.Type semType = SemAn.ofType.get(sizeExpr);
            //TYP.Type 
            //long size = semType.accept(sizeEvaluator, null);
            IMC.CONST const1 =  new IMC.CONST(sizeExprSize);
            ImcGen.expr.put(sizeExpr, const1);
            sizeExprSize = 8;
            return const1;
        }
        return null;
    }
}