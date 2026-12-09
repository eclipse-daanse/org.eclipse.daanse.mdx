/*
* Copyright (c) 2026 Contributors to the Eclipse Foundation.
*
* This program and the accompanying materials are made
* available under the terms of the Eclipse Public License 2.0
* which is available at https://www.eclipse.org/legal/epl-2.0/
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*   SmartCity Jena - initial
*   Stefan Bischof (bipolis.org) - initial
*/
package org.eclipse.daanse.mdx.parser.nativeparser;

/**
 * The token kinds. The numbers are the ordinals the token types have in the ccc grammar, so an error lists the
 * expected tokens in the same order and with the same names; the gaps are the skipped and comment tokens, which
 * never reach the parser.
 */
final class Kinds {

    static final int EOF = 0;
    static final int AND = 1;
    static final int AS = 2;
    static final int AXIS = 3;
    static final int BEGIN = 4;
    static final int BY = 5;
    static final int CASE = 6;
    static final int CALCULATION = 7;
    static final int CAST = 8;
    static final int CELL = 9;
    static final int CHAPTERS = 10;
    static final int COLUMNS = 11;
    static final int COMMIT = 12;
    static final int CUBE = 13;
    static final int DIMENSION = 14;
    static final int DRILLTHROUGH = 15;
    static final int ELSE = 16;
    static final int EMPTY = 17;
    static final int END = 18;
    static final int EXPLAIN = 19;
    static final int FIRSTROWSET = 20;
    static final int FOR = 21;
    static final int FROM = 22;
    static final int IN = 23;
    static final int IS = 24;
    static final int MATCHES = 25;
    static final int MAXROWS = 26;
    static final int MEMBER = 27;
    static final int MEASURE = 28;
    static final int NON = 29;
    static final int NOT = 30;
    static final int NULL = 31;
    static final int ON = 32;
    static final int OR = 33;
    static final int PAGES = 34;
    static final int PLAN = 35;
    static final int PROPERTIES = 36;
    static final int REFRESH = 37;
    static final int RETURN = 38;
    static final int ROLLBACK = 39;
    static final int ROWS = 40;
    static final int SECTIONS = 41;
    static final int SELECT = 42;
    static final int SET = 43;
    static final int THEN = 44;
    static final int TRAN = 45;
    static final int TRANSACTION = 46;
    static final int UPDATE = 47;
    static final int USE_EQUAL_ALLOCATION = 48;
    static final int USE_EQUAL_INCREMENT = 49;
    static final int USE_WEIGHTED_ALLOCATION = 50;
    static final int USE_WEIGHTED_INCREMENT = 51;
    static final int WHEN = 52;
    static final int WHERE = 53;
    static final int XOR = 54;
    static final int WITH = 55;
    static final int EXISTING = 56;
    static final int LPAREN = 67;
    static final int RPAREN = 68;
    static final int LBRACE = 69;
    static final int RBRACE = 70;
    static final int LBRACKET = 71;
    static final int RBRACKET = 72;
    static final int COMMA = 73;
    static final int SEMICOLON = 74;
    static final int DOT = 75;
    static final int ASTERISK = 76;
    static final int BANG = 77;
    static final int COLON = 78;
    static final int CONCAT = 79;
    static final int EQ = 80;
    static final int GE = 81;
    static final int GT = 82;
    static final int LE = 83;
    static final int LT = 84;
    static final int MINUS = 85;
    static final int NE = 86;
    static final int PLUS = 87;
    static final int SOLIDUS = 88;
    static final int ATSIGN = 89;
    static final int CARET = 90;
    static final int ID = 93;
    static final int QUOTED_ID = 94;
    static final int AMP_QUOTED_ID = 95;
    static final int AMP_UNQUOTED_ID = 96;
    static final int UNSIGNED_INTEGER_LITERAL = 97;
    static final int APPROX_NUMERIC_LITERAL = 98;
    static final int DECIMAL_NUMERIC_LITERAL = 99;
    static final int FLOATING_POINT_LITERAL = 100;
    static final int SINGLE_QUOTED_STRING = 101;
    static final int DOUBLE_QUOTED_STRING = 102;
    static final int INVALID = 104;

    static final int COUNT = 105;

    /** The keywords in the order of their kinds, AND to EXISTING. */
    static final String[] KEYWORDS = { "AND", "AS", "AXIS", "BEGIN", "BY", "CASE", "CALCULATION", "CAST", "CELL",
            "CHAPTERS", "COLUMNS", "COMMIT", "CUBE", "DIMENSION", "DRILLTHROUGH", "ELSE", "EMPTY", "END", "EXPLAIN",
            "FIRSTROWSET", "FOR", "FROM", "IN", "IS", "MATCHES", "MAXROWS", "MEMBER", "MEASURE", "NON", "NOT", "NULL",
            "ON", "OR", "PAGES", "PLAN", "PROPERTIES", "REFRESH", "RETURN", "ROLLBACK", "ROWS", "SECTIONS", "SELECT",
            "SET", "THEN", "TRAN", "TRANSACTION", "UPDATE", "USE_EQUAL_ALLOCATION", "USE_EQUAL_INCREMENT",
            "USE_WEIGHTED_ALLOCATION", "USE_WEIGHTED_INCREMENT", "WHEN", "WHERE", "XOR", "WITH", "EXISTING" };

    private static final String[] NAMES = new String[COUNT];

    static {
        NAMES[EOF] = "EOF";
        for (int i = 0; i < KEYWORDS.length; i++) {
            NAMES[AND + i] = KEYWORDS[i];
        }
        String[] others = { "LPAREN", "RPAREN", "LBRACE", "RBRACE", "LBRACKET", "RBRACKET", "COMMA", "SEMICOLON",
                "DOT", "ASTERISK", "BANG", "COLON", "CONCAT", "EQ", "GE", "GT", "LE", "LT", "MINUS", "NE", "PLUS",
                "SOLIDUS", "ATSIGN", "CARET" };
        for (int i = 0; i < others.length; i++) {
            NAMES[LPAREN + i] = others[i];
        }
        String[] literals = { "ID", "QUOTED_ID", "AMP_QUOTED_ID", "AMP_UNQUOTED_ID", "UNSIGNED_INTEGER_LITERAL",
                "APPROX_NUMERIC_LITERAL", "DECIMAL_NUMERIC_LITERAL", "FLOATING_POINT_LITERAL", "SINGLE_QUOTED_STRING",
                "DOUBLE_QUOTED_STRING" };
        for (int i = 0; i < literals.length; i++) {
            NAMES[ID + i] = literals[i];
        }
        NAMES[INVALID] = "INVALID";
    }

    private Kinds() {
    }

    static String name(int kind) {
        return NAMES[kind];
    }

    /** Whether the kind stands for one fixed text, a keyword or an operator: an error then names no type. */
    static boolean isFixedText(int kind) {
        return kind >= AND && kind <= CARET;
    }

    /** A set of kinds for an error message, as two words of bits. */
    static long[] set(int... kinds) {
        long[] set = new long[2];
        for (int kind : kinds) {
            set[kind >>> 6] |= 1L << kind;
        }
        return set;
    }

    static long[] union(long[] a, int... kinds) {
        long[] set = set(kinds);
        set[0] |= a[0];
        set[1] |= a[1];
        return set;
    }

    static boolean contains(long[] set, int kind) {
        return (set[kind >>> 6] & 1L << kind) != 0;
    }

    static int size(long[] set) {
        return Long.bitCount(set[0]) + Long.bitCount(set[1]);
    }
}
