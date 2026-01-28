package compiler.phase.memory;

import java.util.*;
import compiler.phase.abstr.*;
import compiler.phase.seman.*;
import java.util.*;
import java.util.regex.*;

/**
 * Computing memory layout: stack frames and variable accesses.
 */
public class MemEvaluator implements AST.FullVisitor<Object, Object> {

    /**TO DO COMMENT*/
    private long currentDepth = 0;
    
    /**TO DO COMMENT*/
    private long currentParamOffset = 8; // Start after return address
    
    /**TO DO COMMENT */
    private long currentLocalOffset = 0;
    
    /**TO DO COMMENT */
    private long maxArgsSize = 0;

    /**TO DO COMMENT */
    private long callParam = 0;

    /**TO DO COMMENT */
    private boolean call = false; 
    
    /**TO DO COMMENT */
    private final SizeEvaluator sizeEvaluator = new SizeEvaluator();
    
    /**TO DO COMMENT */
    private long functionSize = 0;
    
    /**TO DO COMMENT */
    private long lengthString = 0;
    
    /**TO DO COMMENT */
    private long lastSize = 0;
    
    /**TO DO COMMENT */
    private int nivo1 = 0;
    
    /**TO DO COMMENT */
    private int dodatek = 0;
    
    /**TO DO COMMENT */
    private int extra = 0;

    /**TO DO COMMENT */
    private boolean union = false;

    /**TO DO COMMENT */
    private boolean funTip = false;
    
    /**TO DO COMMENT */
    private boolean struct = false;

    /**TO DO COMMENT */
    private AST.NameType kazalec = null;

    /**TO DO COMMENT */
    private class Nivo{
        /**TO DO COMMENT */
        long offset;

        /**TO DO COMMENT */
        long level;

        /**TO DO COMMENT 
         * @param offset offset
         * @param level level
        */
        public Nivo(long offset, long level){
            this.offset = offset;
            this.level = level;
        }
    }

    /**TO DO COMMENT */
    public static List<AST.VarDefn> varDefns = new ArrayList<>();

    /**TO DO COMMENT */
    public static List<AST.TypDefn> typeDefns = new ArrayList<>();

    /**TO DO COMMENT */
    public static List<AST.CompDefn> CompDefns = new ArrayList<>();

    /**TO DO COMMENT */
    public static HashMap<String, MEM.Frame> FunDefns = new HashMap<>();

    /**TO DO COMMENT */
    public void print(){
        for(Nivo nivo : nivojiStrukture){
            System.out.println("of: " + nivo.offset + " level: " + nivo.level);
        }        
        System.out.println();
        System.out.println();
    }

    /**TO DO COMMENT 
     * @param nivo1 nivo1
     * @return ret
    */
    public long izracunaj(int nivo1){
        long sum = 0;
        for(int i=0; i<nivojiStrukture.size(); i++){
            if(nivo1 == nivojiStrukture.get(i).level){
                sum += nivojiStrukture.get(i).offset;
            }
        }
        return sum;
    }

    /**TO DO COMMENT */
    private List<Nivo> nivojiStrukture = new ArrayList<>();

    /**TO DO COMMENT */
    public MemEvaluator() {}

    /**TO DO COMMENT 
     * @param size size
     * @return poravnanje
    */
    private long alignTo8(long size) {
        return (size + 7) & ~7;
    }

    @Override
    public Object visit(AST.Nodes<? extends AST.Node> nodes, Object object) {
        for (final AST.Node node : nodes)
            if ((node != null) || (!compiler.Compiler.devMode())){
                if(node  instanceof AST.StrType){
                    nivo1++;
                }
                node.accept(this, object);
            }
        return null;
    }

    @Override
    public Object visit(AST.VarDefn varDefn, Object object) {
        nivojiStrukture = new ArrayList<>();
        if (SemAn.ofType.get(varDefn) == null) {
            if (compiler.Compiler.devMode()) {
                System.err.println("Warning: No type information for variable " + varDefn.name);
            }
            return null;
        }

        if ((varDefn.type != null) || (!compiler.Compiler.devMode()))
            varDefn.type.accept(this, object);
        
        TYP.Type semType = SemAn.ofType.get(varDefn);
        if(!(semType instanceof TYP.NameType)){
            long size = semType.accept(sizeEvaluator, null);
            long alignedSize = alignTo8(size); 
            
            currentLocalOffset -= alignedSize;
            

            if(currentDepth == 0){
                Memory.accesses.put(varDefn, new MEM.AbsAccess(size, new MEM.Label(varDefn.name)));
            }
            else{
                Memory.accesses.put(varDefn, new MEM.RelAccess(size, currentLocalOffset, currentDepth));
            }
            varDefns.add(varDefn);
            return null;
        }
        else{
            if(kazalec!=null){
            AST.Defn def = SemAn.defAt.get(kazalec);
            AST.TypDefn ty = (AST.TypDefn) def;
            TYP.Type semType2 = SemAn.isType.get(ty);
            

            long size =  semType2.accept(sizeEvaluator, null);

            long alignedSize = alignTo8(size); 
            
            currentLocalOffset -= alignedSize;
            

            if(currentDepth == 0){
                Memory.accesses.put(varDefn, new MEM.AbsAccess(size, new MEM.Label(varDefn.name)));
            }
            else{
                Memory.accesses.put(varDefn, new MEM.RelAccess(size, currentLocalOffset, currentDepth));
            }
            varDefns.add(varDefn);
            }
            return null;
        
        }
    }

    @Override
    public Object visit(AST.DefFunDefn defFunDefn, Object object) {
        long outerDepth = currentDepth;
        long outerParamOffset = currentParamOffset;
        long outerLocalOffset = currentLocalOffset;

        nivojiStrukture = new ArrayList<>();
        
        currentDepth++;
        currentParamOffset = 8;
        currentLocalOffset = 0;
        lengthString = 0;
        maxArgsSize = 0;
        dodatek = 0;
        //extra = 0;
        
        if ((defFunDefn.pars != null) || (!compiler.Compiler.devMode()))
            defFunDefn.pars.accept(this, object);
        
        long paramsSize = currentParamOffset - 8;       // <---------- Zakaj tuki -8
        
        if ((defFunDefn.stmts != null) || (!compiler.Compiler.devMode()))
            defFunDefn.stmts.accept(this, object);
        
        long localsSize = -currentLocalOffset;
       
        if(maxArgsSize!=0){
            maxArgsSize += 8;
        }

        long frameSize = alignTo8(paramsSize + localsSize + maxArgsSize /*+ extra*//* + dodatek*/);

        long p = -1;

        //System.out.println(dodatek);
        //System.out.println();
        
        if(outerDepth == 0){
            MEM.Frame frame = new MEM.Frame(
                new MEM.Label(defFunDefn.name), 
                outerDepth, 
                localsSize,     // 	locs    DOBAR
                maxArgsSize, //paramsSize + dodatek, //+ extra,    // 	args    FALI
                frameSize + lengthString       //  size    FALIs
            );
            Memory.frames.put(defFunDefn, frame);
            FunDefns.put(defFunDefn.name, frame);
        }
        else{
            MEM.Frame frame = new MEM.Frame(
                new MEM.Label(), 
                outerDepth, 
                localsSize,     // 	locs    DOBAR
                maxArgsSize, //paramsSize + dodatek, //+ extra,    // 	args    FALI
                frameSize + lengthString       //  size    FALIs
            );
            Memory.frames.put(defFunDefn, frame);
            FunDefns.put(defFunDefn.name, frame);
        }

        
        currentDepth = outerDepth;
        currentParamOffset = outerParamOffset;
        currentLocalOffset = outerLocalOffset;
        dodatek = 0;
        //extra = 0;
        lengthString = 0;
        maxArgsSize = 0;
        
        return null;
    }

    @Override
    public Object visit(AST.ParDefn parDefn, Object object) {
        if (SemAn.ofType.get(parDefn) == null) {
            if (compiler.Compiler.devMode()) {
                System.err.println("Warning: No type information for parameter " + parDefn.name);
            }
            return null;
        }

        if ((parDefn.type != null) || (!compiler.Compiler.devMode()))
            parDefn.type.accept(this, object);
        
        TYP.Type semType = SemAn.ofType.get(parDefn);
        long size = semType.accept(sizeEvaluator, null);
        long alignedSize = alignTo8(size);
        
        Memory.accesses.put(parDefn, new MEM.RelAccess(size, currentParamOffset, currentDepth));
        currentParamOffset += alignedSize;
        //System.out.println(size);
        //System.out.println();
        //maxArgsSize += alignedSize;
        

        return null;
    }

    @Override
    public Object visit(AST.CompDefn compDefn, Object object) {
        
        if (SemAn.ofType.get(compDefn) == null) {
            if (compiler.Compiler.devMode()) {
                System.err.println("Warning: No type information for component " + compDefn.name);
            }
            return null;
        }

        if ((compDefn.type != null) || (!compiler.Compiler.devMode())){
            compDefn.type.accept(this, object);
        }
        
        TYP.Type semType = SemAn.ofType.get(compDefn);
        if(!(semType instanceof TYP.NameType)){

            long size = semType.accept(sizeEvaluator, null);
            long alignedSize = alignTo8(size);

            long k = alignTo8(izracunaj(nivo1));
            
            

            if(union){
                Memory.accesses.put(compDefn, new MEM.RelAccess(size, 0, -1));
            }
            else if(funTip){
                Memory.accesses.put(compDefn, new MEM.RelAccess(size, 0, -1));
                funTip = false;
            }
            else{
                
                Memory.accesses.put(compDefn, new MEM.RelAccess(size, k, -1));
                Nivo nivo = new Nivo(size, nivo1);
                nivojiStrukture.add(nivo);
                //currentParamOffset += alignedSize;
            }

            CompDefns.add(compDefn);
        }
        else{
            AST.Defn def = SemAn.defAt.get(kazalec);
            AST.TypDefn ty = (AST.TypDefn) def;
            TYP.Type semType2 = SemAn.isType.get(ty);
            

            long size =  semType2.accept(sizeEvaluator, null);

            long alignedSize = alignTo8(size); 

            long k = alignTo8(izracunaj(nivo1));
            
            

            if(union){
                Memory.accesses.put(compDefn, new MEM.RelAccess(size, 0, -1));
            }
            // else if(funTip){
            //     Memory.accesses.put(compDefn, new MEM.RelAccess(size, alignedSize, -1));
            // }
            else{
                
                Memory.accesses.put(compDefn, new MEM.RelAccess(size, k, -1));
                Nivo nivo = new Nivo(size, nivo1);
                nivojiStrukture.add(nivo);
                //currentParamOffset += alignedSize;
            }

            CompDefns.add(compDefn);
        }
        
        
        return null;
    }

    @Override
    public Object visit(AST.ExprStmt callStmt, Object object) {
        if ((callStmt.expr != null) || (!compiler.Compiler.devMode()))
            callStmt.expr.accept(this, object);
        
        if (callStmt.expr instanceof AST.CallExpr) {
            AST.CallExpr callExpr = (AST.CallExpr) callStmt.expr;
            long argsSize = 0;
            for (AST.Expr arg : callExpr.argExprs) {
                if (SemAn.ofType.get(arg) == null) continue;
                TYP.Type argType = SemAn.ofType.get(arg);
                argsSize += alignTo8(argType.accept(sizeEvaluator, null));
            }
            //maxArgsSize = Math.max(maxArgsSize, argsSize);
        }
        
        return null;
    }

    /**TO DO
    * @param input input
    * @return string
    */
    public static String convertHexEscapes(String input) {
        // Regularni izraz za iskanje \0xPP (kjer je PP heksadecimalno)
        Pattern pattern = Pattern.compile("\\\\0x([0-9A-Fa-f]{2})");
        Matcher matcher = pattern.matcher(input);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String hexCode = matcher.group(1);  // Ujame PP iz \0xPP
            try {
                // Pretvori heksadecimalno vrednost v char
                int charValue = Integer.parseInt(hexCode, 16);
                char actualChar = (char) charValue;
                // Zamenja \0xPP z dejanskim znakom
                matcher.appendReplacement(result, Matcher.quoteReplacement(String.valueOf(actualChar)));
            } catch (NumberFormatException e) {
                // Če pretvorba ne uspe, ohrani original (npr. če PP ni veljaven hex)
                matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(result);
        return result.toString();
    }

    
    @Override
    public Object visit(AST.AtomExpr atomExpr, Object object) {
        if (atomExpr.type == AST.AtomExpr.Type.STR) {
            String value = atomExpr.value;
            value = value.substring(1, value.length() - 1);
            
            String value1 = value.replaceAll("\\\\\"", "\"");
            String value2 = value1.replaceAll("\\\\'", "'");
            String value3 = value2.replaceAll("\\\\\\\\", "\\\\"); 
            String value4 = convertHexEscapes(value3);
            long size =  value4.length()+1;
            //System.out.println("VALUE " + value4);
            Memory.strings.put(atomExpr, new MEM.AbsAccess(
                size,
                new MEM.Label(),
                value4
            ));
            size = alignTo8(size);
            //System.out.println(size);
            //currentLocalOffset = (currentLocalOffset > 0) ? currentLocalOffset + size : currentLocalOffset - size;
            lengthString += 8; 
        }
        return null;
    }

    @Override
    public Object visit(AST.StrType strType, Object object) {
        nivo1++;
        struct = true;
        if ((strType.comps != null) || (!compiler.Compiler.devMode())){
            currentParamOffset = 8;
            for(AST.CompDefn comp : strType.comps){
                comp.accept(this, object);
            }
            
            
        }
        nivo1--;
        struct = false;
        return null;
    }

    @Override
    public Object visit(AST.UniType uniType, Object object) {
        union = true;
        if ((uniType.comps != null) || (!compiler.Compiler.devMode())){
            currentParamOffset = 8; 
            uniType.comps.accept(this, object);
        }
        union = false;
        return null;
    }

    @Override
    public Object visit(AST.FunType funType, Object object) {
        funTip = true;
        currentParamOffset = 8; 
        if ((funType.parTypes != null) || (!compiler.Compiler.devMode()))
            funType.parTypes.accept(this, object);
        if ((funType.resType != null) || (!compiler.Compiler.devMode()))
            funType.resType.accept(this, object);
        funTip = false;
        return null;
    }

    @Override
    public Object visit(AST.ArrType arrType, Object object) {
        if ((arrType.elemType != null) || (!compiler.Compiler.devMode())){
            currentParamOffset = 8; 
            arrType.elemType.accept(this, object);
        }
        return null;
    }

    @Override
    public Object visit(AST.ExtFunDefn extFunDefn, Object object) {
        long outerDepth = currentDepth;
        Long outerParamOffset = currentParamOffset;
        currentDepth = 1; 
        currentParamOffset = 8;
        if ((extFunDefn.pars != null) || (!compiler.Compiler.devMode()))
            extFunDefn.pars.accept(this, object);
        if ((extFunDefn.type != null) || (!compiler.Compiler.devMode()))
            extFunDefn.type.accept(this, object);
        currentDepth = outerDepth;
        currentParamOffset = outerParamOffset;
        return null;
    }

    @Override
    public Object visit(AST.TypDefn typDefn, Object object) {
        nivojiStrukture = new ArrayList<>();
        if ((typDefn.type != null) || (!compiler.Compiler.devMode())){
            if(typDefn.type instanceof AST.StrType){
                
            }
            typDefn.type.accept(this, object);
            if(!(typeDefns.contains(typDefn))){
                typeDefns.add(typDefn);
            }
        }
        
        //print();
        //System.out.println();
        return null;
    }


    @Override
    public Object visit(AST.CallExpr callExpr, Object object) {
        if ((callExpr.funExpr != null) || (!compiler.Compiler.devMode())){
            call = true;
            callExpr.funExpr.accept(this, object);
            call = false;
        }
        if ((callExpr.argExprs != null) || (!compiler.Compiler.devMode())){
            
            callExpr.argExprs.accept(this, object);

            // TYP.Type semType = SemAn.ofType.get(callExpr);
            // long size = semType.accept(sizeEvaluator, null);
            // long alignedSize = alignTo8(size);
            
            // //Memory.accesses.put(parDefn, new MEM.RelAccess(size, currentParamOffset, currentDepth));
            // dodatek += alignedSize;
            //extra = 8;

            long argsSize = 0;
            for (AST.Expr arg : callExpr.argExprs) {
                if (SemAn.ofType.get(arg) == null) continue;
                TYP.Type argType = SemAn.ofType.get(arg);
                argsSize += alignTo8(argType.accept(sizeEvaluator, null));
            }
            maxArgsSize = Math.max(maxArgsSize, argsSize);
        
        }
        return null;
    }

    @Override
    public Object visit(AST.ReturnStmt returnStmt, Object object) {
        if ((returnStmt.retExpr != null) || (!compiler.Compiler.devMode())){
            returnStmt.retExpr.accept(this, object);
        

            // TYP.Type semType = SemAn.ofType.get(returnStmt);
            // long size = semType.accept(sizeEvaluator, null);
            // long alignedSize = alignTo8(size);
            
            //Memory.accesses.put(parDefn, new MEM.RelAccess(size, currentParamOffset, currentDepth));
        }
        return null;
    }

    @Override
    public Object visit(AST.NameType nameType, Object object) {
        kazalec = nameType;
        return null;
    }
}

// MORAS DA POPRAVIS RACUNANJE NIJE ZA MENE ZADOVOLJAVAJUCE ALI BITNO DA NESTO DOBIJAMO NA KRAJU

// OFSET LOSE RACUNAS

// Proveri detaljno ima gde ti se ne slazu brojevi ili imena funkcija proveri u svesci sta ti pise