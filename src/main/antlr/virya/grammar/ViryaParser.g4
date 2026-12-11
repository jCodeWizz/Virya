parser grammar ViryaParser;

options { tokenVocab = ViryaLexer; }

file: functionDeclaration*;
statement: assignment | print | return;

print : PRINT PAR_OPEN expression PAR_CLOSE END_STATEMENT;
return : RETURN expression END_STATEMENT;

functionDeclaration: type IDENTIFIER PAR_OPEN parameters? PAR_CLOSE scope;

parameters: parameter (SEPERATE parameter)*;
parameter: type IDENTIFIER;

arguments: expression (SEPERATE expression)*;

scope: SCOPE_OPEN statement* SCOPE_CLOSE;

assignment
    : variableDeclaration
    | variableAssignment
    ;
variableDeclaration : type IDENTIFIER ASSIGN expression END_STATEMENT;
variableAssignment : IDENTIFIER ASSIGN expression END_STATEMENT;
type
    : INT
    | BOOL
    ;
expression
    : INTEGER_VAL                                   #IntegerExpression
    | BOOL_VAL                                      #BoolExpression
    | IDENTIFIER PAR_OPEN arguments? PAR_CLOSE      #FunctionExpression
    | IDENTIFIER                                    #VariableExpression
    | expression PLUS expression                    #AddExpression
    ;
