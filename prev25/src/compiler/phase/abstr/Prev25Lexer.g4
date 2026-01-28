lexer grammar Prev25Lexer;

@header {
	package compiler.phase.lexan;

	import compiler.common.report.*;
}

@members {
    @Override
	public LexAn.LocLogToken nextToken() {
		return (LexAn.LocLogToken) super.nextToken();
	}
}

// WHITESPACE    : [ \n\r]+ -> skip ;
WHITESPACE    : [ \t\r\n]+ -> skip ;

CELOSTEVILSKA_KONSTANTA
    : [0-9]+
    ;

ZNAKOVNE_KONSTANTE
    : '\'' ( DODATEK1 | ASCII1) '\''
    ;

STRING_KONSTANTA
    : '"' ( DODATEK2 | ASCII2 )+ '"'
    ;

fragment DODATEK1
    : '\\\''
	| '\\\\' 
    | '\\0x' X X
	;

fragment ASCII1
    : [\u0020-\u0021\u0023-\u005B\u005D-\u007E] // od 32 do 126 znaka brez ' in /
    ;


fragment DODATEK2
    : '\\"'
	| '\\\\' 
    | '\\0x' X X 
    ;

fragment ASCII2
    : [\u0020-\u0021\u0023-\u002F\u0030-\u005B\u005D-\u007E]  // od 32 do 126 znaka brez " in /
    ;

fragment X 
	: [0-9A-F]
	;


SIM_AND 		: '&';
SIM_OR			: '|';
SIM_EQUAL		: '==';
SIM_NOT_EQUAL	: '!=';
SIM_SMALLER		: '<';
SIM_BIGGER		: '>';
SIM_EQ_SMALLER	: '<=';
SIM_EQ_BIGGER	: '>=';
SIM_MUL			: '*';
SIM_DEV			: '/';
SIM_MOD			: '%';
SIM_PLUS		: '+';
SIM_MINUS	    : '-';
SIM_NOT    		: '!';
SIM_POINT    	: '.';
SIM_POWER    	: '^';
SIM_EQ    		: '=';
SIM_POINTS    	: ':';
SIM_COMA	    : ',';
SIM_VITICASTA_L : '{';
SIM_VITICASTA_R : '}';
SIM_ZAGRADA_L   : '(';
SIM_ZAGRADA_R   : ')';
SIM_UGLASTA_L   : '[';
SIM_UGLASTA_R    : ']';


BOOL	: 'bool';
CHAR 	: 'char';
DO 		: 'do';
ELSE 	: 'else';
END		: 'end';
FALSE 	: 'false';
FUN		: 'fun';
IF		: 'if';
IN		: 'in';
INT		: 'int';
LET		: 'let';
NULL	: 'null';
RETRUN	: 'return';
SIZEOF	: 'sizeof';
THEN	: 'then';
TRUE	: 'true';
TYP		: 'typ';
VAR 	: 'var';
VOID	: 'void';
WHILE	: 'while';

IMENA
	: [a-zA-Z_] [a-zA-Z0-9_]*
	;

KOMENTARJI
    : '#' ~[\r\n]* -> skip ;

NEVELJAVNI_ZNAKI
	: '\'' .
	{ 
		String text = getText();
		int line = getLine();
		int column = getCharPositionInLine();
		Location location = new Location(line, column);

		if (true) {
			throw new Report.Error(location, "Invalid character at line " + line + ", column " + column);
		}
	}
;

NEVELJAVNI_STRING
	: '"' .
	{ 
		String text = getText();
		int line = getLine();
		int column = getCharPositionInLine();
		Location location = new Location(line, column);

		if (true) {
			throw new Report.Error(location, "Invalid string at line " + line + ", column " + column);
		}
	}
;

NEVELJAVNO_IME
	: .
	{ 
		String text = getText();
		int line = getLine();
		int column = getCharPositionInLine();
		Location location = new Location(line, column);

		if (true) {
			throw new Report.Error(location, "Invalid variable name (symbol) " + line + ", column " + column);
		}
	}
;

INVALID_TOKEN
    : . // Match any invalid token
    ;