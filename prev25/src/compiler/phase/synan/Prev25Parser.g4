parser grammar Prev25Parser;

@header {

	package compiler.phase.synan;
	
	import java.util.*;
	import compiler.common.report.*;
	import compiler.phase.lexan.*;
	import compiler.phase.abstr.*;

}

@members {

	private Location loc(Token tok) { return new Location((LexAn.LocLogToken)tok); }
	private Location loc(Token     tok1, Token     tok2) { return new Location((LexAn.LocLogToken)tok1, (LexAn.LocLogToken)tok2); }
	private Location loc(Token     tok1, Locatable loc2) { return new Location((LexAn.LocLogToken)tok1, loc2); }
	private Location loc(Locatable loc1, Token     tok2) { return new Location(loc1, (LexAn.LocLogToken)tok2); }
	private Location loc(Locatable loc1, Locatable loc2) { return new Location(loc1, loc2); }

}

options{
    tokenVocab=Prev25Lexer;
}

source
	returns[AST.Nodes<AST.FullDefn> ast]
	: defs EOF
	{
		$ast = new AST.Nodes<AST.FullDefn>($defs.ast);
	}
	| errorPR
	;


defs
	returns[List<AST.FullDefn> ast]
	@init {
		// Initialize the list of definitions
		$ast = new ArrayList<AST.FullDefn>();
	}
	: def d=defs
	{
		// Add the first definition (if any)
		if ($def.ast != null) {
			$ast.add($def.ast);
		}
		// Add the remaining definitions (if any)
		if ($d.ast != null) {
			$ast.addAll($d.ast);
		}
	}
	|
	{
		// $ast is already initialized to an empty list
	}
	;

def  
	returns[AST.FullDefn ast]
    : TYP IMENA SIM_EQ t=type   // SYN2
	{
		// Create a TypDefn AST node
        $ast = new AST.TypDefn(loc($TYP, $t.stop), $IMENA.text, $t.ast);
	}
    | VAR IMENA SIM_POINTS type   // SYN3
	{
		// Create a VarDefn AST node
        $ast = new AST.VarDefn(loc($VAR, $type.stop), $IMENA.text, $type.ast);
	}

	| FUN IMENA SIM_ZAGRADA_L params SIM_ZAGRADA_R SIM_POINTS type SIM_EQ stmt_block // SYN5 (with params)
	{
		// Create a DefFunDefn AST node
		$ast = new AST.DefFunDefn(loc($FUN, $stmt_block.stop), $IMENA.text, $params.ast, $type.ast, $stmt_block.ast);
	}
	| FUN IMENA SIM_ZAGRADA_L SIM_ZAGRADA_R SIM_POINTS type SIM_EQ stmt_block // SYN5 (without params)
	{
		// Create a DefFunDefn AST node with empty params
		$ast = new AST.DefFunDefn(loc($FUN, $stmt_block.stop), $IMENA.text, new ArrayList<AST.ParDefn>(), $type.ast, $stmt_block.ast);
	}

	| FUN IMENA SIM_ZAGRADA_L params SIM_ZAGRADA_R SIM_POINTS type // SYN4 (with params)
	{
		// Create an ExtFunDefn AST node
        $ast = new AST.ExtFunDefn(loc($FUN, $type.stop), $IMENA.text, $params.ast, $type.ast);
	}
	| FUN IMENA SIM_ZAGRADA_L SIM_ZAGRADA_R SIM_POINTS type // SYN4 (without params)
	{
		// Create an ExtFunDefn AST node with empty params
        $ast = new AST.ExtFunDefn(loc($FUN, $type.stop), $IMENA.text, new ArrayList<AST.ParDefn>(), $type.ast);
	}
	
    ;

params
	returns[List<AST.ParDefn> ast]
	@init {
		// Initialize the list of parameters
		$ast = new ArrayList<AST.ParDefn>();
	}
	: param p
	{
		// Add the first parameter (if any)
		if ($param.ast != null) {
			$ast.add($param.ast);
		}
		// Add the remaining parameters (if any)
		if ($p.ast != null) {
			$ast.addAll($p.ast);
		}
	}
	;

p
	returns[List<AST.ParDefn> ast]
	@init {
		// Initialize the list of parameters
		$ast = new ArrayList<AST.ParDefn>();
	}
	: SIM_COMA param pp=p
	{
		// Add the current parameter
		if ($param.ast != null) {
			$ast.add($param.ast);
		}
		// Add the remaining parameters (if any)
		if ($pp.ast != null) {
			$ast.addAll($pp.ast);
		}
	}
	| // Empty alternative (no more parameters)
	{
		// $ast is already initialized to an empty list
	}
	;

param
	returns[AST.ParDefn ast]
	: IMENA SIM_POINTS type
	{
		// Create a ParDefn object with the name and type
		$ast = new AST.ParDefn(loc($IMENA, $type.stop), $IMENA.text, $type.ast);
	}
	
	;

stmt_block	// Proveri kad sme da bude null
	returns[List<AST.Stmt> ast]
	@init {
		// Initialize the list of statements
		$ast = new ArrayList<AST.Stmt>();
	}
	: stmt st
	{
		// Add the first statement (if any)
		if ($stmt.ast != null) {
			$ast.add($stmt.ast);
		}
		// Add the remaining statements (if any)
		if ($st.ast != null) {
			$ast.addAll($st.ast);
		}
	}
	
	;

st
	returns[List<AST.Stmt> ast]
	@init {
		// Initialize the list of statements
		$ast = new ArrayList<AST.Stmt>();
	}
	: SIM_COMA stmt stst=st
	{
		// Add the current statement
		if ($stmt.ast != null) {
			$ast.add($stmt.ast);
		}
		// Add the remaining statements (if any)
		if ($stst.ast != null) {
			$ast.addAll($stst.ast);
		}
	}
	| // Empty alternative (no more statements)
	{
		// $ast is already initialized to an empty list
	}
	;
	

stmt
	returns[AST.Stmt ast]
	
	: e1=expr SIM_EQ e2=expr	                // SYN7
	{
		$ast = new AST.AssignStmt(loc($e1.start, $e2.stop), $e1.ast, $e2.ast);
	}
	| RETURN expr                       // SYN8
	{
		// Token token = $ctx.getStart();
		// System.out.println(token.getText());
		$ast = new AST.ReturnStmt(loc($RETURN, $expr.stop), $expr.ast);
	}
	| WHILE expr DO stmt_block END      // SYN9 (with stmt_block)
	{
		$ast = new AST.WhileStmt(loc($WHILE, $END), $expr.ast, $stmt_block.ast);
	}
	| WHILE expr DO END                 // SYN9 (without stmt_block)
	{
		$ast = new AST.WhileStmt(loc($WHILE, $END), $expr.ast, new ArrayList<AST.Stmt>());
	}
	| IF expr THEN ELSE END             // SYN10
	{
		$ast = new AST.IfThenElseStmt(loc($IF, $END), $expr.ast, new ArrayList<AST.Stmt>(), new ArrayList<AST.Stmt>());
	}
	| IF expr THEN stmt_block END       // SYN10 (with stmt_block)
	{
		$ast = new AST.IfThenStmt(loc($IF, $END), $expr.ast, $stmt_block.ast);
	}
	| IF expr THEN END                  // SYN10 (without stmt_block)
	{
		$ast = new AST.IfThenStmt(loc($IF, $END), $expr.ast, new ArrayList<AST.Stmt>());
	}
	| IF expr THEN s1=stmt_block ELSE s2=stmt_block END // SYN11 (with both stmt_blocks)
	{
		$ast = new AST.IfThenElseStmt(loc($IF, $END), $expr.ast, $s1.ast, $s2.ast);
	}
	| IF expr THEN stmt_block ELSE END  // SYN11 (with only THEN stmt_block)
	{
		$ast = new AST.IfThenElseStmt(loc($IF, $END), $expr.ast, $stmt_block.ast, new ArrayList<AST.Stmt>());
	}
	| IF expr THEN ELSE stmt_block END  // SYN11 (with only ELSE stmt_block)
	{
		$ast = new AST.IfThenElseStmt(loc($IF, $END), $expr.ast, new ArrayList<AST.Stmt>(), $stmt_block.ast);
	}
	| IF expr THEN ELSE END             // SYN11 (without stmt_blocks)
	{
		$ast = new AST.IfThenElseStmt(loc($IF, $END), $expr.ast, new ArrayList<AST.Stmt>(), new ArrayList<AST.Stmt>());
	}
	| LET defs IN stmt_block END        // SYN12 (with stmt_block)
	{
		$ast = new AST.LetStmt(loc($LET, $END), $defs.ast, $stmt_block.ast);
	}
	| expr 		                        // SYN6
	{
		$ast = new AST.ExprStmt(loc($expr.start, $expr.stop), $expr.ast);
	}
	| errorST                           // VSE2
	;

type
	returns[AST.Type ast]
	: INT	// SYN13
	{
		$ast = new AST.AtomType(loc($INT), AST.AtomType.Type.INT);
	}
	| CHAR	// SYN14
	{
		$ast = new AST.AtomType(loc($CHAR), AST.AtomType.Type.CHAR);
	}
	| BOOL 	// SYN15
	{
		$ast = new AST.AtomType(loc($BOOL), AST.AtomType.Type.BOOL);
	}
	| VOID	// SYN16
	{
		$ast = new AST.AtomType(loc($VOID), AST.AtomType.Type.VOID);
	}
	| IMENA // SYN17
	{
		$ast = new AST.NameType(loc($IMENA), $IMENA.text);
	}
	| SIM_UGLASTA_L CELOSTEVILSKA_KONSTANTA SIM_UGLASTA_R t=type // SYN18
	{
		$ast = new AST.ArrType(loc($SIM_UGLASTA_L, $t.stop), $t.ast, $CELOSTEVILSKA_KONSTANTA.text);
	}
	| SIM_POWER t=type // SYN19
	{
		$ast = new AST.PtrType(loc($SIM_POWER, $t.stop), $t.ast);
	}

	| SIM_SMALLER pomoc1 SIM_BIGGER // SYN20 (with components)
	{
		List<AST.CompDefn> compList = ($pomoc1.ast != null) ? $pomoc1.ast : new ArrayList<AST.CompDefn>();
		$ast = new AST.StrType(loc($SIM_SMALLER, $SIM_BIGGER), compList);
	}
	// | SIM_SMALLER SIM_BIGGER // SYN20 (without components)
	// {
	// 	// Create an empty structure type
	// 	$ast = new AST.StrType(loc($SIM_SMALLER, $SIM_BIGGER), new ArrayList<>());
	// }

	| SIM_VITICASTA_L pomoc2 SIM_VITICASTA_R // SYN21 (with components)
	{
		List<AST.CompDefn> compList = ($pomoc2.ast != null) ? $pomoc2.ast : new ArrayList<AST.CompDefn>();
		$ast = new AST.UniType(loc($SIM_VITICASTA_L, $SIM_VITICASTA_R), compList);
	}
	// | SIM_VITICASTA_L SIM_VITICASTA_R // SYN21 (without components)
	// {
	// 	// Create an empty union type
	// 	$ast = new AST.UniType(loc($SIM_VITICASTA_L, $SIM_VITICASTA_R), new ArrayList<>());
	// }

	| SIM_ZAGRADA_L pomoc3 SIM_ZAGRADA_R SIM_POINTS t=type // SYN22 (with parameters)
	{
		List<AST.Type> typeList = ($pomoc3.ast != null) ? $pomoc3.ast : new ArrayList<AST.Type>();
		$ast = new AST.FunType(loc($SIM_ZAGRADA_L, $t.stop), typeList, $t.ast);
	}
	| SIM_ZAGRADA_L SIM_ZAGRADA_R SIM_POINTS t=type // SYN22 (without parameters)
	{
		// Create a function type with no parameters
		$ast = new AST.FunType(loc($SIM_ZAGRADA_L, $t.stop), new ArrayList<AST.Type>(), $t.ast);
	}
	| errorTP // VSE1
	;

pomoc1
	returns[List<AST.CompDefn> ast]
	@init {
		// Initialize the list of components
		$ast = new ArrayList<AST.CompDefn>();
	}
	: IMENA SIM_POINTS type p1
	{
		// Add the first component
		$ast.add(new AST.CompDefn(loc($IMENA, $p1.stop), $IMENA.text, $type.ast));
		// Add the remaining components (if any and not null)
		if ($p1.ast != null) {
			$ast.addAll($p1.ast);
		}
	}
	;

p1
	returns[List<AST.CompDefn> ast]
	@init {
		// Initialize the list of components
		$ast = new ArrayList<AST.CompDefn>();
	}
	: SIM_COMA IMENA SIM_POINTS type p1p1=p1
	{
		// Add the current component
		$ast.add(new AST.CompDefn(loc($IMENA, $p1p1.stop), $IMENA.text, $type.ast));
		// Add the remaining components (if any and not null)
		if ($p1p1.ast != null) {
			$ast.addAll($p1p1.ast);
		}
	}
	| // Empty alternative (no components)
	{
		// $ast is already initialized to an empty list
	}
	;

pomoc2
	returns[List<AST.CompDefn> ast]
	@init {
		// Initialize the list of components
		$ast = new ArrayList<AST.CompDefn>();
	}
	: IMENA SIM_POINTS type p2
	{
		// Add the first component
		$ast.add(new AST.CompDefn(loc($IMENA, $p2.stop), $IMENA.text, $type.ast));
		// Add the remaining components (if any and not null)
		if ($p2.ast != null) {
			$ast.addAll($p2.ast);
		}
	}
	;

p2
	returns[List<AST.CompDefn> ast]
	@init {
		// Initialize the list of components
		$ast = new ArrayList<AST.CompDefn>();
	}
	: SIM_COMA IMENA SIM_POINTS type p2p2=p2
	{
		// Add the current component
		$ast.add(new AST.CompDefn(loc($IMENA, $p2p2.stop), $IMENA.text, $type.ast));
		// Add the remaining components (if any and not null)
		if ($p2p2.ast != null) {
			$ast.addAll($p2p2.ast);
		}
	}
	| // Empty alternative (no components)
	{
		// $ast is already initialized to an empty list
	}
	;

pomoc3
	returns[List<AST.Type> ast]
	@init {
		// Initialize the list of types
		$ast = new ArrayList<AST.Type>();
	}
	: type p3
	{
		// Add the first type
		$ast.add($type.ast);
		// Add the remaining types (if any and not null)
		if ($p3.ast != null) {
			$ast.addAll($p3.ast);
		}
	}
	;

p3
	returns[List<AST.Type> ast]
	@init {
		// Initialize the list of types
		$ast = new ArrayList<AST.Type>();
	}
	: SIM_COMA type p3p3=p3
	{
		// Add the current type
		$ast.add($type.ast);
		// Add the remaining types (if any and not null)
		if ($p3p3.ast != null) {
			$ast.addAll($p3p3.ast);
		}
	}
	| // Empty alternative (no types)
	{
		// $ast is already initialized to an empty list
	}
	;
	
	

expr
	returns[AST.Expr ast]
	: e1=expr SIM_UGLASTA_L e2=expr SIM_UGLASTA_R                  	// SYN:31 (E1 { E2 })
	{
		if ($e1.ast == null || $e2.ast == null) {
			throw new Report.Error(loc($e1.start, $e2.stop), "Invalid array access expression.");
		}
		$ast = new AST.ArrExpr(loc($e1.start, $e2.stop), $e1.ast, $e2.ast);
	}
	| e1=expr SIM_ZAGRADA_L exprList SIM_ZAGRADA_R              // SYN:35 (E(E1, E2, ..., En))
	{
		if ($e1.ast == null) {
			throw new Report.Error(loc($e1.start, $e1.stop), "Invalid function call expression.");
		}
		$ast = new AST.CallExpr(loc($e1.start, $SIM_ZAGRADA_R), $e1.ast, $exprList.ast);
	}
	| e1=expr SIM_POINT IMENA									// SYN:32
	{
		if ($e1.ast == null) {
			throw new Report.Error(loc($e1.start, $e1.stop), "Invalid component access expression.");
		}
		$ast = new AST.CompExpr(loc($e1.start, $IMENA), $e1.ast, $IMENA.text);
	}
	| e1=expr SIM_POWER										// SYN:33
	{
		if ($e1.ast == null) {
			throw new Report.Error(loc($e1.start, $SIM_POWER), "Invalid suffix expression.");
		}
		$ast = new AST.SfxExpr(loc($e1.start, $SIM_POWER), AST.SfxExpr.Oper.PTR, $e1.ast);
	}
	| SIM_POWER e1=expr										// SYN:34
	{
		if ($e1.ast == null) {
			throw new Report.Error(loc($SIM_POWER, $e1.stop), "Invalid prefix expression.");
		}
		$ast = new AST.PfxExpr(loc($SIM_POWER, $e1.stop), AST.PfxExpr.Oper.PTR, $e1.ast);
	}
	| SIM_MINUS e1=expr                           				// SYN:29 (-E)
	{
		if ($e1.ast == null) {
			throw new Report.Error(loc($SIM_MINUS, $e1.stop), "Invalid unary minus expression.");
		}
		$ast = new AST.PfxExpr(loc($SIM_MINUS, $e1.stop), AST.PfxExpr.Oper.SUB, $e1.ast);
	}
	| SIM_NOT e1=expr                           				// SYN:29 (!E)
	{
		if ($e1.ast == null) {
			throw new Report.Error(loc($SIM_NOT, $e1.stop), "Invalid unary not expression.");
		}
		$ast = new AST.PfxExpr(loc($SIM_NOT, $e1.stop), AST.PfxExpr.Oper.NOT, $e1.ast);
	}
	| SIM_PLUS e1=expr											// SYN:29 (+E)
	{
		if ($e1.ast == null) {
			throw new Report.Error(loc($SIM_PLUS, $e1.stop), "Invalid unary plus expression.");
		}
		$ast = new AST.PfxExpr(loc($SIM_PLUS, $e1.stop), AST.PfxExpr.Oper.ADD, $e1.ast);
	}
	| e1=expr op=(SIM_MUL | SIM_DEV | SIM_MOD) e2=expr        		// SYN:30 (E1 * E2, E1 / E2, E1 % E2)
	{
		if ($e1.ast == null || $e2.ast == null) {
			throw new Report.Error(loc($e1.start, $e2.stop), "Invalid binary expression.");
		}
		AST.BinExpr.Oper oper = null;
		switch ($op.getType()) {
			case SIM_MUL: oper = AST.BinExpr.Oper.MUL; break;
			case SIM_DEV: oper = AST.BinExpr.Oper.DIV; break;
			case SIM_MOD: oper = AST.BinExpr.Oper.MOD; break;
		}
		$ast = new AST.BinExpr(loc($e1.start, $e2.stop), oper, $e1.ast, $e2.ast);
	}


	| e1=expr op=(SIM_PLUS | SIM_MINUS) e2=expr              		// SYN:30 (E1 + E2, E1 - E2)
	{
		if ($e1.ast == null || $e2.ast == null) {
			throw new Report.Error(loc($e1.start, $e2.stop), "Invalid binary expression.");
		}
		AST.BinExpr.Oper oper = null;
		switch ($op.getType()) {
			case SIM_PLUS: oper = AST.BinExpr.Oper.ADD; break;
			case SIM_MINUS: oper = AST.BinExpr.Oper.SUB; break;
		}
		$ast = new AST.BinExpr(loc($e1.stop, $e2.stop), oper, $e1.ast, $e2.ast);
	}



	| e11=expr1 op=(SIM_EQUAL | SIM_NOT_EQUAL | SIM_SMALLER | SIM_BIGGER | SIM_EQ_SMALLER | SIM_EQ_BIGGER) e12=expr1 // SYN:30 (E1 == E2, E1 != E2, E1 < E2, itd.)
	{
		if ($e11.ast == null || $e12.ast == null) {
			throw new Report.Error(loc($e11.start, $e12.stop), "Invalid binary expression.");
		}
		AST.BinExpr.Oper oper = null;
		switch ($op.getType()) {
			case SIM_EQUAL: oper = AST.BinExpr.Oper.EQU; break;
			case SIM_NOT_EQUAL: oper = AST.BinExpr.Oper.NEQ; break;
			case SIM_SMALLER: oper = AST.BinExpr.Oper.LTH; break;
			case SIM_BIGGER: oper = AST.BinExpr.Oper.GTH; break;
			case SIM_EQ_SMALLER: oper = AST.BinExpr.Oper.LEQ; break;
			case SIM_EQ_BIGGER: oper = AST.BinExpr.Oper.GEQ; break;
		}
		$ast = new AST.BinExpr(loc($e11.start, $e12.stop), oper, $e11.ast, $e12.ast);
	}
	| e1=expr SIM_AND e2=expr                      		        // SYN:30 (E1 & E2)
	{
		if ($e1.ast == null || $e2.ast == null) {
			throw new Report.Error(loc($e1.start, $e2.stop), "Invalid binary expression.");
		}
		$ast = new AST.BinExpr(loc($e1.start, $e2.stop), AST.BinExpr.Oper.AND, $e1.ast, $e2.ast);
	}
	| e1=expr SIM_OR e2=expr                      		        // SYN:30 (E1 | E2)
	{
		if ($e1.ast == null || $e2.ast == null) {
			throw new Report.Error(loc($e1.start, $e2.stop), "Invalid binary expression.");
		}
		$ast = new AST.BinExpr(loc($e1.start, $e2.stop), AST.BinExpr.Oper.OR, $e1.ast, $e2.ast);
	}
	| SIZEOF type                       			        // SYN:36 (sizeof T)
	{
		if ($type.ast == null) {
			throw new Report.Error(loc($SIZEOF, $type.stop), "Invalid sizeof expression.");
		}
		$ast = new AST.SizeExpr(loc($SIZEOF, $type.stop), $type.ast);
	}
	| SIM_VITICASTA_L e1=expr SIM_POINTS type SIM_VITICASTA_R	// SYN:37 {E : T}
	{
		if ($e1.ast == null || $type.ast == null) {
			throw new Report.Error(loc($SIM_VITICASTA_L, $SIM_VITICASTA_R), "Invalid cast expression.");
		}
		$ast = new AST.CastExpr(loc($SIM_VITICASTA_L, $SIM_VITICASTA_R), $type.ast, $e1.ast);
	}
	| SIM_ZAGRADA_L e1=expr SIM_ZAGRADA_R                       	// SYN:38 (E)
	{
		if ($e1.ast == null) {
			throw new Report.Error(loc($SIM_ZAGRADA_L, $SIM_ZAGRADA_R), "Invalid parenthesized expression.");
		}
		$ast = $e1.ast;
	}
	| IMENA                              					// SYN:39 (id)
	{
		$ast = new AST.NameExpr(loc($IMENA), $IMENA.text);
	}
	| CELOSTEVILSKA_KONSTANTA           					// SYN:23 (int)
	{
		$ast = new AST.AtomExpr(loc($CELOSTEVILSKA_KONSTANTA), AST.AtomExpr.Type.INT, $CELOSTEVILSKA_KONSTANTA.text);
	}
	| ZNAKOVNE_KONSTANTE                 					// SYN:24 (char)
	{
		$ast = new AST.AtomExpr(loc($ZNAKOVNE_KONSTANTE), AST.AtomExpr.Type.CHAR, $ZNAKOVNE_KONSTANTE.text);
	}
	| STRING_KONSTANTA                   					// SYN:25 (string)
	{
		$ast = new AST.AtomExpr(loc($STRING_KONSTANTA), AST.AtomExpr.Type.STR, $STRING_KONSTANTA.text);
	}
	| TRUE                               					// SYN:26 (true)
	{
		$ast = new AST.AtomExpr(loc($TRUE), AST.AtomExpr.Type.BOOL, "true");
	}
	| FALSE                              					// SYN:27 (false)
	{
		$ast = new AST.AtomExpr(loc($FALSE), AST.AtomExpr.Type.BOOL, "false");
	}
	| NULL													// SYN:28 (null)
	{
		$ast = new AST.AtomExpr(loc($NULL), AST.AtomExpr.Type.PTR, "null");
	}
	| .
	{
		Token token = $ctx.getStart();
		String text = token.getText();
		int line = token.getLine();
		int column = token.getCharPositionInLine();
		Location location = loc(token);

		if (true) {
			throw new Report.Error(location, "Invalid EXPR: "+ text +", line:" + line + ", column: " + column);
		}
	}
    ;

exprList
	returns[List<AST.Expr> ast]
	@init {
		// Initialize the list of expressions
		$ast = new ArrayList<AST.Expr>();
	}
	: expr exp
	{
		// Add the first expression (if any)
		if ($expr.ast != null) {
			$ast.add($expr.ast);
		}
		// Add the remaining expressions (if any)
		if ($exp.ast != null) {
			$ast.addAll($exp.ast);
		}
	}
	| // Empty alternative (no more expressions)
	{
		// $ast is already initialized to an empty list
	}
	;

exp
	returns[List<AST.Expr> ast]
	@init {
		// Initialize the list of expressions
		$ast = new ArrayList<AST.Expr>();
	}
	: SIM_COMA expr expexp=exp
	{
		// Add the current expression
		if ($expr.ast != null) {
			$ast.add($expr.ast);
		}
		// Add the remaining expressions (if any)
		if ($expexp.ast != null) {
			$ast.addAll($expexp.ast);
		}
	}
	| // Empty alternative (no more expressions)
	{
		// $ast is already initialized to an empty list
	}
	;


errorTP
	: .
	{
		Token token = $ctx.getStart();
		String text = token.getText();
		int line = token.getLine();
		int column = token.getCharPositionInLine();
		Location location = loc(token);

		if (true) {
			throw new Report.Error(location, "Invalid TYPE: "+ text +", line:" + line + ", column: " + column);
		}
	}
    ;

errorST
	: .
	{
		Token token = $ctx.getStart();
		String text = token.getText();
		int line = token.getLine();
		int column = token.getCharPositionInLine();
		Location location = loc(token);

		if (true) {
			throw new Report.Error(location, "Invalid STMT: "+ text +", line:" + line + ", column: " + column);
		}
	}
    ;



errorPR
	: .
	{
		Token token = $ctx.getStart();
		String text = token.getText();
		int line = token.getLine();
		int column = token.getCharPositionInLine();
		Location location = loc(token);

		if (true) {
			throw new Report.Error(location, "Invalid PROG: "+ text +", line:" + line + ", column: " + column);
		}
	}
    ;
	

expr1
	returns[AST.Expr ast]
	: e11=expr1 SIM_UGLASTA_L e12=expr1 SIM_UGLASTA_R                  	// SYN:31 (e11 { e12 })
	{
		if ($e11.ast == null || $e12.ast == null) {
			throw new Report.Error(loc($e11.start, $e12.stop), "Invalid array access expression.");
		}
		$ast = new AST.ArrExpr(loc($e11.start, $e12.stop), $e11.ast, $e12.ast);
	}
	| e11=expr1 SIM_ZAGRADA_L exprList1 SIM_ZAGRADA_R              // SYN:35 (E(e11, e12, ..., En))
	{
		if ($e11.ast == null) {
			throw new Report.Error(loc($e11.start, $e11.stop), "Invalid function call expression.");
		}
		$ast = new AST.CallExpr(loc($e11.start, $SIM_ZAGRADA_R), $e11.ast, $exprList1.ast);
	}
	| e11=expr1 SIM_POINT IMENA									// SYN:32
	{
		if ($e11.ast == null) {
			throw new Report.Error(loc($e11.start, $e11.stop), "Invalid component access expression.");
		}
		$ast = new AST.CompExpr(loc($e11.start, $IMENA), $e11.ast, $IMENA.text);
	}
	| e11=expr1 SIM_POWER										// SYN:33
	{
		if ($e11.ast == null) {
			throw new Report.Error(loc($e11.start, $SIM_POWER), "Invalid suffix expression.");
		}
		$ast = new AST.SfxExpr(loc($e11.start, $SIM_POWER), AST.SfxExpr.Oper.PTR, $e11.ast);
	}
	| SIM_POWER e11=expr1										// SYN:34
	{
		if ($e11.ast == null) {
			throw new Report.Error(loc($SIM_POWER, $e11.stop), "Invalid prefix expression.");
		}
		$ast = new AST.PfxExpr(loc($SIM_POWER, $e11.stop), AST.PfxExpr.Oper.PTR, $e11.ast);
	}
	| SIM_MINUS e11=expr1                           				// SYN:29 (-E)
	{
		if ($e11.ast == null) {
			throw new Report.Error(loc($SIM_MINUS, $e11.stop), "Invalid unary minus expression.");
		}
		$ast = new AST.PfxExpr(loc($SIM_MINUS, $e11.stop), AST.PfxExpr.Oper.SUB, $e11.ast);
	}
	| SIM_NOT e11=expr1                           				// SYN:29 (!E)
	{
		if ($e11.ast == null) {
			throw new Report.Error(loc($SIM_NOT, $e11.stop), "Invalid unary not expression.");
		}
		$ast = new AST.PfxExpr(loc($SIM_NOT, $e11.stop), AST.PfxExpr.Oper.NOT, $e11.ast);
	}
	| SIM_PLUS e11=expr1											// SYN:29 (+E)
	{
		if ($e11.ast == null) {
			throw new Report.Error(loc($SIM_PLUS, $e11.stop), "Invalid unary plus expression.");
		}
		$ast = new AST.PfxExpr(loc($SIM_PLUS, $e11.stop), AST.PfxExpr.Oper.ADD, $e11.ast);
	}
	| e11=expr1 op=(SIM_MUL | SIM_DEV | SIM_MOD) e12=expr1        		// SYN:30 (e11 * e12, e11 / e12, e11 % e12)
	{
		if ($e11.ast == null || $e12.ast == null) {
			throw new Report.Error(loc($e11.start, $e12.stop), "Invalid binary expression.");
		}
		AST.BinExpr.Oper oper = null;
		switch ($op.getType()) {
			case SIM_MUL: oper = AST.BinExpr.Oper.MUL; break;
			case SIM_DEV: oper = AST.BinExpr.Oper.DIV; break;
			case SIM_MOD: oper = AST.BinExpr.Oper.MOD; break;
		}
		$ast = new AST.BinExpr(loc($e11.start, $e12.stop), oper, $e11.ast, $e12.ast);
	}
	
	
	// | e11=expr1 op=SIM_PLUS e12=expr1              		// SYN:30 (e11 + e12, e11 - e12)
	// {
	// 	if ($e11.ast == null || $e12.ast == null) {
	// 		throw new Report.Error(loc($e11.start, $e12.stop), "Invalid binary expression.");
	// 	}
	// 	AST.BinExpr.Oper oper = null;
	// 	oper = AST.BinExpr.Oper.ADD;
	// 	$ast = new AST.BinExpr(loc($e11.start, $e12.stop), oper, $e11.ast, $e12.ast);
	// }
	// | e11=expr1 op=SIM_MINUS e12=expr1              		// SYN:30 (e11 + e12, e11 - e12)
	// {
	// 	if ($e11.ast == null || $e12.ast == null) {
	// 		throw new Report.Error(loc($e11.start, $e12.stop), "Invalid binary expression.");
	// 	}
	// 	AST.BinExpr.Oper oper = null;
	// 	oper = AST.BinExpr.Oper.SUB;
	// 	$ast = new AST.BinExpr(loc($e11.start, $e12.stop), oper, $e11.ast, $e12.ast);
	// }

	| e11=expr1 op1=(SIM_PLUS | SIM_MINUS) e12=expr1              		// SYN:30 (E1 + E2, E1 - E2)
	{
		if ($e11.ast == null || $e12.ast == null) {
			throw new Report.Error(loc($e11.start, $e12.stop), "Invalid binary expression.");
		}
		AST.BinExpr.Oper oper = null;
		switch ($op1.getType()) {
			case SIM_PLUS: oper = AST.BinExpr.Oper.ADD; break;
			case SIM_MINUS: oper = AST.BinExpr.Oper.SUB; break;
		}
		$ast = new AST.BinExpr(loc($e11.stop, $e12.stop), oper, $e11.ast, $e12.ast);
	}
	


	| e11=expr1 SIM_AND e12=expr1                      		        // SYN:30 (e11 & e12)
	{
		if ($e11.ast == null || $e12.ast == null) {
			throw new Report.Error(loc($e11.start, $e12.stop), "Invalid binary expression.");
		}
		$ast = new AST.BinExpr(loc($e11.start, $e12.stop), AST.BinExpr.Oper.AND, $e11.ast, $e12.ast);
	}
	| e11=expr1 SIM_OR e12=expr1                      		        // SYN:30 (e11 | e12)
	{
		if ($e11.ast == null || $e12.ast == null) {
			throw new Report.Error(loc($e11.start, $e12.stop), "Invalid binary expression.");
		}
		$ast = new AST.BinExpr(loc($e11.start, $e12.stop), AST.BinExpr.Oper.OR, $e11.ast, $e12.ast);
	}
	| SIZEOF type                       			        // SYN:36 (sizeof T)
	{
		if ($type.ast == null) {
			throw new Report.Error(loc($SIZEOF, $type.stop), "Invalid sizeof expression.");
		}
		$ast = new AST.SizeExpr(loc($SIZEOF, $type.stop), $type.ast);
	}
	| SIM_VITICASTA_L e11=expr1 SIM_POINTS type SIM_VITICASTA_R	// SYN:37 {E : T}
	{
		if ($e11.ast == null || $type.ast == null) {
			throw new Report.Error(loc($SIM_VITICASTA_L, $SIM_VITICASTA_R), "Invalid cast expression.");
		}
		$ast = new AST.CastExpr(loc($SIM_VITICASTA_L, $SIM_VITICASTA_R), $type.ast, $e11.ast);
	}
	| SIM_ZAGRADA_L e11=expr1 SIM_ZAGRADA_R                       	// SYN:38 (E)
	{
		if ($e11.ast == null) {
			throw new Report.Error(loc($SIM_ZAGRADA_L, $SIM_ZAGRADA_R), "Invalid parenthesized expression.");
		}
		$ast = $e11.ast;
	}
	| IMENA                              					// SYN:39 (id)
	{
		$ast = new AST.NameExpr(loc($IMENA), $IMENA.text);
	}
	| CELOSTEVILSKA_KONSTANTA           					// SYN:23 (int)
	{
		$ast = new AST.AtomExpr(loc($CELOSTEVILSKA_KONSTANTA), AST.AtomExpr.Type.INT, $CELOSTEVILSKA_KONSTANTA.text);
	}
	| ZNAKOVNE_KONSTANTE                 					// SYN:24 (char)
	{
		$ast = new AST.AtomExpr(loc($ZNAKOVNE_KONSTANTE), AST.AtomExpr.Type.CHAR, $ZNAKOVNE_KONSTANTE.text);
	}
	| STRING_KONSTANTA                   					// SYN:25 (string)
	{
		$ast = new AST.AtomExpr(loc($STRING_KONSTANTA), AST.AtomExpr.Type.STR, $STRING_KONSTANTA.text);
	}
	| TRUE                               					// SYN:26 (true)
	{
		$ast = new AST.AtomExpr(loc($TRUE), AST.AtomExpr.Type.BOOL, "true");
	}
	| FALSE                              					// SYN:27 (false)
	{
		$ast = new AST.AtomExpr(loc($FALSE), AST.AtomExpr.Type.BOOL, "false");
	}
	| NULL													// SYN:28 (null)
	{
		$ast = new AST.AtomExpr(loc($NULL), AST.AtomExpr.Type.PTR, "null");
	}
	| .
	{
		Token token = $ctx.getStart();
		String text = token.getText();
		int line = token.getLine();
		int column = token.getCharPositionInLine();
		Location location = loc(token);

		if (true) {
			throw new Report.Error(location, "Invalid EXPR: "+ text +", line:" + line + ", column: " + column);
		}
	}
    ;

exprList1
	returns[List<AST.Expr> ast]
	@init {
		// Initialize the list of expressions
		$ast = new ArrayList<AST.Expr>();
	}
	: expr1 exp1
	{
		// Add the first expression (if any)
		if ($expr1.ast != null) {
			$ast.add($expr1.ast);
		}
		// Add the remaining expressions (if any)
		if ($exp1.ast != null) {
			$ast.addAll($exp1.ast);
		}
	}
	| // Empty alternative (no more expressions)
	{
		// $ast is already initialized to an empty list
	}
	;

exp1
	returns[List<AST.Expr> ast]
	@init {
		// Initialize the list of expressions
		$ast = new ArrayList<AST.Expr>();
	}
	: SIM_COMA expr1 expexp1=exp1
	{
		// Add the current expression
		if ($expr1.ast != null) {
			$ast.add($expr1.ast);
		}
		// Add the remaining expressions (if any)
		if ($expexp1.ast != null) {
			$ast.addAll($expexp1.ast);
		}
	}
	| // Empty alternative (no more expressions)
	{
		// $ast is already initialized to an empty list
	}
	;
