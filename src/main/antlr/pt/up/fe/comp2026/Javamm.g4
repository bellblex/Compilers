grammar Javamm;

@header {
    package pt.up.fe.comp2026;
}

CLASS : 'class' ;
INT : 'int' ;
STATIC : 'static' ;
RETURN : 'return' ;
PACKAGE: 'package';
IMPORT: 'import';
PUBLIC: 'public';
PRIVATE : 'private';
PROTECTED : 'protected';
EXTENDS: 'extends';
BOOLEAN: 'boolean';
VOID: 'void';
IF: 'if';
ELSE: 'else';
WHILE: 'while';
DO : 'do';
FOR : 'for';
TRUE: 'true';
FALSE: 'false';
THIS : 'this' ;
NEW: 'new';
LENGTH: 'length';

INTEGER : '0' | [1-9][0-9]* ;
ID : [a-zA-Z_$] [a-zA-Z0-9_$]* ;

WS : [ \t\n\r\f]+ -> skip ;

SINGLE_COMMENT: '//' ~[\r\n]*-> skip;
BLOCK_COMMENT : '/*' .*? '*/' -> skip;

program
    : packageDecl importDecl* classNode=classDecl EOF
    ;

importDecl:
    IMPORT path+= ID ('.' path+= ID)+ ';'
;

//package is mandatory
packageDecl
    : PACKAGE path += ID ('.' path +=ID)* ';'
    ;

classDecl
    : CLASS name=ID (EXTENDS superName=ID)?
        '{'
        (varDecl|methodDecl)*
        '}'
    ;

varDecl
    : typeNode = type name=ID ('=' expr)? ';'
    ;

param
    : typeNode = type name=ID
;

type
    : name = INT (isArray='[' ']')?
    | name = BOOLEAN (isArray='[' ']')?
    | name = VOID
    | name = ID (isArray='[' ']')?
    ;

methodDecl locals[boolean isStatic=false]
    : visibility? (STATIC {$isStatic=true;})?
        returnType = type name=ID
        '(' (param (',' param)*)? ')'
        '{' varDecl* stmt* '}'
    ;

visibility
    : PUBLIC    #PublicVisibility
    | PRIVATE   #PrivateVisibility
    | PROTECTED #ProtectedVisibility
    ;

forAssignment
    : var=ID '=' expr
    ;

stmt
    : '{' stmt* '}' #CompoundStmt
    | IF '(' expr ')' stmt (ELSE stmt)? #IfStmt
    | WHILE '(' expr ')' stmt # WhileStmt
    | DO stmt WHILE '(' expr ')' ';' #DoWhileStmt
    | FOR '(' forAssignment? ';' expr? ';' forAssignment? ')' stmt #ForStmt
    | var = ID '=' expr ';' #AssignStmt //
    | var=ID '[' expr ']' '=' expr ';' #ArrayAssignStmt
    | expr ';' #ExprStmt
    | RETURN expr? ';' #ReturnStmt
    ;

expr
    : expr op= '||' expr #BinaryExpr
    | expr op= '&&' expr #BinaryExpr
    | expr op= ('==' | '!=') expr #BinaryExpr
    | expr op= ('<' | '>' | '<=' | '>=') expr #BinaryExpr
    | expr op= ('+' | '-') expr #BinaryExpr //
    | expr op= ('*' | '/' | '%') expr #BinaryExpr //
    | op= ('!' | '+' | '-' | '++' | '--') expr #UnaryExpr
    | expr '.' method=ID '(' (expr (',' expr)*)? ')' #MethodCallExpr
    | expr '.' LENGTH #LengthExpr
    | expr '.' name=ID #MemberAccessExpr
    | expr '[' expr ']' #ArrayAccessExpr
    | '(' expr ')' #ParenExpr
    | NEW INT '[' expr ']' #NewArrayExpr
    | NEW name=ID '(' (expr (',' expr)*)? ')' #NewObjectExpr
    | value=(TRUE | FALSE) #BooleanLiteral
    | value=INTEGER #IntegerLiteral //
    | THIS #ThisExpr
<<<<<<< HEAD
    | method=ID '(' (expr (',' expr)*)? ')' #MethodCallExpr
=======
    | name=ID '(' (expr (',' expr)*)? ')' #ImplicitCallExpr
>>>>>>> origin/calls_extension
    | name=ID #VarRefExpr //
    ;
