parser grammar ViryaParser;

options { tokenVocab = ViryaLexer; }

file: statement*;
statement: assignment | print;

print : PRINT PAR_OPEN expression PAR_CLOSE END_STATEMENT;

functionDeclaration: type IDENTIFIER PAR_OPEN paramaters PAR_CLOSE scope;
paramaters: paramater (SEPERATE paramater)*;
paramater: type IDENTIFIER;
scope: SCOPE_OPEN statement* SCOPE_CLOSE;

assignment
    : variableDeclaration
    | variableAssignment
    ;
variableDeclaration : type IDENTIFIER ASSIGN expression END_STATEMENT;
variableAssignment : IDENTIFIER ASSIGN expression END_STATEMENT;
type
    : INT
    ;
expression
    : INTEGER_VAL                      #IntegerExpression
    | IDENTIFIER                       #VariableExpression
    | expression PLUS expression       #AddExpression
    ;
