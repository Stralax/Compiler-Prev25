package compiler.phase.seman;

import java.util.*;
import java.util.function.*;

import compiler.common.report.*;
import compiler.phase.abstr.*;
import compiler.phase.seman.NewDefTypes;

/**
 * Type resolver.
 * 
 * @author bostjan.slivnik@fri.uni-lj.si
 */
public class TypeResolver implements AST.FullVisitor<TYP.Type, TypeResolver.Mode/*** TODO ***/> {


	/** Constructs a new name resolver. */
	public TypeResolver() {
	}

	/**
	 * Instanca strukturi novih tipov NewDefTypes
	 */
	public NewDefTypes neew = new NewDefTypes();


	/** Attribute specifying whether an expression consists of constants only. */
	public static final Attribute2<Boolean> MyIsConst = new Attribute2<Boolean>();


	/** Attribute specifying whether an expression is addressable or not. */
	public static final Attribute2<Boolean> MyIsAddr = new Attribute2<Boolean>();

	/**
	 * alof
	 * @param <Value> nekaj
	 */
	public static class Attribute2<Value> {

		/** Mapping of nodes to values. */
		private final Vector<Value> mapping;


		/**
		 * Constructs a new attribute.
		 * 
		 */
		public Attribute2() {
			this.mapping = new Vector<Value>();
		}

		/**
		 * Associates a value with the specified abstract syntax tree node.
		 * 
		 * @param node  The specified abstract syntax tree node.
		 * @param value The value.
		 * @return The value.
		 */
		public Value put(final AST.Node node, final Value value) {
			int id = node.id;
			while (id >= mapping.size())
				mapping.setSize(id + 1000);
			mapping.set(id, value);
			return value;
		}

		/**
		 * Returns a value associated with the specified abstract syntax tree node.
		 * 
		 * @param node The specified abstract syntax tree node.
		 * @return The value (or {@code null} if the value is not found).
		 */
		public Value get(final AST.Node node) {
			int id = node.id;
			while (id >= mapping.size())
				return null;
			return mapping.get(id);
		}

	}

	/**TO DO */
	private static HashMap<AST.VarDefn, TYP.Type> varTypes = new HashMap<>();	// MOGUCA NAPAKA

	/**TO DO */
	private Boolean definition = false;

	/**
	 * Za vrnitev ali je AtomExpr CONST
	*/
	private Boolean tipConstAtomExpr = null;

	/**
	 * Za vrnitev ali je AtomExpr ADDR
	*/
	private Boolean tipADDRAtomExpr = null;


	/**
	 * Mode za preverjanje tipov
	 */
	protected enum Mode {
		/** The first pass: resolving types of variables. */
		RESOLVE_VAR_TYPES,
		/** The second pass: resolving types of structure components. */
		RESOLVE_COMP_TYPES,
    }


	@Override
	public TYP.Type visit(AST.Nodes<? extends AST.Node> nodes, Mode mode) {
		if(mode == null){
			for (final AST.Node node : nodes) {
				if (node != null) {
					node.accept(this, Mode.RESOLVE_VAR_TYPES);
				}
			}
			for (final AST.Node node : nodes) {
				if (node != null) {
					node.accept(this, Mode.RESOLVE_COMP_TYPES);
				}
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
	/**
	 * StructureName
	 */
	private String StructureName;

	@Override
	public TYP.Type visit(AST.TypDefn typDefn, Mode mode) {	// TYP:2

		definition = true;

		if(mode == Mode.RESOLVE_VAR_TYPES){

			

			StructureName = typDefn.name;
			TYP.Type tip = typDefn.type.accept(this, mode);

			TYP.NameType nameTip = new TYP.NameType(typDefn.name);
			nameTip.setActType(tip);

			SemAn.isType.put(typDefn, nameTip);
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){

			StructureName = typDefn.name;
			TYP.Type tip = typDefn.type.accept(this, mode);
			if(tip!=null && tip instanceof TYP.Type){

				TYP.NameType nameTip = new TYP.NameType(typDefn.name);
				nameTip.setActType(tip);

				SemAn.isType.put(typDefn, nameTip);
			}
		}

		definition = false;
		return null;

	}

	@Override
	public TYP.Type visit(AST.VarDefn varDefn, Mode mode) {		//	TYP:3
		
		
		if(mode == Mode.RESOLVE_VAR_TYPES){
			definition = true;
			TYP.Type t = varDefn.type.accept(this, mode);
			varTypes.put(varDefn, t);
			SemAn.ofType.put(varDefn, t);
			MyIsConst.put(varDefn, false);
			MyIsAddr.put(varDefn, true);
			definition = false;
			return t;
		
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((varDefn.type != null) || (!compiler.Compiler.devMode()))
				varDefn.type.accept(this, mode);
		
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.DefFunDefn defFunDefn, Mode mode) {	// TYP:4
		
		if(mode == Mode.RESOLVE_VAR_TYPES){
			List<TYP.Type> componentTypes = new ArrayList<>();

			for (AST.ParDefn par : defFunDefn.pars) {
				TYP.Type baseType = par.accept(this, mode);
				componentTypes.add(baseType); 
			}
		
			TYP.Type tip = defFunDefn.type.accept(this, mode);
			TYP.FunType funType = new TYP.FunType(componentTypes, tip);
			SemAn.ofType.put(defFunDefn, funType);

			if ((defFunDefn.stmts != null) || (!compiler.Compiler.devMode()))
				defFunDefn.stmts.accept(this, mode);
			return funType;

		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((defFunDefn.pars != null) || (!compiler.Compiler.devMode()))
				defFunDefn.pars.accept(this, mode);
			if ((defFunDefn.type != null) || (!compiler.Compiler.devMode()))
				defFunDefn.type.accept(this, mode);
			if ((defFunDefn.stmts != null) || (!compiler.Compiler.devMode()))
				defFunDefn.stmts.accept(this, mode);
		}

		return null;
	}

	@Override
	public TYP.Type visit(AST.ExtFunDefn extFunDefn, Mode mode) {
		if(mode == Mode.RESOLVE_VAR_TYPES){
			TYP.Type t = null;
			List<TYP.Type> componentTypes = new ArrayList<>();
			if ((extFunDefn.pars != null) || (!compiler.Compiler.devMode())){
				for(AST.ParDefn par : extFunDefn.pars){
					TYP.Type baseType = par.accept(this, mode);
					componentTypes.add(baseType); 
				}
			}
			if ((extFunDefn.type != null) || (!compiler.Compiler.devMode())){
				t = extFunDefn.type.accept(this, mode);
				TYP.FunType funType = new TYP.FunType(componentTypes, t);
				SemAn.ofType.put(extFunDefn, funType);
			}
			return t;
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.ParDefn parDefn, Mode mode) {



		if(mode == Mode.RESOLVE_VAR_TYPES){
			TYP.Type tip = parDefn.type.accept(this, mode);
			
			SemAn.ofType.put(parDefn, tip);
			// SemAn.isConst.put(parDefn, false);
			// SemAn.isAddr.put(parDefn, true);
			MyIsConst.put(parDefn, false);	// <- Za svaki parametar dodamo
			MyIsAddr.put(parDefn, true);
			return tip;

		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((parDefn.type != null) || (!compiler.Compiler.devMode()))
				parDefn.type.accept(this, mode);
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.CompDefn compDefn, Mode mode) { // del TYP:17

		if(mode == Mode.RESOLVE_VAR_TYPES){
			TYP.Type baseType = compDefn.type.accept(this, mode);


			SemAn.ofType.put(compDefn, baseType);
			//SemAn.isAddr.put(compDefn, true);			// <--- TO NEMA SMISLA ZATO JE ZAKOMENTARISANO
			//SemAn.isConst.put(compDefn, false);
			MyIsConst.put(compDefn, false);
			MyIsAddr.put(compDefn, true);

			return baseType;
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((compDefn.type != null) || (!compiler.Compiler.devMode()))
				compDefn.type.accept(this, mode);
		}
		return null;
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
		if ((assignStmt.dstExpr != null) || (!compiler.Compiler.devMode()))
			assignStmt.dstExpr.accept(this, mode);
		if ((assignStmt.srcExpr != null) || (!compiler.Compiler.devMode()))
			assignStmt.srcExpr.accept(this, mode);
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
		if ((returnStmt.retExpr != null) || (!compiler.Compiler.devMode())){
			TYP.Type t = returnStmt.retExpr.accept(this, mode);
		}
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
	public TYP.Type visit(AST.AtomType atomType, Mode mode) { // TYP:11, TYP:12, TYP:13, TYP:14

		if(mode == Mode.RESOLVE_VAR_TYPES){
		
			if (atomType.type == AST.AtomType.Type.INT) {
				SemAn.isType.put(atomType, TYP.IntType.type);
				return TYP.IntType.type;
			}
			else if(atomType.type == AST.AtomType.Type.CHAR){
				SemAn.isType.put(atomType, TYP.CharType.type);
				return TYP.CharType.type;
			}
			else if(atomType.type == AST.AtomType.Type.BOOL){
				SemAn.isType.put(atomType, TYP.BoolType.type);
				return TYP.BoolType.type;
			}
			else if(atomType.type == AST.AtomType.Type.VOID){
				SemAn.isType.put(atomType, TYP.VoidType.type);
				return TYP.VoidType.type;
			}
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			return null;
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.ArrType arrType, Mode mode) { // TYP:16
		
		if (mode == Mode.RESOLVE_VAR_TYPES) {
			TYP.Type baseType = arrType.elemType.accept(this, mode);
			TYP.ArrType arrTypeResolved = new TYP.ArrType(baseType, Long.parseLong(arrType.numElems));
			SemAn.isType.put(arrType, arrTypeResolved);
			return arrTypeResolved;
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((arrType.elemType != null) || (!compiler.Compiler.devMode()))
				arrType.elemType.accept(this, mode);
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.PtrType ptrType, Mode mode) { // TYP:15

		if (mode == Mode.RESOLVE_VAR_TYPES) {
			// Razreši osnovni tip (baseType)
			TYP.Type baseType = ptrType.baseType.accept(this, mode);
			TYP.PtrType ptrTypeResolved = new TYP.PtrType(baseType);
			SemAn.isType.put(ptrType, ptrTypeResolved);
			return ptrTypeResolved;
    	}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((ptrType.baseType != null) || (!compiler.Compiler.devMode()))
				ptrType.baseType.accept(this, mode);
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.StrType strType, Mode mode) { // TYP:17

		if (mode == Mode.RESOLVE_VAR_TYPES) {

			List<TYP.Type> componentTypes = new ArrayList<>();
			List<String> imena= new ArrayList<>();


			for (AST.CompDefn comp : strType.comps) {
				TYP.Type baseType = comp.accept(this, mode);
				componentTypes.add(baseType); // Dodaj tip komponente v seznam
				imena.add(comp.name);
			}
			// Ustvari nov StrType s seznamom tipov komponent
			TYP.StrType strTypeResolved = new TYP.StrType(componentTypes);
			// Shrani tip strukture v semantični atribut isType
			SemAn.isType.put(strType, strTypeResolved);

			NewDefTypes.Struct s = new NewDefTypes.Struct(StructureName ,imena, componentTypes);
			neew.structures.add(s);

			return strTypeResolved;
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((strType.comps != null) || (!compiler.Compiler.devMode()))
				strType.comps.accept(this, mode);
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.UniType uniType, Mode mode) { // TYP:18
		if (mode == Mode.RESOLVE_VAR_TYPES) {
			List<TYP.Type> componentTypes = new ArrayList<>();
			List<String> imena= new ArrayList<>();
			for (AST.CompDefn comp : uniType.comps) {
				TYP.Type baseType = comp.accept(this, mode);
				componentTypes.add(baseType); // Dodaj tip komponente v seznam
				imena.add(comp.name);
			
			}
			TYP.UniType unionTypeResolved = new TYP.UniType(componentTypes);
			SemAn.isType.put(uniType, unionTypeResolved);
			NewDefTypes.Union u = new NewDefTypes.Union(StructureName ,imena, componentTypes);
			neew.unions.add(u);
			return unionTypeResolved;
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((uniType.comps != null) || (!compiler.Compiler.devMode()))
				uniType.comps.accept(this, mode);
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.FunType funType, Mode mode) {	// TYP:19
		if (mode == Mode.RESOLVE_VAR_TYPES) {
			List<TYP.Type> paramTypes = new ArrayList<>();
			for (AST.Type param : funType.parTypes) {
				TYP.Type baseType = param.accept(this, mode); 
				paramTypes.add(baseType); // Dodaj tip komponente v seznam
			}
			TYP.Type res = funType.resType.accept(this, mode); 
			// Ustvari nov FunType s seznamom tipov komponent
			TYP.FunType funT = new TYP.FunType(paramTypes, res);
			SemAn.isType.put(funType, funT);
			return funT;
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((funType.parTypes != null) || (!compiler.Compiler.devMode()))
				funType.parTypes.accept(this, mode);
			if ((funType.resType != null) || (!compiler.Compiler.devMode()))
				funType.resType.accept(this, mode);
		}


		return null;
	}

	@Override
	public TYP.Type visit(AST.NameType nameType, Mode mode) {

		if(mode == Mode.RESOLVE_VAR_TYPES){

			if(definition){
				TYP.NameType tip2 = new TYP.NameType(nameType.name);
				SemAn.isType.put(nameType, tip2);
				nameForSearch = nameType.name;
				return tip2;
			}
			else{
				AST.Defn defn = SemAn.defAt.get(nameType);
				TYP.Type tip = defn.type.accept(this, mode);
				SemAn.isType.put(nameType, tip);
				nameForSearch = nameType.name;
				return tip;
			}
			
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			return null;
		}
		return null;
	}

	// ----- Expressions -----

	@Override
	public TYP.Type visit(AST.ArrExpr arrExpr, Mode mode) { // TYP:33
		
		
		if (mode == Mode.RESOLVE_VAR_TYPES) {
			TYP.Type tip1 = arrExpr.arrExpr.accept(this, mode);
			TYP.ArrType tip = (TYP.ArrType) tip1; 
			TYP.Type tipIdx = arrExpr.idx.accept(this, mode);
			//Boolean addressable = SemAn.isAddr.get(arrExpr.arrExpr);
			Boolean addressable = MyIsAddr.get(arrExpr.arrExpr);

			//if(kongruentnost(tipIdx, TYP.IntType.type) && addressable){
				SemAn.ofType.put(arrExpr, tip.elemType);
				SemAn.isConst.put(arrExpr, false);
				SemAn.isAddr.put(arrExpr, true);
				MyIsConst.put(arrExpr, false);
				MyIsAddr.put(arrExpr, true);
				return tip.elemType;
			//}
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((arrExpr.arrExpr != null) || (!compiler.Compiler.devMode()))
				arrExpr.arrExpr.accept(this, mode);
			if ((arrExpr.idx != null) || (!compiler.Compiler.devMode()))
				arrExpr.idx.accept(this, mode);
		}
		
		return null;
	}

	@Override
	public TYP.Type visit(AST.AtomExpr atomExpr, Mode mode) {
		if (mode == Mode.RESOLVE_VAR_TYPES) {
			if(atomExpr.type == AST.AtomExpr.Type.INT){			// TYP:20
				SemAn.ofType.put(atomExpr, TYP.IntType.type);
				SemAn.isConst.put(atomExpr, true);
				SemAn.isAddr.put(atomExpr, false);
				
				MyIsConst.put(atomExpr, true);
				MyIsAddr.put(atomExpr, false);
				return TYP.IntType.type;
			}
			else if(atomExpr.type == AST.AtomExpr.Type.CHAR){	// TYP:21
				SemAn.ofType.put(atomExpr, TYP.CharType.type);
				SemAn.isConst.put(atomExpr, true);
				SemAn.isAddr.put(atomExpr, false);
				
				MyIsConst.put(atomExpr, true);
				MyIsAddr.put(atomExpr, false);
				return TYP.CharType.type;
			}
			else if(atomExpr.type == AST.AtomExpr.Type.BOOL){ // TYP:22 i TYP:23
				SemAn.ofType.put(atomExpr, TYP.BoolType.type);
				SemAn.isConst.put(atomExpr, true);
				SemAn.isAddr.put(atomExpr, false);
			
				MyIsConst.put(atomExpr, true);
				MyIsAddr.put(atomExpr, false);
				return TYP.BoolType.type;
			}
			else if(atomExpr.type == AST.AtomExpr.Type.STR){ // TYP:22 i TYP:23

				TYP.PtrType ptrTypeResolved = new TYP.PtrType(TYP.CharType.type);
				SemAn.ofType.put(atomExpr, ptrTypeResolved);
				SemAn.isConst.put(atomExpr, true);
				SemAn.isAddr.put(atomExpr, false);

				MyIsConst.put(atomExpr, true);
				MyIsAddr.put(atomExpr, false);
				return ptrTypeResolved;
			}
			else if(atomExpr.type == AST.AtomExpr.Type.PTR){ // TYP:22 i TYP:23

				TYP.PtrType ptrTypeResolved = new TYP.PtrType(TYP.VoidType.type);
				SemAn.ofType.put(atomExpr, ptrTypeResolved);
				SemAn.isConst.put(atomExpr, true);
				SemAn.isAddr.put(atomExpr, false);
			
				MyIsConst.put(atomExpr, true);
				MyIsAddr.put(atomExpr, false);
				return ptrTypeResolved;
			}

		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			return null;
		}
		return null;
	}

	@Override
	public TYP.Type visit(AST.BinExpr binExpr, Mode mode) {
		
		if(mode == Mode.RESOLVE_VAR_TYPES){
			if(binExpr.oper == AST.BinExpr.Oper.OR || binExpr.oper == AST.BinExpr.Oper.AND){	
				TYP.Type tip1 = binExpr.fstExpr.accept(this, mode); 
				//Boolean constTip1 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null; // Razmisli da li tu treba da javljamo gresku
				// Boolean constTip1 = SemAn.isConst.get(binExpr.fstExpr);
				Boolean constTip1 = MyIsConst.get(binExpr.fstExpr);
				TYP.Type tip2 = binExpr.sndExpr.accept(this, mode);
				//Boolean constTip2 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null;
				// Boolean constTip2 = SemAn.isConst.get(binExpr.sndExpr);
				Boolean constTip2 = MyIsConst.get(binExpr.sndExpr);
				boolean isConst = (constTip1 != null ? constTip1 : false) && 
                         (constTip2 != null ? constTip2 : false);


				if(tip1 != null && tip2 != null && TypeChecker.kongruentnost(tip1, TYP.BoolType.type) && TypeChecker.kongruentnost(tip2, TYP.BoolType.type) && TypeChecker.prilagajanje(tip2, tip1) ){	// TYP:28
					SemAn.ofType.put(binExpr, tip1);	// <- MOGUCA PROMENA ZAMENI TYP.BoolType.type na t1
					SemAn.isConst.put(binExpr, isConst);
					SemAn.isAddr.put(binExpr, false);
					MyIsConst.put(binExpr, isConst);
					MyIsAddr.put(binExpr, false);
					return tip1;
				}
				else if(tip1 != null && tip2 != null && TypeChecker.kongruentnost(tip1, TYP.BoolType.type) && TypeChecker.kongruentnost(tip2, TYP.BoolType.type) && TypeChecker.prilagajanje(tip1, tip2)){		// TYP:29
					SemAn.ofType.put(binExpr, tip2);	// <- MOGUCA PROMENA ZAMENI TYP.BoolType.type na t2
					SemAn.isConst.put(binExpr, isConst);
					SemAn.isAddr.put(binExpr, false);
					MyIsConst.put(binExpr, isConst);
					MyIsAddr.put(binExpr, false);
					return tip2;
				}

			}
			else if(binExpr.oper == AST.BinExpr.Oper.MUL || binExpr.oper == AST.BinExpr.Oper.DIV ||
				binExpr.oper == AST.BinExpr.Oper.MOD || binExpr.oper == AST.BinExpr.Oper.ADD || binExpr.oper == AST.BinExpr.Oper.SUB){
				
				TYP.Type tip1 = binExpr.fstExpr.accept(this, mode); 
				//Boolean constTip1 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null; // Razmisli da li tu treba da javljamo gresku
				//Boolean constTip1 = SemAn.isConst.get(binExpr.fstExpr);
				Boolean constTip1 = MyIsConst.get(binExpr.fstExpr);
				TYP.Type tip2 = binExpr.sndExpr.accept(this, mode);
				//Boolean constTip2 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null;
				//Boolean constTip2 = SemAn.isConst.get(binExpr.sndExpr);
				Boolean constTip2 = MyIsConst.get(binExpr.fstExpr);
				boolean isConst = (constTip1 != null ? constTip1 : false) && 
                         (constTip2 != null ? constTip2 : false);

				if(tip1 != null && tip2 != null && TypeChecker.kongruentnost(tip1, TYP.IntType.type) && TypeChecker.kongruentnost(tip2, TYP.IntType.type) && TypeChecker.prilagajanje(tip2, tip1) ){	// TYP:30
					SemAn.ofType.put(binExpr, tip1);
					SemAn.isConst.put(binExpr, isConst);
					SemAn.isAddr.put(binExpr, false);
					MyIsConst.put(binExpr, isConst);
					MyIsAddr.put(binExpr, false);
					return tip1;
				}
				else if(tip1 != null && tip2 != null && TypeChecker.kongruentnost(tip1, TYP.IntType.type) && TypeChecker.kongruentnost(tip2, TYP.IntType.type) && TypeChecker.prilagajanje(tip1, tip2)){		// TYP:31
					SemAn.ofType.put(binExpr, tip2);
					SemAn.isConst.put(binExpr, isConst);
					SemAn.isAddr.put(binExpr, false);
					MyIsConst.put(binExpr, isConst);
					MyIsAddr.put(binExpr, false);
					return tip2;
				}
			}
			else if(binExpr.oper == AST.BinExpr.Oper.EQU || binExpr.oper == AST.BinExpr.Oper.NEQ ||		// TYP:32
				binExpr.oper == AST.BinExpr.Oper.LTH || binExpr.oper == AST.BinExpr.Oper.GTH || 
				binExpr.oper == AST.BinExpr.Oper.LEQ || binExpr.oper == AST.BinExpr.Oper.GEQ){
				
				TYP.Type tip1 = binExpr.fstExpr.accept(this, mode); 
				//Boolean constTip1 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null; // Razmisli da li tu treba da javljamo gresku
				//Boolean constTip1 = SemAn.isConst.get(binExpr.fstExpr);
				Boolean constTip1 = MyIsConst.get(binExpr.fstExpr);
				TYP.Type tip2 = binExpr.sndExpr.accept(this, mode);
				//Boolean constTip2 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null;
				//Boolean constTip2 = SemAn.isConst.get(binExpr.sndExpr);
				Boolean constTip2 = MyIsConst.get(binExpr.fstExpr);
				boolean isConst = (constTip1 != null ? constTip1 : false) && 
                         (constTip2 != null ? constTip2 : false);

				SemAn.ofType.put(binExpr, TYP.BoolType.type);
				SemAn.isConst.put(binExpr, isConst);
				SemAn.isAddr.put(binExpr, false);
				MyIsConst.put(binExpr, isConst);
				MyIsAddr.put(binExpr, false);
				return TYP.BoolType.type;

			}

		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((binExpr.fstExpr != null) || (!compiler.Compiler.devMode()))
				binExpr.fstExpr.accept(this, mode);
			if ((binExpr.sndExpr != null) || (!compiler.Compiler.devMode()))
				binExpr.sndExpr.accept(this, mode);
		}
		
		
		
		return null;
	}

	@Override
	public TYP.Type visit(AST.CallExpr callExpr, Mode mode) {
		if(mode == Mode.RESOLVE_VAR_TYPES){
			TYP.Type t = null;
			if ((callExpr.funExpr != null) || (!compiler.Compiler.devMode())){
				t = callExpr.funExpr.accept(this, mode);
				SemAn.ofType.put(callExpr, t);
				SemAn.isConst.put(callExpr, false);
				SemAn.isAddr.put(callExpr, false);
				MyIsConst.put(callExpr, false);
				MyIsAddr.put(callExpr, false);
			}
			if ((callExpr.argExprs != null) || (!compiler.Compiler.devMode())){
				callExpr.argExprs.accept(this, mode);
			}
			return t;
		}

		return null;
	}

	@Override
	public TYP.Type visit(AST.CastExpr castExpr, Mode mode) {	// TYP:40
	

		if(mode == Mode.RESOLVE_VAR_TYPES){
			TYP.Type tipType = castExpr.type.accept(this, mode);
			TYP.Type tipExpr = castExpr.expr.accept(this, mode);
			//Boolean constTip1 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null;
			//Boolean addrTip1 = (tipADDRAtomExpr != null) ? tipADDRAtomExpr : null;
			//Boolean constTip1 = SemAn.isConst.get(castExpr.expr);
			//Boolean addrTip1 = SemAn.isAddr.get(castExpr.expr);
			Boolean constTip1 = MyIsConst.get(castExpr.expr);
			Boolean addrTip1 = MyIsAddr.get(castExpr.expr);

			//if(!kongruentnost(tipType, TYP.VoidType.type) && !kongruentnost(tipExpr, TYP.VoidType.type)){
				SemAn.ofType.put(castExpr, tipType);
				SemAn.isConst.put(castExpr, constTip1);
				SemAn.isAddr.put(castExpr, addrTip1);
				MyIsConst.put(castExpr, constTip1);
				MyIsAddr.put(castExpr, addrTip1);
				return tipType;

			//}

		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((castExpr.type != null) || (!compiler.Compiler.devMode()))
				castExpr.type.accept(this, mode);
			if ((castExpr.expr != null) || (!compiler.Compiler.devMode()))
				castExpr.expr.accept(this, mode);
		}

		return null;
	}

	/**
	 * nameForSearch
	 */
	String nameForSearch;

	/**
	 * Skoki .nekaj za strukture
	 */
	int skoki = 0;

	@Override
	public TYP.Type visit(AST.CompExpr compExpr, Mode mode) {
		if (mode == Mode.RESOLVE_VAR_TYPES) {
			// Resolve the base expression (e.g., 'r' in 'r.comp1.c')
			TYP.Type baseType = compExpr.recExpr.accept(this, mode);
			
			// Handle the component access
			return resolveComponent(baseType, compExpr.name, compExpr);
		}
		else if (mode == Mode.RESOLVE_COMP_TYPES) {
			if (compExpr.recExpr != null) {
				compExpr.recExpr.accept(this, mode);
			}
		}
		return null;
	}

/**
 * Resolves a component access, handling nested structures
 * @param currentType currentType
 * @param componentName componentName
 * @param compExpr compExprs
 * @return {@code TYP.Type}, tip
 */
private TYP.Type resolveComponent(TYP.Type currentType, String componentName, AST.CompExpr compExpr) {
    // Handle named types (typedefs)
    if (currentType instanceof TYP.NameType) {
        currentType = ((TYP.NameType)currentType).type();
    }

    // Handle structure types
    if (currentType instanceof TYP.StrType) {
        TYP.StrType strType = (TYP.StrType)currentType;
        
        // Search for component in the structure
		for(int j=0;j<neew.structures.size();j++){
			for (int i = 0; i < neew.structures.get(j).names.size(); i++) {
				if (neew.structures.get(j).names.get(i).equals(componentName)) {
					TYP.Type componentType = strType.compTypes.get(i);
					
					// Set semantic attributes
					setComponentAttributes(compExpr, componentType);
					return componentType;
				}
			}
		}
        
        throw new Report.Error(compExpr, 
            "Component '" + componentName + "' not found in structure");
    }
    // Handle unions similarly if needed
    else if (currentType instanceof TYP.UniType) {
        TYP.UniType strType = (TYP.UniType)currentType;

		// Search for component in the structure
		for(int j=0;j<neew.unions.size();j++){
			for (int i = 0; i < neew.unions.get(j).names.size(); i++) {
				if (neew.unions.get(j).names.get(i).equals(componentName)) {
					TYP.Type componentType = strType.compTypes.get(i);
					
					// Set semantic attributes
					setComponentAttributes(compExpr, componentType);
					return componentType;
				}
			}
		}
        
        throw new Report.Error(compExpr, 
            "Component '" + componentName + "' not found in union");
    }
    
    throw new Report.Error(compExpr,
        "Cannot access component '" + componentName + "' of non-structure type: " + currentType);
}

/**
 * Nastavitev komponenti strukture
 * @param compExpr compExpr
 * @param componentType componentType
 */
private void setComponentAttributes(AST.CompExpr compExpr, TYP.Type componentType) {
    SemAn.ofType.put(compExpr, componentType);
    SemAn.isConst.put(compExpr, false);
    SemAn.isAddr.put(compExpr, true);
    MyIsConst.put(compExpr, false);
    MyIsAddr.put(compExpr, true);
}

	/**
	 * dupliSkok
	 */
	private boolean dupliSkok;

	@Override
	public TYP.Type visit(AST.NameExpr nameExpr, Mode mode) {
		
		if(mode == Mode.RESOLVE_VAR_TYPES){
			AST.Defn defn = SemAn.defAt.get(nameExpr);
			
			TYP.Type tip2 = null; //-----------------POPRAVI-------------------------varTypes.get(defn);
			//System.out.println(tip2);
			if(tip2 != null){
				nameForSearch = nameExpr.name;
				SemAn.ofType.put(nameExpr, tip2);
				SemAn.isConst.put(nameExpr, false);
				SemAn.isAddr.put(nameExpr, true);
				tipConstAtomExpr = false;
				tipADDRAtomExpr = true;
				MyIsConst.put(nameExpr, false);
				MyIsAddr.put(nameExpr, true);
				return tip2;
			}
			else{
				TYP.Type tip = defn.type.accept(this, mode);
				nameForSearch = nameExpr.name;
				SemAn.ofType.put(nameExpr, tip);
				SemAn.isConst.put(nameExpr, false);
				SemAn.isAddr.put(nameExpr, true);
				tipConstAtomExpr = false;
				tipADDRAtomExpr = true;
				MyIsConst.put(nameExpr, false);
				MyIsAddr.put(nameExpr, true);
				return tip;
			}

			
			
		
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			return null;
		}
		
		return null;
	}

	@Override
	public TYP.Type visit(AST.PfxExpr pfxExpr, Mode mode) {
		

		if(mode == Mode.RESOLVE_VAR_TYPES){

			if(pfxExpr.oper == AST.PfxExpr.Oper.ADD || pfxExpr.oper == AST.PfxExpr.Oper.SUB){	// TYP:26
				TYP.Type tip = pfxExpr.subExpr.accept(this, mode);
				//Boolean constTip1 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null;
				//Boolean constTip1 = SemAn.isConst.get(pfxExpr.subExpr);
				Boolean constTip1 = MyIsConst.get(pfxExpr.subExpr);
				
				//if(tip != null && kongruentnost(tip, TYP.IntType.type)){
					SemAn.ofType.put(pfxExpr, tip);
					SemAn.isConst.put(pfxExpr, constTip1);
					SemAn.isAddr.put(pfxExpr, false);
					MyIsConst.put(pfxExpr, constTip1);
					MyIsAddr.put(pfxExpr, false);
					return tip;
				/*}
				else{
					throw new Report.Error(pfxExpr, "Invalid PfxExpr type for {+, -}: ");
				}*/
			}
			else if(pfxExpr.oper == AST.PfxExpr.Oper.NOT){	// TYP:27
				TYP.Type tip = pfxExpr.subExpr.accept(this, mode);
				//Boolean constTip1 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null;
				//Boolean constTip1 = SemAn.isConst.get(pfxExpr.subExpr);
				Boolean constTip1 = MyIsConst.get(pfxExpr.subExpr);
				//if(tip != null && kongruentnost(tip, TYP.BoolType.type)){
					SemAn.ofType.put(pfxExpr, tip);
					SemAn.isConst.put(pfxExpr, constTip1);
					SemAn.isAddr.put(pfxExpr, false);
					MyIsConst.put(pfxExpr, constTip1);
					MyIsAddr.put(pfxExpr, false);
					return tip;
				/*}
				else{
					throw new Report.Error(pfxExpr, "Invalid PfxExpr type for {!}: ");
				}*/
			}
			else if(pfxExpr.oper == AST.PfxExpr.Oper.PTR){	// TYP:35
				TYP.Type tip = pfxExpr.subExpr.accept(this, mode);
				//Boolean constTip1 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null;
				// Boolean constTip1 = SemAn.isConst.get(pfxExpr.subExpr);
				Boolean constTip1 = MyIsAddr.get(pfxExpr.subExpr);
				
				//if(tip != null && tip instanceof TYP.Type && constTip1 == true && !kongruentnost(tip, TYP.VoidType.type)){
					
					TYP.PtrType ptrTypeResolved = new TYP.PtrType(tip);

					SemAn.ofType.put(pfxExpr, ptrTypeResolved);
					SemAn.isConst.put(pfxExpr, false);
					SemAn.isAddr.put(pfxExpr, false);
					MyIsConst.put(pfxExpr, false);
					MyIsAddr.put(pfxExpr, false);
					return ptrTypeResolved;
				//}
				// else{
				// 	throw new Report.Error(pfxExpr, "Invalid PfxExpr type for {^pointer}: ");
				// }
			}

		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((pfxExpr.subExpr != null) || (!compiler.Compiler.devMode()))
				pfxExpr.subExpr.accept(this, mode);
		}

		return null;
	}

	@Override
	public TYP.Type visit(AST.SfxExpr sfxExpr, Mode mode) {
		

		if(mode == Mode.RESOLVE_VAR_TYPES){
			if(sfxExpr.oper == AST.SfxExpr.Oper.PTR){	// TYP:34
				try{
					TYP.Type tip1 = sfxExpr.subExpr.accept(this, mode);
					TYP.PtrType tip = (TYP.PtrType) tip1;
					//Boolean constTip1 = (tipConstAtomExpr != null) ? tipConstAtomExpr : null;
					//Boolean constTip1 = SemAn.isConst.get(sfxExpr.subExpr);
					Boolean constTip1 = MyIsConst.get(sfxExpr.subExpr);
					//System.out.println(constTip1);  // FALI TESTIRANJE ZATO STO OVO MORA NA SPREMENLJIVKU DA SE RADI

					//if(tip != null && constTip1==false && !kongruentnost(tip, TYP.VoidType.type) /* && FALI POGOJ */ ){
						
						SemAn.ofType.put(sfxExpr, tip.baseType);
						SemAn.isConst.put(sfxExpr, false);
						SemAn.isAddr.put(sfxExpr, true);
						MyIsConst.put(sfxExpr, false);
						MyIsAddr.put(sfxExpr, true);
						return tip.baseType;
					//}
				} catch(Exception i) {
					throw new Report.Error(sfxExpr, "SfxExpr is not pointer");
				}
			}

		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((sfxExpr.subExpr != null) || (!compiler.Compiler.devMode()))
			sfxExpr.subExpr.accept(this, mode);
		}


		return null;
	}

	@Override
	public TYP.Type visit(AST.SizeExpr sizeExpr, Mode mode) {			
		if(mode == Mode.RESOLVE_VAR_TYPES){ // TYP:39
			TYP.Type tip = sizeExpr.type.accept(this, mode);
			SemAn.ofType.put(sizeExpr, TYP.IntType.type);
			SemAn.isConst.put(sizeExpr, true);
			SemAn.isAddr.put(sizeExpr, false);
			MyIsConst.put(sizeExpr, true);
			MyIsAddr.put(sizeExpr, false);
			return TYP.IntType.type;
		}
		else if(mode == Mode.RESOLVE_COMP_TYPES){
			if ((sizeExpr.type != null) || (!compiler.Compiler.devMode()))
				sizeExpr.type.accept(this, mode);
		}

		return null;
	}


}
