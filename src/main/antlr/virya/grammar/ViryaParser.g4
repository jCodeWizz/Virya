parser grammar ViryaParser;

options { tokenVocab = ViryaLexer; }

file: statement*;
statement: assignment | ifStatement;
ifStatement: IF PAR_OPEN expression PAR_CLOSE scope;
scope: SCOPE_OPEN statement* SCOPE_CLOSE;
expression: INTEGER_VAL;
assignment: (INT | STRING | BOOLEAN)? IDENTIFIER ASSIGN expression END_STATEMENT;