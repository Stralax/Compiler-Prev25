package compiler.phase.seman;
//ALO
import java.util.*;

import compiler.common.report.*;
import compiler.phase.abstr.*;

/**
 * Name resolver.
 * 
 * The name resolver connects each node of a abstract syntax tree where a name
 * is used with the node where it is defined. The only exceptions are struct and
 * union component names which are connected with their definitions by the type
 * resolver. The results of the name resolver are stored in
 * {@link compiler.phase.seman.SemAn#defAt}.
 * 
 * @author bostjan.slivnik@fri.uni-lj.si
 */
public class NameResolver implements AST.FullVisitor<Object, NameResolver.Mode> {

	/** Constructs a new name resolver. */
	public NameResolver() {
	}

	/** Two passes of name resolving. */
	public enum Mode {
		/** The first pass: declaring names. */
		DECLARE,
		/** The second pass: resolving names. */
		RESOLVE,
	}

	/** The symbol table. */
	public static SymbTable symbTable = new SymbTable();

	// *** TODO ***

	// ===== SYMBOL TABLE =====

	/**
	 * A symbol table.
	 */
	public static class SymbTable {

		/**
		 * A symbol table record denoting a definition of a name within a certain scope.
		 */
		private class ScopedDefn {

			/** The depth of the scope the definition belongs to. */
			public final int depth;

			/** The definition. */
			public final AST.Defn defn;

			/**
			 * Constructs a new record denoting a definition of a name within a certain
			 * scope.
			 * 
			 * @param depth The depth of the scope the definition belongs to.
			 * @param defn  The definition.
			 */
			public ScopedDefn(int depth, AST.Defn defn) {
				this.depth = depth;
				this.defn = defn;
			}

		}
		

		/**
		 * A mapping of names into lists of records denoting definitions at different
		 * scopes. At each moment during the lifetime of a symbol table, the definition
		 * list corresponding to a particular name contains all definitions that name
		 * within currently active scopes: the definition at the inner most scope is the
		 * first in the list and is visible, the other definitions are hidden.
		 */
		private final HashMap<String, LinkedList<ScopedDefn>> allDefnsOfAllNames;

		/**
		 * The list of scopes. Each scope is represented by a list of names defined
		 * within it.
		 */
		private final LinkedList<LinkedList<String>> scopes;

		/** The depth of the currently active scope. */
		private int currDepth; 

		/** Whether the symbol table can no longer be modified or not. */
		private boolean lock;

		/**
		 * Constructs a new symbol table.
		 */
		public SymbTable() {
			allDefnsOfAllNames = new HashMap<String, LinkedList<ScopedDefn>>();
			scopes = new LinkedList<LinkedList<String>>();
			currDepth = 0;
			lock = false;
			newScope();
		}

		/**
		 * Returns the depth of the currently active scope.
		 * 
		 * @return The depth of the currently active scope.
		 */
		public int currDepth() {
			return currDepth;
		}

		/**
		 * Inserts a new definition of a name within the currently active scope or
		 * throws an exception if this name has already been defined within this scope.
		 * Once the symbol table is locked, any attempt to insert further definitions
		 * results in an internal error.
		 * 
		 * @param name The name.
		 * @param defn The definition.
		 * @throws CannotInsNameException Thrown if this name has already been defined
		 *                                within the currently active scope.
		 */
		public void ins(String name, AST.Defn defn) throws CannotInsNameException {
			if (lock)
				throw new Report.InternalError();

			LinkedList<ScopedDefn> allDefnsOfName = allDefnsOfAllNames.get(name);
			if (allDefnsOfName == null) {
				allDefnsOfName = new LinkedList<ScopedDefn>();
				allDefnsOfAllNames.put(name, allDefnsOfName);
			}

			if (!allDefnsOfName.isEmpty()) {
				ScopedDefn defnOfName = allDefnsOfName.getFirst();
				if (defnOfName.depth == currDepth)
					throw new CannotInsNameException();
			}

			allDefnsOfName.addFirst(new ScopedDefn(currDepth, defn));
			scopes.getFirst().addFirst(name);
		}

		/**
		 * Returns the currently visible definition of the specified name. If no
		 * definition of the name exists within these scopes, an exception is thrown.
		 * 
		 * @param name The name.
		 * @return The definition.
		 * @throws CannotFndNameException Thrown if the name is not defined within the
		 *                                currently active scope or any scope enclosing
		 *                                it.
		 */
		public AST.Defn fnd(String name) throws CannotFndNameException {
			LinkedList<ScopedDefn> allDefnsOfName = allDefnsOfAllNames.get(name);
			if (allDefnsOfName == null)
				throw new CannotFndNameException();

			if (allDefnsOfName.isEmpty())
				throw new CannotFndNameException();

			return allDefnsOfName.getFirst().defn;
		}

		/** Used for selecting the range of scopes. */
		public enum XScopeSelector {
			/** All live scopes. */
			ALL,
			/** Currently active scope. */
			ACT,
		}

		/**
		 * Constructs a new scope within the currently active scope. The newly
		 * constructed scope becomes the currently active scope.
		 */
		public void newScope() {
			if (lock)
				throw new Report.InternalError();

			currDepth++;
			scopes.addFirst(new LinkedList<String>());
		}

		/**
		 * Destroys the currently active scope by removing all definitions belonging to
		 * it from the symbol table. Makes the enclosing scope the currently active
		 * scope.
		 */
		public void oldScope() {
			if (lock)
				throw new Report.InternalError();

			if (currDepth == 0)
				throw new Report.InternalError();

			for (String name : scopes.getFirst()) {
				allDefnsOfAllNames.get(name).removeFirst();
			}
			scopes.removeFirst();
			currDepth--;
		}

		/**
		 * Prevents further modifications of this symbol table.
		 */
		public void lock() {
			lock = true;
		}

		/**
		 * An exception thrown when the name cannot be inserted into a symbol table.
		 */
		@SuppressWarnings("serial")
		public class CannotInsNameException extends Exception {

			/**
			 * Constructs a new exception.
			 */
			private CannotInsNameException() {
			}

		}

		/**
		 * An exception thrown when the name cannot be found in the symbol table.
		 */
		@SuppressWarnings("serial")
		public class CannotFndNameException extends Exception {

			/**
			 * Constructs a new exception.
			 */
			private CannotFndNameException() {
			}

		}

	}




	// NALOGA RESITEV

	@Override
	public Object visit(AST.VarDefn varDef, Mode mode) {
		if(mode == Mode.DECLARE){
			try {
				symbTable.ins(varDef.name, varDef); // Vstavi ime spremenljivke v simbolno tabelo
			} catch (SymbTable.CannotInsNameException e) {
				//  System.out.println("Failed to declare variable: " + varDef.name);
				throw new Report.Error(varDef, "Variable '" + varDef.name + "' is already defined in this scope.");
			}
		}
		else if((mode == Mode.RESOLVE)){
			varDef.type.accept(this, mode);
		}
		return null;
	}

	@Override
	public Object visit(AST.DefFunDefn funDef, Mode mode) {
		if (mode == Mode.DECLARE) {
			try {
				//  System.out.println("Funkcija");
				symbTable.ins(funDef.name, funDef); // Vstavi ime funkcije v simbolno tabelo
				//symbTable.newScope();															// <- PREVERI TO ALI MISLIM DA JE DOBRO
				//for (AST.ParDefn parDef : funDef.pars) {
				//funDef.pars.accept(this, mode); // Vstavi parametre v simbolno tabelo
				//}

				//funDef.stmts.accept(this, mode);

			} catch (SymbTable.CannotInsNameException e) {
				throw new Report.Error(funDef, "Function '" + funDef.name + "' is already defined.");
			}
		} else if (mode == Mode.RESOLVE) {
			//symbTable.newScope();						
			//for (AST.ParDefn parDef : funDef.pars) {
			funDef.pars.accept(this, mode); // Razreši parametre
			funDef.type.accept(this, mode);
			//}
			symbTable.newScope();
			funDef.pars.accept(this, Mode.DECLARE);
			funDef.stmts.accept(this, mode); // Razreši telo funkcije
			symbTable.oldScope();						
		}
		return null;
	}

	@Override
	public Object visit(AST.ExtFunDefn extFunDefn, Mode mode) {
		if (mode == Mode.DECLARE) {
			try {
				symbTable.ins(extFunDefn.name, extFunDefn); // Vstavi ime funkcije v simbolno tabelo
				// symbTable.newScope();	
				// for (AST.ParDefn parDef : extFunDefn.pars) {
				// 	parDef.accept(this, mode); // Razreši parametre
				// }
				// symbTable.oldScope();
			} catch (SymbTable.CannotInsNameException e) {
				throw new Report.Error(extFunDefn, "Function '" + extFunDefn.name + "' is already defined.");
			}
		} else if (mode == Mode.RESOLVE) {
			for (AST.ParDefn parDef : extFunDefn.pars) {
				parDef.accept(this, mode); // Razreši parametre
			}
			extFunDefn.type.accept(this, mode); // Razreši tip
		}
		return null;
	}

	@Override
	public Object visit(AST.ParDefn parDef, Mode mode) {
		if (mode == Mode.DECLARE) {
			try {
				symbTable.ins(parDef.name, parDef); // Vstavi parameter v simbolno tabelo
			} catch (SymbTable.CannotInsNameException e) {
				throw new Report.Error(parDef, "Parameter '" + parDef.name + "' is already defined.");
			}
		}
		else if((mode == Mode.RESOLVE)){
			parDef.type.accept(this, mode);
		}
		return null;
	}

	@Override
	public Object visit(AST.LetStmt letStmt, Mode mode) {
			
		symbTable.newScope(); // Ustvari nov scope za let-in-end blok
		letStmt.defns.accept(this, null); // Obdelaj vsak stavek
		letStmt.stmts.accept(this, mode);
		symbTable.oldScope(); // Zapri scope let-in-end bloka
		return null;
	}

	@Override
	public Object visit(AST.NameExpr nameExpr, Mode mode) {
		//if (mode == Mode.RESOLVE) {
			try {
				AST.Defn defn = symbTable.fnd(nameExpr.name); // Poišči definicijo
				SemAn.defAt.put(nameExpr, defn); // Poveži referenco z definicijo
			} catch (SymbTable.CannotFndNameException e) {
				throw new Report.Error(nameExpr, "Name '" + nameExpr.name + "' is not defined.");
			}
		//}
		return null;
	}

	@Override
	public Object visit(AST.AssignStmt assignStmt, Mode mode) {
		if (mode == Mode.RESOLVE) {
			assignStmt.dstExpr.accept(this, mode); // Razreši cilj prirejanja
			assignStmt.srcExpr.accept(this, mode); // Razreši vir prirejanja
		}
		return null;
	}

	@Override
	public Object visit(AST.IfThenStmt ifThenStmt, Mode mode) {
		if (mode == Mode.RESOLVE) {
			ifThenStmt.condExpr.accept(this, mode); // Razreši pogoj
			ifThenStmt.thenStmt.accept(this, mode); // Razreši then vejo
		}
		return null;
	}

	@Override
	public Object visit(AST.IfThenElseStmt ifThenElseStmt, Mode mode) {
		if (mode == Mode.RESOLVE) {
			ifThenElseStmt.condExpr.accept(this, mode); // Razreši pogoj
			ifThenElseStmt.thenStmt.accept(this, mode); // Razreši then vejo
			ifThenElseStmt.elseStmt.accept(this, mode); // Razreši else vejo
		}
		return null;
	}

	@Override
	public Object visit(AST.WhileStmt whileStmt, Mode mode) {
		if (mode == Mode.RESOLVE) {
			whileStmt.condExpr.accept(this, mode); // Razreši pogoj
			whileStmt.stmts.accept(this, mode); // Razreši telo zanke
		}
		return null;
	}


	@Override
	public Object visit(AST.ReturnStmt returnStmt, Mode mode) {
		if (mode == Mode.RESOLVE) {
			returnStmt.retExpr.accept(this, mode); // Razreši vrnjeno vrednost
		}
		return null;
	}

	@Override
	public Object visit(AST.ExprStmt exprStmt, Mode mode) {
		if (mode == Mode.RESOLVE) {
			exprStmt.expr.accept(this, mode); // Razreši izraz
		}
		return null;
	}

	@Override
	public Object visit(AST.BinExpr binExpr, Mode mode) {
		if (mode == Mode.RESOLVE) {
			binExpr.fstExpr.accept(this, mode); // Razreši prvi izraz
			binExpr.sndExpr.accept(this, mode); // Razreši drugi izraz
		}
		return null;
	}

	@Override
	public Object visit(AST.PfxExpr pfxExpr, Mode mode) {
		if (mode == Mode.RESOLVE) {
			pfxExpr.subExpr.accept(this, mode); // Razreši podizraz
		}
		return null;
	}
	
	@Override
	public Object visit(AST.SfxExpr sfxExpr, Mode mode) {
		if (mode == Mode.RESOLVE) {
			sfxExpr.subExpr.accept(this, mode); // Razreši podizraz
		}
		return null;
	}

	@Override
	public Object visit(AST.CallExpr callExpr, Mode mode) {
		if (mode == Mode.RESOLVE) {
			callExpr.funExpr.accept(this, mode); // Razreši funkcijo
			for (AST.Expr arg : callExpr.argExprs) {
				arg.accept(this, mode); // Razreši argumente
			}
		}
		return null;
	}


	@Override
	public Object visit(AST.ArrExpr arrExpr, Mode mode) {
		if (mode == Mode.RESOLVE) {
			arrExpr.arrExpr.accept(this, mode); // Razreši polje
			arrExpr.idx.accept(this, mode); // Razreši indeks
		}
		return null;
	}

	@Override
	public Object visit(AST.CompExpr compExpr, Mode mode) {
		if (mode == Mode.RESOLVE) {
			compExpr.recExpr.accept(this, mode); // Razreši zapis
		}
		return null;
	}

	@Override
	public Object visit(AST.CastExpr castExpr, Mode mode) {
		if (mode == Mode.RESOLVE) {
			castExpr.expr.accept(this, mode); // Razreši izraz
			castExpr.type.accept(this, mode); // Razreši tip
		}
		return null;
	}

	@Override
	public Object visit(AST.AtomExpr atomExpr, Mode mode) {
		// Atomski izrazi ne potrebujejo razreševanja
		return null;
	}

	@Override
	public Object visit(AST.SizeExpr sizeExpr, Mode mode) {
		if (mode == Mode.RESOLVE) {
			sizeExpr.type.accept(this, mode); // Razreši tip
		}
		return null;
	}

	@Override
	public Object visit(AST.AtomType atomType, Mode mode) {
		// Atomski tipi ne potrebujejo razreševanja
		return null;
	}

	@Override
	public Object visit(AST.ArrType arrType, Mode mode) {
		if (mode == Mode.RESOLVE) {
			arrType.elemType.accept(this, mode); // Razreši tip elementa
		}
		return null;
	}

	@Override
	public Object visit(AST.PtrType ptrType, Mode mode) {
		if (mode == Mode.RESOLVE) {
			ptrType.baseType.accept(this, mode); // Razreši osnovni tip
		}
		return null;
	}

	@Override
	public Object visit(AST.StrType strType, Mode mode) {
		if (mode == Mode.RESOLVE) {
			strType.comps.accept(this, mode); // Razreši komponente
		}
		return null;
	}

	@Override
	public Object visit(AST.UniType uniType, Mode mode) {
		if (mode == Mode.RESOLVE) {
			uniType.comps.accept(this, mode); // Razreši komponente
		}
		return null;
	}

	@Override
	public Object visit(AST.FunType funType, Mode mode) {
		if (mode == Mode.RESOLVE) {
			funType.parTypes.accept(this, mode); // Razreši tipe parametrov
			funType.resType.accept(this, mode); // Razreši tip rezultata
		}
		return null;
	}

	@Override
	public Object visit(AST.NameType nameType, Mode mode) {
		//if (mode == Mode.RESOLVE) {
			try {
				AST.Defn defn = symbTable.fnd(nameType.name); // Poišči definicijo
				SemAn.defAt.put(nameType, defn); // Poveži referenco z definicijo
			} catch (SymbTable.CannotFndNameException e) {
				throw new Report.Error(nameType, "Type '" + nameType.name + "' is not defined.");
			}
		//}
		return null;
	}

	@Override
	public Object visit(AST.TypDefn typDefn, Mode mode) {
		if (mode == Mode.DECLARE) {
			try {
				//  System.out.println("Declaring "+typDefn.name);
				symbTable.ins(typDefn.name, typDefn); // Vstavi ime tipa v simbolno tabelo
			} catch (SymbTable.CannotInsNameException e) {
				throw new Report.Error(typDefn, "Type '" + typDefn.name + "' is already defined.");
			}
		} else if (mode == Mode.RESOLVE) {
			typDefn.type.accept(this, mode); // Razreši tip
		}
		return null;
	}

	@Override
	public Object visit(AST.Nodes<? extends AST.Node> nodes, Mode mode) {
		if (mode == null) {
			for (AST.Node node : nodes) 
				if ((node != null) || (!compiler.Compiler.devMode()))
					node.accept(this, Mode.DECLARE);
			for (AST.Node node : nodes) 
				if ((node != null) || (!compiler.Compiler.devMode()))
					node.accept(this, Mode.RESOLVE);
		} else {
			for (AST.Node node : nodes) 
				if ((node != null) || (!compiler.Compiler.devMode()))
					node.accept(this, mode);
		}
		return null;
	}

}
