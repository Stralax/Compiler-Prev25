package compiler.phase.seman;

import java.util.*;

import compiler.common.report.*;
import compiler.phase.abstr.*;

/**
 * Type checker.
 * 
 * @author bostjan.slivnik@fri.uni-lj.si
 */
public class TypeChecker implements AST.FullVisitor<TYP.Type, TypeChecker.Mode> {


	/**
	 * Mode za moznost dva prehoda
	 */
	protected enum Mode {
		/** The first pass: resolving types of variables. */
		FIRST,
		/** The second pass: resolving types of structure components. */
		SECOND,
    }


	/**
	 * Argument for BinExpr
	 */
	String argument;

	/**
	 * Result of BinExpr
	 */
	String resultArgument = "0";
	
	/**
	 * Can we cut BinExpr
	 */
	Boolean cutBinExpr = false;

	/**
	 * For type of AttomExpr
	 */
	AST.AtomExpr.Type typeAtomExpr;

	/**
	*	Location of BinExpr 
	*/
	Locatable location;
	
	/**
	 * Main function?
	 */
	private boolean main = false;

	/** Constructs a new name checker. */
	public TypeChecker() {
	}

	/*** TODO ***/

	@Override
	public TYP.Type visit(AST.Nodes<? extends AST.Node> nodes, Mode mode) {
		if(mode == null){
			for (final AST.Node node : nodes) {
				if (node != null) {
					node.accept(this, Mode.FIRST);
				}
			}
			
			if(!main){
				throw new Report.Error("Function main doesn exist.");
			}
		}
		else{
			for (final AST.Node node : nodes) {
				if (node != null) {
					node.accept(this, mode);
				}
			}
		}
		return null;
	}
	// ----- Definitions -----

	@Override
	public TYP.Type visit(AST.TypDefn typDefn, Mode mode) {				//TYP:3
		if ((typDefn.type != null) || (!compiler.Compiler.devMode()))
			typDefn.type.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.VarDefn varDefn, Mode mode) {
		TYP.Type t = varDefn.type.accept(this, mode);
		if (t != null && !kongruentnost(t, TYP.VoidType.type)){
			return null;
		}
		else{
			throw new Report.Error(varDefn, "You can't use void do define var.");
		}
	}

	@Override
	public TYP.Type visit(AST.DefFunDefn defFunDefn, Mode mode) { 		//TYP:4
		
		List<TYP.Type> componentTypes = new ArrayList<>();
		for (AST.ParDefn par : defFunDefn.pars) {
			TYP.Type baseType = par.accept(this, mode);
			componentTypes.add(baseType); 
		}
		TYP.Type tip = defFunDefn.type.accept(this, mode);
		if(true /*POGOJ FALI za return oz. tip */){}
		else{
			throw new Report.Error(defFunDefn, "Invalid return type for function.");
		}	
		String ime = defFunDefn.name;
		if(ime.equals("main") && tip.equals(TYP.IntType.type)){
			main = true;
		}
		if ((defFunDefn.stmts != null) || (!compiler.Compiler.devMode()))
			defFunDefn.stmts.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.ExtFunDefn extFunDefn, Mode mode) {
		if ((extFunDefn.pars != null) || (!compiler.Compiler.devMode()))
			extFunDefn.pars.accept(this, mode);
		if ((extFunDefn.type != null) || (!compiler.Compiler.devMode()))
			extFunDefn.type.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.ParDefn parDefn, Mode mode) {
		TYP.Type baseType = parDefn.type.accept(this, mode);
		if(baseType != null && !kongruentnost(baseType, TYP.VoidType.type)){}
		else{
			throw new Report.Error(parDefn, "Invalid type for parametars.");
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.CompDefn compDefn, Mode mode) {
		TYP.Type baseType = compDefn.type.accept(this, mode);
		if(baseType == null) {
			throw new Report.Error(compDefn, "Component type could not be resolved");
		}
		if(kongruentnost(baseType, TYP.VoidType.type)) {
			throw new Report.Error(compDefn, "Invalid component type in structure (cannot be void).");
		}
		return baseType;  // Return the valid type
	}
	// ----- Statements -----

	@Override
	public TYP.Type visit(AST.LetStmt letStmt, Mode mode) {
		if ((letStmt.defns != null) || (!compiler.Compiler.devMode()))
			letStmt.defns.accept(this, mode);
		if ((letStmt.stmts != null) || (!compiler.Compiler.devMode()))
			letStmt.stmts.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.AssignStmt assignStmt, Mode mode) {
		if ((assignStmt.dstExpr != null) || (!compiler.Compiler.devMode())){
			assignStmt.dstExpr.accept(this, mode);
			if(assignStmt.dstExpr instanceof AST.AtomExpr){
				throw new Report.Error(assignStmt, "You can't use const on the left side of equals.");    
			}
		}
			
		if ((assignStmt.srcExpr != null) || (!compiler.Compiler.devMode())){
			TYP.Type t = assignStmt.srcExpr.accept(this, mode);
			if (cutBinExpr && resultArgument != null) {
				cutBinExpr = false;
				try {
					// Create a proper AtomExpr with all required fields
					AST.AtomExpr newAtom = new AST.AtomExpr(
						assignStmt.srcExpr.location(),  
						typeAtomExpr,         
						resultArgument                 
					);
					// Copy important attributes from the original expression
					newAtom.id = assignStmt.srcExpr.id;  // Use same ID
					assignStmt.srcExpr = newAtom;
				} catch (NumberFormatException e) {
					throw new Report.Error(assignStmt, "Invalid integer result: " + resultArgument);
				}
			}
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.ExprStmt callStmt, Mode mode) {
		if ((callStmt.expr != null) || (!compiler.Compiler.devMode()))
			callStmt.expr.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.IfThenStmt ifThenStmt, Mode mode) {
		if ((ifThenStmt.condExpr != null) || (!compiler.Compiler.devMode()))
			ifThenStmt.condExpr.accept(this, mode);
		if ((ifThenStmt.thenStmt != null) || (!compiler.Compiler.devMode()))
			ifThenStmt.thenStmt.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.IfThenElseStmt ifThenElseStmt, Mode mode) {
		if ((ifThenElseStmt.condExpr != null) || (!compiler.Compiler.devMode()))
			ifThenElseStmt.condExpr.accept(this, mode);
		if ((ifThenElseStmt.thenStmt != null) || (!compiler.Compiler.devMode()))
			ifThenElseStmt.thenStmt.accept(this, mode);
		if ((ifThenElseStmt.elseStmt != null) || (!compiler.Compiler.devMode()))
			ifThenElseStmt.elseStmt.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.ReturnStmt returnStmt, Mode mode) {
		if ((returnStmt.retExpr != null) || (!compiler.Compiler.devMode()))
			returnStmt.retExpr.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.WhileStmt whileStmt, Mode mode) {
		if ((whileStmt.condExpr != null) || (!compiler.Compiler.devMode()))
			whileStmt.condExpr.accept(this, mode);
		if ((whileStmt.stmts != null) || (!compiler.Compiler.devMode()))
			whileStmt.stmts.accept(this, mode);
		return null;
	}

	// ----- Types -----

	@Override
	public TYP.Type visit(AST.AtomType atomType, Mode mode) {	// TYP:11, TYP:12, TYP:13, TYP:14
		if (atomType.type == AST.AtomType.Type.INT) {
			return TYP.IntType.type;
		}
		else if(atomType.type == AST.AtomType.Type.CHAR){
			return TYP.CharType.type;
		}
		else if(atomType.type == AST.AtomType.Type.BOOL){
			return TYP.BoolType.type;
		}
		else if(atomType.type == AST.AtomType.Type.VOID){
			return TYP.VoidType.type;
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.ArrType arrType, Mode mode) {		// TYP:16
		TYP.Type baseType = arrType.elemType.accept(this, mode);
		if(baseType != null && baseType instanceof TYP.Type && !kongruentnost(baseType, TYP.VoidType.type) && IsNumberOfElements(arrType.numElems)){
			TYP.ArrType arrTypeResolved = new TYP.ArrType(baseType, Long.parseLong(arrType.numElems));
			return arrTypeResolved;
		}
		else {
			if (baseType == null) {
				throw new Report.Error(arrType, "Array base type is null.");
			} else if (kongruentnost(baseType, TYP.VoidType.type)) {
				throw new Report.Error(arrType, "Array base type cannot be void.");
			}
			if (!IsNumberOfElements(arrType.numElems)) {
				throw new Report.Error(arrType, "Array size must be a positive integer, but got: " + arrType.numElems);
			}
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.PtrType ptrType, Mode mode) {		 // TYP:15
		TYP.Type baseType = ptrType.baseType.accept(this, mode);
		if (baseType != null && baseType != TYP.VoidType.type && baseType instanceof TYP.Type) {
			TYP.PtrType ptrTypeResolved = new TYP.PtrType(baseType);
			return ptrTypeResolved;
		}
		else {
			throw new Report.Error(ptrType, "Invalid base type for pointer: " + baseType);
		}
	}

	@Override
	public TYP.Type visit(AST.StrType strType, Mode mode) {		// TYP:17
		List<TYP.Type> componentTypes = new ArrayList<>();
		for (AST.CompDefn comp : strType.comps) {
			TYP.Type baseType = comp.accept(this, mode);
			componentTypes.add(baseType);
		}
		TYP.StrType strTypeResolved = new TYP.StrType(componentTypes);
		return strTypeResolved;
	}

	@Override
	public TYP.Type visit(AST.UniType uniType, Mode mode) {		// TYP:18
		List<TYP.Type> componentTypes = new ArrayList<>();
		for (AST.CompDefn comp : uniType.comps) {
			TYP.Type baseType = comp.accept(this, mode);
			componentTypes.add(baseType);
		}
		TYP.UniType unionTypeResolved = new TYP.UniType(componentTypes);
		return unionTypeResolved;
	}

	@Override
	public TYP.Type visit(AST.FunType funType, Mode mode) {		// TYP:19
		List<TYP.Type> paramTypes = new ArrayList<>();
		for (AST.Type param : funType.parTypes) {
			TYP.Type baseType = param.accept(this, mode); 
			paramTypes.add(baseType); // Dodaj tip komponente v seznam
		}
		TYP.Type res = funType.resType.accept(this, mode); 
		if(!(res instanceof TYP.Type) /*TREBA DA DODAS */){
			throw new Report.Error(funType, "Invalid base type for function: " + res);
		}
		TYP.FunType funT = new TYP.FunType(paramTypes, res);
		return funT;
	}

	@Override
	public TYP.Type visit(AST.NameType nameType, Mode mode) {
		AST.Defn defn = SemAn.defAt.get(nameType);
		TYP.Type tip = defn.type.accept(this, mode);
		return tip;
	}

	// ----- Expressions -----

	@Override
	public TYP.Type visit(AST.ArrExpr arrExpr, Mode mode) {					// TYP:33
		
		TYP.Type tip1 = arrExpr.arrExpr.accept(this, mode);
		TYP.ArrType tip = (TYP.ArrType) tip1; 
		TYP.Type tipIdx = arrExpr.idx.accept(this, mode);
		Boolean addressable = TypeResolver.MyIsAddr.get(arrExpr.arrExpr);
		if(kongruentnost(tipIdx, TYP.IntType.type) && addressable){
			return tip.elemType;
		}
		else{
			throw new Report.Error(arrExpr, "Invalid array definition: ");
		}
	}

	@Override
	public TYP.Type visit(AST.AtomExpr atomExpr, Mode mode) {
		argument = atomExpr.value;
		if(atomExpr.type == AST.AtomExpr.Type.INT){			// TYP:20
			return TYP.IntType.type;
		}
		else if(atomExpr.type == AST.AtomExpr.Type.CHAR){	// TYP:21
			return TYP.CharType.type;
		}
		else if(atomExpr.type == AST.AtomExpr.Type.BOOL){ // TYP:22 i TYP:23
			return TYP.BoolType.type;
		}
		else if(atomExpr.type == AST.AtomExpr.Type.STR){ // TYP:22 i TYP:23
			TYP.PtrType ptrTypeResolved = new TYP.PtrType(TYP.CharType.type);
			return ptrTypeResolved;
		}
		else if(atomExpr.type == AST.AtomExpr.Type.PTR){ // TYP:22 i TYP:23
			TYP.PtrType ptrTypeResolved = new TYP.PtrType(TYP.VoidType.type);
			return ptrTypeResolved;
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.BinExpr binExpr, Mode mode) {
		if(binExpr.oper == AST.BinExpr.Oper.OR || binExpr.oper == AST.BinExpr.Oper.AND){	
			TYP.Type tip1 = binExpr.fstExpr.accept(this, mode); 
			Boolean constTip1 = TypeResolver.MyIsConst.get(binExpr.fstExpr);
			String argument1 = argument;

			TYP.Type tip2 = binExpr.sndExpr.accept(this, mode);
			Boolean constTip2 = TypeResolver.MyIsConst.get(binExpr.sndExpr);
			String argument2 = argument;
			typeAtomExpr = AST.AtomExpr.Type.BOOL;
			

			if(tip1 != null && tip2 != null && kongruentnost(tip1, TYP.BoolType.type) && kongruentnost(tip2, TYP.BoolType.type) && prilagajanje(tip2, tip1) ){	// TYP:28
				if(binExpr.fstExpr instanceof AST.AtomExpr && binExpr.sndExpr instanceof AST.AtomExpr){
					Boolean arg1 = Boolean.parseBoolean(argument1);
					Boolean arg2 = Boolean.parseBoolean(argument2);
					Boolean res;
					if(binExpr.oper == AST.BinExpr.Oper.AND){
						res = arg1 & arg2;
					}
					else{
						res = arg1 | arg2;
					}
					resultArgument = String.valueOf(res);
					cutBinExpr = true;
				}
				return tip1;
			}
			else if(tip1 != null && tip2 != null && kongruentnost(tip1, TYP.BoolType.type) && kongruentnost(tip2, TYP.BoolType.type) && prilagajanje(tip1, tip2)){		// TYP:29
				return tip2;
			}
			else{
				throw new Report.Error(binExpr, "Invalid type argument for operation & (AND) and | (OR).");
			}

		}
		else if(binExpr.oper == AST.BinExpr.Oper.MUL || binExpr.oper == AST.BinExpr.Oper.DIV ||
			binExpr.oper == AST.BinExpr.Oper.MOD || binExpr.oper == AST.BinExpr.Oper.ADD || binExpr.oper == AST.BinExpr.Oper.SUB){

			int y = Integer.parseInt(resultArgument);
			TYP.Type tip1 = binExpr.fstExpr.accept(this, mode); 
			Boolean constTip1 = TypeResolver.MyIsConst.get(binExpr.fstExpr);
			String argument1 = argument;
			typeAtomExpr = AST.AtomExpr.Type.INT;


			int a1 = 0;
			int a2 = 0;

			if(cutBinExpr){
				//System.out.println(resultArgument);
                AST.AtomExpr newAtom = new AST.AtomExpr(
                    binExpr.fstExpr.location(),
                    typeAtomExpr,
                    resultArgument
                );
				newAtom.id = binExpr.fstExpr.id;  // Use same ID
				binExpr.fstExpr = newAtom;
				cutBinExpr = false;
				resultArgument = "0";
			}


			TYP.Type tip2 = binExpr.sndExpr.accept(this, mode);
			Boolean constTip2 = TypeResolver.MyIsConst.get(binExpr.sndExpr);
			String argument2 = argument;
			
			if(cutBinExpr){
				System.out.println(resultArgument);
                AST.AtomExpr newAtom = new AST.AtomExpr(
                    binExpr.sndExpr.location(),
                    typeAtomExpr,
                    resultArgument
                );
				newAtom.id = binExpr.sndExpr.id;  // Use same ID
				binExpr.sndExpr = newAtom;
				cutBinExpr = false;
				resultArgument = "0";
			}

			

			if(tip1 != null && tip2 != null && kongruentnost(tip1, TYP.IntType.type) && kongruentnost(tip2, TYP.IntType.type) && prilagajanje(tip2, tip1) ){	// TYP:30
				if(binExpr.fstExpr instanceof AST.AtomExpr && binExpr.sndExpr instanceof AST.AtomExpr){
					int arg1 = Integer.parseInt(argument1);
					int arg2 = Integer.parseInt(argument2);
					int res;
					if(binExpr.oper == AST.BinExpr.Oper.MUL){
						res = arg1 * arg2;
					}
					else if(binExpr.oper == AST.BinExpr.Oper.DIV){
						res = arg1 / arg2;
					}
					else if(binExpr.oper == AST.BinExpr.Oper.MOD){
						res = arg1 % arg2;
					}
					else if(binExpr.oper == AST.BinExpr.Oper.ADD){
						res = arg1 + arg2;
					}
					else{
						res = arg1 - arg2;
					}
					res = res + a1 + a2;
					a1 = 0;
					a2 = 0;
					resultArgument = String.valueOf(res);
					cutBinExpr = true;
				}
				return tip1;
			}
			else if(tip1 != null && tip2 != null && kongruentnost(tip1, TYP.IntType.type) && kongruentnost(tip2, TYP.IntType.type) && prilagajanje(tip1, tip2)){		// TYP:31
				if(binExpr.fstExpr instanceof AST.AtomExpr && binExpr.sndExpr instanceof AST.AtomExpr){
					int arg1 = Integer.parseInt(argument1);
					int arg2 = Integer.parseInt(argument2);
					int res;
					if(binExpr.oper == AST.BinExpr.Oper.MUL){
						res = arg1 * arg2;
					}
					else if(binExpr.oper == AST.BinExpr.Oper.DIV){
						res = arg1 / arg2;
					}
					else if(binExpr.oper == AST.BinExpr.Oper.MOD){
						res = arg1 % arg2;
					}
					else if(binExpr.oper == AST.BinExpr.Oper.ADD){
						res = arg1 + arg2;
					}
					else{
						res = arg1 - arg2;
					}
					res = res + a1 + a2;
					a1 = 0;
					a2 = 0;
					resultArgument = String.valueOf(res);
					cutBinExpr = true;
				}
				return tip2;
			}
			else{
				throw new Report.Error(binExpr, "Invalid type argument for operation * (MUL), / (DEV), % (MOD), + (ADD), - (SUB).");
			}

		}
		else if(binExpr.oper == AST.BinExpr.Oper.EQU || binExpr.oper == AST.BinExpr.Oper.NEQ ||		// TYP:32
			binExpr.oper == AST.BinExpr.Oper.LTH || binExpr.oper == AST.BinExpr.Oper.GTH || 
			binExpr.oper == AST.BinExpr.Oper.LEQ || binExpr.oper == AST.BinExpr.Oper.GEQ){
			
			TYP.Type tip1 = binExpr.fstExpr.accept(this, mode); 
			Boolean constTip1 = TypeResolver.MyIsConst.get(binExpr.fstExpr);
			String argument1 = argument;

			TYP.Type tip2 = binExpr.sndExpr.accept(this, mode);
			Boolean constTip2 = TypeResolver.MyIsConst.get(binExpr.fstExpr);
			String argument2 = argument;

			if(tip1 != null && tip2 != null && pogojTYP32(tip1, tip2) ){	
				return TYP.BoolType.type;
			}
			else{
				throw new Report.Error(binExpr, "Invalid type argument for operation == (EQU), != (NEQ), < (LTH), > (GTH), <= (LEQ), >= (GEQ).");
			}

		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.CallExpr callExpr, Mode mode) {
		if ((callExpr.funExpr != null) || (!compiler.Compiler.devMode()))
			callExpr.funExpr.accept(this, mode);
		if ((callExpr.argExprs != null) || (!compiler.Compiler.devMode()))
			callExpr.argExprs.accept(this, mode);
		return null;
	}

	@Override
	public TYP.Type visit(AST.CastExpr castExpr, Mode mode) {
		TYP.Type tipType = castExpr.type.accept(this, mode);
		TYP.Type tipExpr = castExpr.expr.accept(this, mode);
		
		Boolean constTip1 = TypeResolver.MyIsConst.get(castExpr.expr);
		Boolean addrTip1 = TypeResolver.MyIsAddr.get(castExpr.expr);

		if(!kongruentnost(tipType, TYP.VoidType.type) && !kongruentnost(tipExpr, TYP.VoidType.type)){
			return tipType;
		}
		else{
			throw new Report.Error(castExpr, "Invalid cast operation.");
		}
	}

	@Override
	public TYP.Type visit(AST.CompExpr compExpr, Mode mode) {
		TYP.Type tip = compExpr.recExpr.accept(this, mode);
		return tip;
	}

	@Override
	public TYP.Type visit(AST.NameExpr nameExpr, Mode mode) {
		AST.Defn defn = SemAn.defAt.get(nameExpr);
		TYP.Type tip = defn.type.accept(this, mode);
		return tip;
	}

	@Override
	public TYP.Type visit(AST.PfxExpr pfxExpr, Mode mode) {
		if(pfxExpr.oper == AST.PfxExpr.Oper.ADD || pfxExpr.oper == AST.PfxExpr.Oper.SUB){	// TYP:26
			TYP.Type tip = pfxExpr.subExpr.accept(this, mode);
			Boolean constTip1 = TypeResolver.MyIsConst.get(pfxExpr.subExpr);
			
			if(tip != null && kongruentnost(tip, TYP.IntType.type)){
				return tip;
			}
			else{
				throw new Report.Error(pfxExpr, "Invalid type for sign operation (+, -).");
			}
		}
		else if(pfxExpr.oper == AST.PfxExpr.Oper.NOT){	// TYP:27
			TYP.Type tip = pfxExpr.subExpr.accept(this, mode);
			Boolean constTip1 = TypeResolver.MyIsConst.get(pfxExpr.subExpr);
			if(tip != null && kongruentnost(tip, TYP.BoolType.type)){
				return tip;
			}
			else{
				throw new Report.Error(pfxExpr, "Invalid type for not operation (!).");
			}
		}
		else if(pfxExpr.oper == AST.PfxExpr.Oper.PTR){	// TYP:35
			TYP.Type tip = pfxExpr.subExpr.accept(this, mode);
			Boolean constTip1 = TypeResolver.MyIsAddr.get(pfxExpr.subExpr);
			if(tip != null && tip instanceof TYP.Type && constTip1 == true && !kongruentnost(tip, TYP.VoidType.type)){
				TYP.PtrType ptrTypeResolved = new TYP.PtrType(tip);
				return ptrTypeResolved;
			}
			else{
				throw new Report.Error(pfxExpr, "Invalid type for pointer operation (^p).");
			}
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.SfxExpr sfxExpr, Mode mode) {
		if(sfxExpr.oper == AST.SfxExpr.Oper.PTR){	// TYP:34
			try{
				TYP.Type tip1 = sfxExpr.subExpr.accept(this, mode);
				TYP.PtrType tip = (TYP.PtrType) tip1;
				Boolean constTip1 = TypeResolver.MyIsConst.get(sfxExpr.subExpr);
				if(tip != null && constTip1==false && !kongruentnost(tip, TYP.VoidType.type) /* && FALI POGOJ */ ){
					return tip.baseType;
				}
				else{
					throw new Report.Error(sfxExpr, "Invalid type for pointer operation (p^).");
				}
			} catch(Exception i) {
				throw new Report.Error(sfxExpr, "Variable is not a pointer.");
			}
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.SizeExpr sizeExpr, Mode mode) {
		TYP.Type tip = sizeExpr.type.accept(this, mode);
		if( tip!= null && !kongruentnost(tip, TYP.VoidType.type)){
			return TYP.IntType.type;
		}
		else{
			throw new Report.Error(sizeExpr, "Invalid type for operation sizeof.");
		}
		
	}






	/**
	* Preveri, ali je niz veljavno število elementov za polje.
	* 
	* @param number Niz, ki predstavlja število elementov.
	* @return {@code true}, če je niz veljavno število elementov (pozitivno celo število),
	*         sicer {@code false}.
	*/
	public static boolean IsNumberOfElements(String number){	// validan broj elemenata pogoj za typ:16
		long n = Long.parseLong(number);
		if(0 < n && n<Long.MAX_VALUE){
			return true;
		}
		return false;
	}

	/**
	 * Preveri, ali je izpolnjen pogojTYP32.
	 * @param t1 Tip Type
	 * @param t2 Tip Type
	 * @return {@code true}, če pogojTYP32 resnicen.
	 *         sicer {@code false}.
	 * */ 
	public static boolean pogojTYP32(TYP.Type t1, TYP.Type t2){
		if(!(prilagajanje(t1, t2) || prilagajanje(t2, t1))){
			return false;
		}

		// TYP.Type absT1 = new AST.Type();

		boolean prev1 = kongruentnost(t1, TYP.IntType.type) ||
						kongruentnost(t1, TYP.CharType.type) ||
						kongruentnost(t1, TYP.BoolType.type); //||
						//kongruentnost(t1, new TYP.PtrType(new TYP.Type())) ||
						//kongruentnost(t1, new TYP.FunType());

		boolean prev2 = kongruentnost(t1, TYP.IntType.type) ||
						kongruentnost(t1, TYP.CharType.type) ||
						kongruentnost(t1, TYP.BoolType.type); //||
						//kongruentnost(t1, new TYP.PtrType(new TYP.Type())) ||
						//kongruentnost(t1, new TYP.FunType());

		return prev1 && prev2;	
	}

	/**
	 * Preveri, ali je INT veljaven v nasem jeziku.
	 * 
	 * @param number Stevilo, ki je preverjen, v obliki Stringa
	 * @return {@code true}, če je stevilo veljavno
	 */
	public static boolean isValidInt(String number){
		long n = Long.parseLong(number);
		if(Long.MIN_VALUE <= n && n<Long.MAX_VALUE){
			return true;
		}
		return false;
	}

	/**
	 * Preveri, ali je CHAR veljaven v nasem jeziku.
	 * 
	 * @param str Znak, ki je preverjen, v obliki Stringa
	 * @return {@code true}, če je znak veljaven
	 */
	public static boolean isValidChar(String str){
		char c = str.charAt(0);
		int n = (int) c;
		if(0 <= n && n <= 127){
			return true;
		}
		return false;
	}

	/**
	 * Preveri, ali je BOOL veljaven v nasem jeziku.
	 * 
	 * @param str Bool, ki je preverjen, v obliki Stringa
	 * @return {@code true}, če je Bool veljaven
	 */
	public static boolean isValidBool(String str){
		if(str.equals("true") || str.equals("1")){
			return true;
		}
		if(str.equals("false") || str.equals("0")){
			return true;
		}
		return false;
	}

	/**
	 * Funkcija za preverjanje ekvivalence tipov
	 * @param t1 Tip t1
	 * @param t2 Tip t2
	 * @return {@code true}, če sta tipa ekvivalenta
	 */
	public static boolean kongruentnost(TYP.Type t1, TYP.Type t2){	// EQU:1
		if (t1 == null || t2 == null){
			return false;
		}
		String st1 = t1.toString(); 
		String st2 = t2.toString(); 
		if(st1.equals(st2)){
			return true;
		}

		if((t1 instanceof TYP.BoolType && t2 instanceof TYP.IntType) ||
		   (t2 instanceof TYP.BoolType && t1 instanceof TYP.IntType)){
			return true;
		}
		return false;
	}

	/**
	 * Funkcija za preverjanje tipa in NameType
	 * @param t1 Tip t1
	 * @param nameType Tip NameType
	 * @return {@code true}, če sta ekvivalenta
	 */
	public static boolean kongruentnost(TYP.Type t1, TYP.NameType nameType){	// EQU:2
		if(kongruentnost(t1, nameType.type())){
			return true;
		}
		return false;
	}

	/**
	 * Funkcija za preverjanje ekvivalence dva ArrType
	 * @param arr1 Tip ArrType
	 * @param arr2 Tip ArrType
	 * @return {@code true}, če sta ekvivalenta
	 */
	public static boolean kongruentnost(TYP.ArrType arr1, TYP.ArrType arr2){	// EQU:3
		if(kongruentnost(arr1.elemType, arr2.elemType) && arr1.numElems == arr2.numElems){
			return true;
		}
		return false;
	}

	/**
	 * Funkcija za preverjanje ekvivalence dva PtrType
	 * @param ptr1 Tip PtrType
	 * @param ptr2 Tip PtrType
	 * @return {@code true}, če sta ekvivalenta
	 */
	public static boolean kongruentnost(TYP.PtrType ptr1, TYP.PtrType ptr2){	// EQU:4
		if(kongruentnost(ptr1.baseType, ptr2.baseType)){
			return true;
		}
		return false;
	}

	/**
	 * Funkcija za preverjanje ekvivalence dva StrType
	 * @param str1 Tip StrType
	 * @param str2 Tip StrType
	 * @return {@code true}, če sta ekvivalenta
	 */
	public static boolean kongruentnost(TYP.StrType str1, TYP.StrType str2){	// EQU:5
		if(str1.compTypes.size() != str2.compTypes.size()){				// <-- MOGUCA GRESKA za pristup do compTypes ne znam da li je private
			return false;
		}
		int size = str1.compTypes.size();
		for(int i =0; i<size; i++){
			if(!kongruentnost(str1.compTypes.get(i), str2.compTypes.get(i))){
				return false;
			}
		}
		return true;
	}

	/**
	 * Funkcija za preverjanje ekvivalence dva UniType
	 * @param uni1 Tip UniType
	 * @param uni2 Tip UniType
	 * @return {@code true}, če sta ekvivalenta
	 */
	public static boolean kongruentnost(TYP.UniType uni1, TYP.UniType uni2){	// EQU:6
		if(uni1.compTypes.size() != uni2.compTypes.size()){				// <-- MOGUCA GRESKA za pristup do compTypes ne znam da li je private
			return false;
		}
		int size = uni1.compTypes.size();
		for(int i =0; i<size; i++){
			if(!kongruentnost(uni1.compTypes.get(i), uni2.compTypes.get(i))){
				return false;
			}
		}
		return true;
	}

	/**
	 * Funkcija za preverjanje ekvivalence dva FunType
	 * @param fun1 Tip FunType
	 * @param fun2 Tip FunType
	 * @return {@code true}, če sta ekvivalenta
	 */
	public static boolean kongruentnost(TYP.FunType fun1, TYP.FunType fun2){	// EQU:7
		if(fun1.parTypes.size() != fun2.parTypes.size() || !kongruentnost(fun1.resType, fun2.resType)){
			return false;
		}
		int size = fun1.parTypes.size();
		for(int i =0; i<size; i++){
			if(!kongruentnost(fun1.parTypes.get(i), fun2.parTypes.get(i))){
				return false;
			}
		}
		return true;
	}

	/**
	 * Funkcija za preverjanje prilagajanja tipov
	 * @param t1 Tip FunType
	 * @param t2 Tip FunType
	 * @return {@code true}, če sta prilagodljiva
	 */
	public static boolean prilagajanje(TYP.Type t1, TYP.Type t2){
		if(t1 instanceof TYP.IntType){		// COE:1
			return kongruentnost(t1, t2);
		}
		if(t1 instanceof TYP.CharType){		// COE:2
			return kongruentnost(t1, t2);
		}
		if(t1 instanceof TYP.BoolType){ 	// COE:3
			return kongruentnost(t1, t2);
		}
		if(t1 instanceof TYP.VoidType){		// COE:4
			return kongruentnost(t1, t2);
		}
		return false;
	}

	/**
	 * Funkcija za preverjanje prilagajanja tipov
	 * @param ptr1 Tip PtrType
	 * @param ptr2 Tip PtrType
	 * @return {@code true}, če sta prilagodljiva
	 */
	public static boolean prilagajanje(TYP.PtrType ptr1, TYP.PtrType ptr2){ // COE:5
		return prilagajanje(ptr1.baseType, ptr2.baseType);
	}

	/**
	 * Funkcija za preverjanje prilagajanja tipov
	 * @param arr1 Tip ArrType
	 * @param arr2 Tip ArrType
	 * @return {@code true}, če sta prilagodljiva
	 */
	public static boolean prilagajanje(TYP.ArrType arr1, TYP.ArrType arr2){	// COE:7
		if(prilagajanje(arr1.elemType, arr2.elemType) && arr1.numElems == arr2.numElems){
			return true;
		}
		return false;
	}

	/**
	 * Funkcija za preverjanje prilagajanja tipov
	 * @param str1 Tip StrType
	 * @param str2 Tip StrType
	 * @return {@code true}, če sta prilagodljiva
	 */
	public static boolean prilagajanje(TYP.StrType str1, TYP.StrType str2){	// COE:8
		if(str1.compTypes.size() != str2.compTypes.size()){				// <-- MOGUCA GRESKA za pristup do compTypes ne znam da li je private
			return false;
		}
		int size = str1.compTypes.size();
		for(int i =0; i<size; i++){
			if(!prilagajanje(str1.compTypes.get(i), str2.compTypes.get(i))){
				return false;
			}
		}
		return true;
	}

	/**
	 * Funkcija za preverjanje prilagajanja tipov
	 * @param uni1 Tip UniType
	 * @param uni2 Tip UniType
	 * @return {@code true}, če sta prilagodljiva
	 */
	public static boolean prilagajanje(TYP.UniType uni1, TYP.UniType uni2){	// COE:9
		if(uni1.compTypes.size() != uni2.compTypes.size()){				// <-- MOGUCA GRESKA za pristup do compTypes ne znam da li je private
			return false;
		}
		int size = uni1.compTypes.size();
		for(int i =0; i<size; i++){
			if(!prilagajanje(uni1.compTypes.get(i), uni2.compTypes.get(i))){
				return false;
			}
		}
		return true;
	}

	/**
	 * Funkcija za preverjanje prilagajanja tipov
	 * @param fun1 Tip FunType
	 * @param fun2 Tip FunType
	 * @return {@code true}, če sta prilagodljiva
	 */
	public static boolean prilagajanje(TYP.FunType fun1, TYP.FunType fun2){	// COE:10
		if(fun1.parTypes.size() != fun2.parTypes.size() || !prilagajanje(fun1.resType, fun2.resType)){
			return false;
		}
		int size = fun1.parTypes.size();
		for(int i =0; i<size; i++){
			if(!prilagajanje(fun1.parTypes.get(i), fun2.parTypes.get(i))){
				return false;
			}
		}
		return true;
	}

	/**
	 * Funkcija za preverjanje prilagajanja tipov
	 * @param name1 Tip NameType
	 * @param name2 Tip NameType
	 * @return {@code true}, če sta prilagodljiva
	 */
	public static boolean prilagajanje(TYP.NameType name1, TYP.NameType name2){	// COE:10
		if(name1.name.equals(name2.name) && kongruentnost(name1.type(), name2.type())){
			return true;
		}
		return false;
	}


}
