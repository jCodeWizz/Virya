parser grammar ViryaParser;

options { tokenVocab = ViryaLexer; }

file: (functionDeclaration | classDeclaration)*;
statement: functionCall END_STATEMENT | assignment | increase | increaseOne | print | return | if | while | for;

for : FOR PAR_OPEN assignment equalityExpression END_STATEMENT variableAssignment PAR_CLOSE scope;
while : WHILE PAR_OPEN equalityExpression PAR_CLOSE scope;
if : IF PAR_OPEN equalityExpression PAR_CLOSE scope (ELSE scope)?;
print : PRINT PAR_OPEN expression PAR_CLOSE END_STATEMENT;
return : RETURN expression? END_STATEMENT;

functionDeclaration: (type | VOID) IDENTIFIER PAR_OPEN parameters? PAR_CLOSE scope;
classDeclaration: DEFINE IDENTIFIER (INHERIT IDENTIFIER)? SCOPE_OPEN (functionDeclaration | variableDeclaration END_STATEMENT)* SCOPE_CLOSE;

pointer: IDENTIFIER pointerSuffix*;
pointerSuffix: FROM IDENTIFIER | ARR_OPEN expression ARR_CLOSE;

functionPointer: IDENTIFIER | IDENTIFIER FROM IDENTIFIER;
functionCall: functionPointer PAR_OPEN arguments? PAR_CLOSE;

parameters: parameter (SEPERATE parameter)*;
parameter: type IDENTIFIER;

arguments: expression (SEPERATE expression)*;

scope: SCOPE_OPEN statement* SCOPE_CLOSE;

increase : pointer INCREASE expression END_STATEMENT;
increaseOne : pointer INCREASE_ONE END_STATEMENT;

assignment
    : variableDeclaration END_STATEMENT
    | variableAssignment END_STATEMENT
    ;

variableDeclaration : (PUBLIC | PRIVATE)? type IDENTIFIER ASSIGN expression;
variableAssignment : pointer ASSIGN expression;

expression : equalityExpression;

equalityExpression : additiveExpression ((EQUALS | NOT_EQUALS | LARGER | SMALLER | LARGER_EQUALS | SMALLER_EQUALS) additiveExpression)*;

additiveExpression : multiplicativeExpression ((PLUS | MINUS) multiplicativeExpression)*;

multiplicativeExpression : primitiveExpression((MULTIPLY | DIVIDE) primitiveExpression)*;

primitiveExpression
    : NEW type ARR_OPEN expression ARR_CLOSE  #arrayExpression
    | NEW IDENTIFIER PAR_OPEN arguments? PAR_CLOSE  #objectExpression
    | NULL                                          #nullExpression
    | INTEGER_VAL                                   #integerExpression
    | BOOL_VAL                                      #boolExpression
    | functionCall                                  #functionExpression
    | pointer                                       #variableExpression
    | PAR_OPEN expression PAR_CLOSE                 #parExpression
    ;

type
    : INT
    | BOOL
    | type ARR_OPEN ARR_CLOSE
    | IDENTIFIER
    ;