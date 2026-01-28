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
	: defs EOF
	| errorPR
	;


defs
    : def+	// SYN1
	| errorDE 
    ;

def  
    : TYP IMENA SIM_EQ type   // SYN2
    | VAR IMENA SIM_POINTS type   // SYN3
	| FUN IMENA SIM_ZAGRADA_L (param (SIM_COMA param)*)? SIM_ZAGRADA_R SIM_POINTS type SIM_EQ stmt_block // SYN5
	| FUN IMENA SIM_ZAGRADA_L (param (SIM_COMA param)*)? SIM_ZAGRADA_R SIM_POINTS type // SYN4
	| .
	{
		Token token = $ctx.getStart();
		String text = token.getText();
		int line = token.getLine();
		int column = token.getCharPositionInLine();
		Location location = loc(token);

		if (true) {
			throw new Report.Error(location, "Invalid DEFN: "+ text +", line:" + line + ", column: " + column);
		}
	}
    ;


params
    : param (SIM_COMA param)*
	| errorDE 
    ;

param
    : IMENA SIM_POINTS type
	| errorDE 
    ;

stmt_block
    : stmt (SIM_COMA stmt )*
	| errorDE 
    ;

	

stmt
    : expr 		                        // SYN6

    | expr SIM_EQ expr	                    // SYN7
    | RETRUN expr                       // SYN8
    | WHILE expr DO stmt_block? END      // SYN9

	| IF expr THEN ELSE END 
	| IF expr THEN stmt_block? END  // SYN10
    | IF expr THEN stmt_block? ELSE stmt_block? END // SYN11


    | LET def+ IN stmt_block END        // SYN12
	| errorST //VSE2
    ;


type
	: INT	// SYN13
	| CHAR	// SYN14
	| BOOL 	// SYN15
	| VOID	// SYN16
	| IMENA // SYN17
	| SIM_UGLASTA_L CELOSTEVILSKA_KONSTANTA SIM_UGLASTA_R type // SYN18
	| SIM_POWER type // SYN19
	
    | SIM_SMALLER pomoc1 SIM_BIGGER // SYN20
    | SIM_VITICASTA_L pomoc2 SIM_VITICASTA_R // SYN21
	| SIM_ZAGRADA_L pomoc3? SIM_ZAGRADA_R SIM_POINTS type // SYN22s
	| errorTP // VSE1
	;

pomoc1
	: IMENA SIM_POINTS type (SIM_COMA IMENA SIM_POINTS type )*
	;

pomoc2
	:	IMENA SIM_POINTS type (SIM_COMA IMENA SIM_POINTS type )*
	;

pomoc3
	: type (SIM_COMA type)*
	;
	
	

expr
    : expr SIM_UGLASTA_L expr SIM_UGLASTA_R                  	// SYN:31 (E1 { E2 })
    | expr SIM_ZAGRADA_L (expr (SIM_COMA expr)*)? SIM_ZAGRADA_R // SYN:35 (E(E1, E2, ..., En))
	
	| expr SIM_POINT IMENA										// SYN:32
	| expr SIM_POWER											// SYN:33
	| SIM_POWER expr											// SYN:34


    | SIM_MINUS expr                           					// SYN:29 (-E)
    | SIM_NOT expr                           					// SYN:29 (!E)
	| SIM_PLUS expr												// SYN:29 (+E)
    | expr (SIM_MUL | SIM_DEV | SIM_MOD) expr        			// SYN:30 (E1 * E2, E1 / E2, E1 % E2)
    | expr (SIM_PLUS | SIM_MINUS) expr              		    // SYN:30 (E1 + E2, E1 - E2)
    | expr (SIM_EQUAL | SIM_NOT_EQUAL | SIM_SMALLER | SIM_BIGGER | SIM_EQ_SMALLER | SIM_EQ_BIGGER) expr // SYN:30 (E1 == E2, E1 != E2, E1 < E2, itd.)
    | expr SIM_AND expr                      		        	// SYN:30 (E1 & E2)
    | expr SIM_OR expr                      		         	// SYN:30 (E1 | E2)
    | SIZEOF type                       			       		// SYN:36 (sizeof T)
	| SIM_VITICASTA_L expr SIM_POINTS type SIM_VITICASTA_R		// SYN:37 {E : T}
    | SIM_ZAGRADA_L expr SIM_ZAGRADA_R                       	// SYN:38 (E)
    | IMENA                              						// SYN:39 (id)
    | CELOSTEVILSKA_KONSTANTA           						// SYN:23 (int)
    | ZNAKOVNE_KONSTANTE                 						// SYN:24 (char)
    | STRING_KONSTANTA                   						// SYN:25 (string)
    | TRUE                               						// SYN:26 (true)
    | FALSE                              						// SYN:27 (false)
    | NULL														// SYN:28 (null)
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

errorDE
	: type IMENA IMENA
	| type IMENA
	| FUN IMENA ( IMENA SIM_POINTS type SIM_COMA)* SIM_POINTS VOID
	| NEVELJAVNO_IME
	{
		Token token = $ctx.getStart();
		String text = token.getText();
		int line = token.getLine();
		int column = token.getCharPositionInLine();
		Location location = loc(token);

		if (true) {
			throw new Report.Error(location, "Invalid DEFN: "+ text +", line:" + line + ", column: " + column);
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
	

