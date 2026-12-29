lexer grammar ViryaLexer;

// Types
INT : 'int';
STRING : 'string';
BOOL : 'bool';
VOID : 'void';
NULL : 'null';

// Flow
IF : 'if';
ELSE : 'else';
WHILE : 'while';
FOR : 'for';
ELSEIF : 'else if';
PRINT : 'print';
RETURN : 'return';

// Classes
DEFINE : 'define';
NEW : 'new';
PRIVATE : 'private';
PUBLIC : 'public';

// Thingies
INCREASE : '+=';
INCREASE_ONE : '++';
EQUALS : '==';
NOT_EQUALS : '!=';
LARGER_EQUALS : '>=';
SMALLER_EQUALS : '<=';
LARGER : '>';
SMALLER : '<';
SCOPE_OPEN : '{';
SCOPE_CLOSE : '}';
PAR_OPEN : '(';
PAR_CLOSE : ')';
ARR_OPEN : '[';
ARR_CLOSE : ']';
INHERIT : 'inherit';
FROM : '.';
END_STATEMENT : ';';
ASSIGN : '=';
SEPERATE : ',';
PLUS : '+';
MINUS : '-';
MULTIPLY : '*';
DIVIDE : '/';

// Instant values
BOOL_VAL : 'true' | 'false';
IDENTIFIER : ('a'..'z'|'A'..'Z')+('a'..'z'|'A'..'Z'|'0'..'9')*;
INTEGER_VAL : '0'| ('-')?'1'..'9'('0'..'9')*;
STRING_VAL : '"' .*? '"';

EOL   : [\n];
WS    : [ \t\r\n]+ -> skip ;