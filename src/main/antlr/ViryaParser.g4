parser grammar ViryaParser;

options { tokenVocab = ViryaLexer; }

@header {
package antlr4;
}

file: statement*;
statement: assignment | ifStatement;
ifStatement: IF PAR_OPEN expression PAR_CLOSE scope;
scope: SCOPE_OPEN statement* SCOPE_CLOSE;
expression: INT;
assignment: (INT | STRING | BOOLEAN)? IDENTIFIER ASSIGN expression END_STATEMENT;