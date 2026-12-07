parser grammar ViryaParser;

options { tokenVocab = ViryaLexer; }

file: statement*;
statement: assignment | print | ifStatement;
ifStatement: IF PAR_OPEN expression PAR_CLOSE scope;
scope: SCOPE_OPEN statement* SCOPE_CLOSE;



print : PRINT PAR_OPEN expression PAR_CLOSE END_STATEMENT;

assignment
    : variableDeclaration
    | variableAssignment
    ;
variableDeclaration : type IDENTIFIER ASSIGN expression END_STATEMENT;
variableAssignment : IDENTIFIER ASSIGN expression END_STATEMENT;
type
    : INT
    | STRING
    | BOOLEAN
    ;
expression
    : INTEGER_VAL                      #IntegerExpression
    | IDENTIFIER                       #VariableExpression
    | expression PLUS expression       #AddExpression
    ;
