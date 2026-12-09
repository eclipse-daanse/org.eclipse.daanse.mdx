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

import static org.eclipse.daanse.mdx.parser.nativeparser.Kinds.*;

/**
 * The tokens of a statement, read on demand. A token is no object: the parser sees the next token as
 * {@link #kind}, {@link #start} and {@link #end}, the one after it once asked for ({@link #peek2()}), and the last
 * one it consumed. The lexer takes what the ccc grammar takes: the longest match, a keyword before a name of the
 * same length, keywords in ASCII letters of either case, comments that run to the end of the text when they are
 * not closed, and a run of characters no token begins with as one invalid token.
 */
abstract class Lexer {

    private static final byte WORD = 1;
    private static final byte DIGIT = 2;
    private static final byte SPECIAL = 3;

    /**
     * Per ASCII character: 0 no token begins with it, {@link #WORD}, {@link #DIGIT}, {@link #SPECIAL} (the token
     * depends on what follows), or the kind of the one-character token it always is.
     */
    private static final byte[] ASCII = new byte[128];

    /**
     * The other characters of a name, the same for its first character: the letters of the grammar and the
     * characters CongoCC adds to them for IGNORE_CASE (whose other case is such a letter), as the ccc lexer takes
     * them, checked against it over the whole BMP.
     */
    private static final int[] WORD_RANGES = { 0x00c0, 0x00d6, 0x00d8, 0x00f6, 0x00f8, 0x1fff, 0x2c62, 0x2c66,
            0x2c6d, 0x2c70, 0x2c7e, 0x2c7f, 0x2d00, 0x2d25, 0x2d27, 0x2d27, 0x2d2d, 0x2d2d, 0x3040, 0x318f, 0x3300,
            0x337f, 0x3400, 0x3d2d, 0x4e00, 0x9fff, 0xa64a, 0xa64a, 0xa77d, 0xa77d, 0xa78d, 0xa78d, 0xa7aa, 0xa7ae,
            0xa7b0, 0xa7b2, 0xa7c5, 0xa7c6, 0xa7cb, 0xa7cb, 0xa7dc, 0xa7dc, 0xab70, 0xabbf, 0xf900, 0xfaff };

    private static final long[] WORD_BITS = new long[1024];

    private static final int KEYWORD_SLOTS = 256;
    private static final String[] KEYWORD_TEXT = new String[KEYWORD_SLOTS];
    private static final int[] KEYWORD_HASH = new int[KEYWORD_SLOTS];
    private static final byte[] KEYWORD_KIND = new byte[KEYWORD_SLOTS];
    private static final int MAX_KEYWORD_LENGTH;

    static {
        for (char c = 'a'; c <= 'z'; c++) {
            ASCII[c] = WORD;
            ASCII[c - 'a' + 'A'] = WORD;
        }
        ASCII['_'] = WORD;
        ASCII['$'] = WORD;
        for (char c = '0'; c <= '9'; c++) {
            ASCII[c] = DIGIT;
        }
        for (char c : ".['\"&<>|".toCharArray()) {
            ASCII[c] = SPECIAL;
        }
        ASCII['('] = LPAREN;
        ASCII[')'] = RPAREN;
        ASCII['{'] = LBRACE;
        ASCII['}'] = RBRACE;
        ASCII[']'] = RBRACKET;
        ASCII[','] = COMMA;
        ASCII[';'] = SEMICOLON;
        ASCII['*'] = ASTERISK;
        ASCII['!'] = BANG;
        ASCII[':'] = COLON;
        ASCII['='] = EQ;
        ASCII['@'] = ATSIGN;
        ASCII['+'] = PLUS;
        ASCII['-'] = MINUS;
        ASCII['/'] = SOLIDUS;
        ASCII['^'] = CARET;

        // the ranges as whole 64-bit words, at most two partial ones per range
        for (int i = 0; i < WORD_RANGES.length; i += 2) {
            int from = WORD_RANGES[i];
            int to = WORD_RANGES[i + 1];
            for (int w = from >>> 6; w <= to >>> 6; w++) {
                long bits = -1L;
                if (w == from >>> 6) {
                    bits &= -1L << (from & 63);
                }
                if (w == to >>> 6) {
                    bits &= -1L >>> (63 - (to & 63));
                }
                WORD_BITS[w] |= bits;
            }
        }

        int max = 0;
        for (int i = 0; i < KEYWORDS.length; i++) {
            String keyword = KEYWORDS[i];
            int hash = 0;
            for (int j = 0; j < keyword.length(); j++) {
                hash = 31 * hash + keyword.charAt(j);
            }
            int slot = slot(hash, keyword.length());
            while (KEYWORD_TEXT[slot] != null) {
                slot = (slot + 1) & (KEYWORD_SLOTS - 1);
            }
            KEYWORD_TEXT[slot] = keyword;
            KEYWORD_HASH[slot] = hash;
            KEYWORD_KIND[slot] = (byte) (AND + i);
            max = Math.max(max, keyword.length());
        }
        MAX_KEYWORD_LENGTH = max;
    }

    private static int slot(int hash, int length) {
        int h = hash ^ (hash >>> 11) ^ length;
        return (h ^ (h >>> 5)) & (KEYWORD_SLOTS - 1);
    }

    final String text;
    final int length;

    /** The next token, {@code getToken(1)} of the ccc parser. */
    int kind;
    int start;
    int end;
    /**
     * Of a quoted token 1 if its content has a doubled closing character, else 0; of a word a hash of its
     * characters, the case of ASCII letters folded.
     */
    int info;

    /** The token after it, once looked at; -1 if not. */
    private int kind2 = -1;
    private int start2;
    private int end2;
    private int info2;

    /** The last consumed token; -1 before the first. */
    int prevKind = -1;
    int prevStart;
    int prevEnd;

    /** Where the token {@link #scan(int)} found ends. */
    private int scanEnd;
    /** The {@link #info} of the token {@link #scan(int)} found. */
    private int scanInfo;

    Lexer(String text) {
        this.text = text;
        this.length = text.length();
        lex(0);
    }

    /** Consumes the next token. */
    final void advance() {
        prevKind = kind;
        prevStart = start;
        prevEnd = end;
        if (kind2 < 0) {
            lex(end);
            return;
        }
        kind = kind2;
        start = start2;
        end = end2;
        info = info2;
        kind2 = -1;
    }

    /** The kind of the token after the next one. */
    final int peek2() {
        if (kind2 < 0) {
            int k = kind;
            int s = start;
            int e = end;
            int i = info;
            lex(e);
            kind2 = kind;
            start2 = start;
            end2 = end;
            info2 = info;
            kind = k;
            start = s;
            end = e;
            info = i;
        }
        return kind2;
    }

    /**
     * The kind of the first token after the next one that is no plain name, without consuming anything: for
     * CREATE [SESSION] [CALCULATED] MEMBER, where the words are names.
     */
    final int kindAfterNames() {
        int k = kind;
        int s = start;
        int e = end;
        int i = info;
        int pos = e;
        int found;
        do {
            lex(pos);
            found = kind;
            pos = end;
        } while (found == ID);
        kind = k;
        start = s;
        end = e;
        info = i;
        return found;
    }

    /** The text of the next token. */
    final String image() {
        return text.substring(start, end);
    }

    /** The next token is the name {@code word}, in any case: a word that is no token, e.g. CREATE. */
    final boolean isWord(String word) {
        return kind == ID && end - start == word.length() && text.regionMatches(true, start, word, 0, word.length());
    }

    /** The token after the next one is the name {@code word}. */
    final boolean isWord2(String word) {
        return peek2() == ID && end2 - start2 == word.length()
                && text.regionMatches(true, start2, word, 0, word.length());
    }

    /** Lexes the token at or after {@code pos} into kind, start and end. */
    private void lex(int pos) {
        final String s = text;
        final int len = length;
        for (;;) {
            if (pos >= len) {
                kind = EOF;
                start = len;
                end = len;
                return;
            }
            char c = s.charAt(pos);
            if (c == ' ' || c == '\n' || c == '\t' || c == '\r' || c == '\f') {
                pos++;
                continue;
            }
            if ((c == '/' || c == '-') && pos + 1 < len) {
                char d = s.charAt(pos + 1);
                int after = -1;
                if (d == c) {
                    after = lineCommentEnd(pos + 2);
                } else if (c == '/' && d == '*') {
                    // "/**" and one more character that is no "/" opens a comment of its own, closed only after it
                    boolean formal = pos + 3 < len && s.charAt(pos + 2) == '*' && s.charAt(pos + 3) != '/';
                    int from = formal ? pos + 4 : pos + 2;
                    int close = s.indexOf("*/", from);
                    after = close < 0 ? -1 : close + 2;
                } else {
                    break;
                }
                if (after < 0) {
                    // a comment that is not closed runs to the end; the end of the input begins where it begins
                    kind = EOF;
                    start = pos;
                    end = len;
                    return;
                }
                pos = after;
                continue;
            }
            break;
        }
        start = pos;
        int k = scan(pos);
        if (k == INVALID) {
            int p = pos;
            do {
                p += Character.charCount(s.codePointAt(p));
            } while (p < len && !beginsSomething(p));
            scanEnd = p;
        }
        kind = k;
        end = scanEnd;
        info = scanInfo;
    }

    /** After the end of a line comment, or -1 if the text ends first. */
    private int lineCommentEnd(int p) {
        final String s = text;
        final int len = length;
        for (; p < len; p++) {
            char c = s.charAt(p);
            if (c == '\n') {
                return p + 1;
            }
            if (c == '\r') {
                return p + 1 < len && s.charAt(p + 1) == '\n' ? p + 2 : p + 1;
            }
        }
        return -1;
    }

    /** Whether a blank, a comment or a token begins at p: the end of a run of invalid characters. */
    private boolean beginsSomething(int p) {
        char c = text.charAt(p);
        return c == ' ' || c == '\n' || c == '\t' || c == '\r' || c == '\f' || scan(p) != INVALID;
    }

    /** The kind of the token at pos, which is no blank; its end in {@link #scanEnd}. */
    private int scan(int pos) {
        final String s = text;
        final int len = length;
        char c = s.charAt(pos);
        if (c >= 128) {
            return isWordChar(c) ? word(pos) : invalid(pos);
        }
        int cls = ASCII[c];
        switch (cls) {
        case WORD:
            return word(pos);
        case DIGIT:
            return number(pos);
        case SPECIAL:
            break;
        case 0:
            return invalid(pos);
        default:
            scanEnd = pos + 1;
            return cls;
        }
        char d = pos + 1 < len ? s.charAt(pos + 1) : 0;
        switch (c) {
        case '.':
            if (d >= '0' && d <= '9') {
                return number(pos);
            }
            scanEnd = pos + 1;
            return DOT;
        case '[': {
            int e = quotedEnd(pos + 1, ']');
            if (e < 0) {
                scanEnd = pos + 1;
                return LBRACKET;
            }
            scanEnd = e;
            return QUOTED_ID;
        }
        case '\'':
            return quoted(pos, '\'', SINGLE_QUOTED_STRING);
        case '"':
            return quoted(pos, '"', DOUBLE_QUOTED_STRING);
        case '&':
            if (d == '[') {
                int e = quotedEnd(pos + 2, ']');
                if (e < 0) {
                    return invalid(pos);
                }
                scanEnd = e;
                return AMP_QUOTED_ID;
            }
            if ((d | 0x20) >= 'a' && (d | 0x20) <= 'z') {
                scanEnd = wordEnd(pos + 2);
                return AMP_UNQUOTED_ID;
            }
            return invalid(pos);
        case '<':
            if (d == '=') {
                scanEnd = pos + 2;
                return LE;
            }
            if (d == '>') {
                scanEnd = pos + 2;
                return NE;
            }
            scanEnd = pos + 1;
            return LT;
        case '>':
            if (d == '=') {
                scanEnd = pos + 2;
                return GE;
            }
            scanEnd = pos + 1;
            return GT;
        default: // '|'
            if (d == '|') {
                scanEnd = pos + 2;
                return CONCAT;
            }
            return invalid(pos);
        }
    }

    private int invalid(int pos) {
        scanEnd = pos + 1;
        return INVALID;
    }

    private static boolean isWordChar(char c) {
        return (WORD_BITS[c >>> 6] & 1L << c) != 0;
    }

    /** Where the name part from p ends. */
    private int wordEnd(int p) {
        final String s = text;
        final int len = length;
        while (p < len) {
            char c = s.charAt(p);
            if (c < 128 ? ASCII[c] != WORD && ASCII[c] != DIGIT : !isWordChar(c)) {
                break;
            }
            p++;
        }
        return p;
    }

    /** A name or, in ASCII letters and "_" of any case, a keyword. */
    private int word(int pos) {
        final String s = text;
        final int len = length;
        char c = s.charAt(pos);
        boolean keyword = c < 128 && c != '$';
        int hash = c & 0xDF;
        int p = pos + 1;
        while (p < len) {
            c = s.charAt(p);
            if (c < 128) {
                int cls = ASCII[c];
                if (cls == WORD) {
                    hash = 31 * hash + (c & 0xDF);
                    keyword &= c != '$';
                } else if (cls == DIGIT) {
                    hash = 31 * hash + c;
                    keyword = false;
                } else {
                    break;
                }
            } else if (isWordChar(c)) {
                hash = 31 * hash + c;
                keyword = false;
            } else {
                break;
            }
            p++;
        }
        scanEnd = p;
        scanInfo = hash;
        int n = p - pos;
        if (keyword && n >= 2 && n <= MAX_KEYWORD_LENGTH) {
            for (int slot = slot(hash, n);; slot = (slot + 1) & (KEYWORD_SLOTS - 1)) {
                String k = KEYWORD_TEXT[slot];
                if (k == null) {
                    break;
                }
                // up to 6 characters of A-Z and _ (values 30 apart) the hash in base 31 is the word itself
                if (KEYWORD_HASH[slot] == hash && k.length() == n && (n <= 6 || isKeyword(pos, k))) {
                    return KEYWORD_KIND[slot];
                }
            }
        }
        return ID;
    }

    /** The word at pos, of ASCII letters and "_" only, is the keyword in any case. */
    private boolean isKeyword(int pos, String keyword) {
        final String s = text;
        for (int i = 0; i < keyword.length(); i++) {
            if ((s.charAt(pos + i) & 0xDF) != keyword.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Numbers: digits with an optional point and digits, or a point and digits; an exponent makes them approximate,
     * a type suffix (f, d) a floating point literal, which the grammar takes nowhere.
     */
    private int number(int pos) {
        final String s = text;
        final int len = length;
        int p = pos;
        int k;
        if (s.charAt(p) == '.') {
            p = digits(p + 1);
            k = DECIMAL_NUMERIC_LITERAL;
        } else {
            p = digits(p);
            k = UNSIGNED_INTEGER_LITERAL;
            if (p < len && s.charAt(p) == '.') {
                p = digits(p + 1);
                k = DECIMAL_NUMERIC_LITERAL;
            }
        }
        if (p < len && (s.charAt(p) | 0x20) == 'e') {
            int q = p + 1;
            if (q < len && (s.charAt(q) == '+' || s.charAt(q) == '-')) {
                q++;
            }
            if (q < len && s.charAt(q) >= '0' && s.charAt(q) <= '9') {
                p = digits(q);
                k = APPROX_NUMERIC_LITERAL;
            }
        }
        if (p < len) {
            char f = s.charAt(p);
            if (f == 'f' || f == 'F' || f == 'd' || f == 'D') {
                p++;
                k = FLOATING_POINT_LITERAL;
            }
        }
        scanEnd = p;
        return k;
    }

    private int digits(int p) {
        final String s = text;
        final int len = length;
        while (p < len) {
            char c = s.charAt(p);
            if (c < '0' || c > '9') {
                break;
            }
            p++;
        }
        return p;
    }

    private int quoted(int pos, char close, int quotedKind) {
        int e = quotedEnd(pos + 1, close);
        if (e < 0) {
            return invalid(pos);
        }
        scanEnd = e;
        return quotedKind;
    }

    /**
     * The end of a quoted token whose content begins at from, a doubled closing character being content; -1 if it
     * is not closed. In a run of closing characters an odd one closes the token; an even run either is content or,
     * if nothing closes the token later, its last character closes it: the longest match of the grammar.
     */
    private int quotedEnd(int from, char close) {
        final String s = text;
        final int len = length;
        int lastEnd = -1;
        boolean lastDoubled = false;
        boolean runs = false;
        int i = s.indexOf(close, from);
        while (i >= 0) {
            int r = i + 1;
            while (r < len && s.charAt(r) == close) {
                r++;
            }
            if (((r - i) & 1) != 0) {
                scanInfo = runs || r - i > 1 ? 1 : 0;
                return r;
            }
            lastEnd = r - 1;
            lastDoubled = runs || r - i > 2;
            runs = true;
            i = r < len ? s.indexOf(close, r) : -1;
        }
        scanInfo = lastDoubled ? 1 : 0;
        return lastEnd;
    }

    /** The content of the next token, quoted with one character before and {@code close} after it. */
    final String quotedContent(int before, char close) {
        return info != 0 ? unquote(start + before, end - 1, close) : text.substring(start + before, end - 1);
    }

    /**
     * The content of the quoted token from s to e, the doubled closing character taken once.
     */
    final String unquote(int s, int e, char close) {
        int i = text.indexOf(close, s, e);
        if (i < 0) {
            return text.substring(s, e);
        }
        StringBuilder b = new StringBuilder(e - s - 1);
        int from = s;
        do {
            b.append(text, from, i + 1);
            from = i + 2;
            i = from < e ? text.indexOf(close, from, e) : -1;
        } while (i >= 0);
        return b.append(text, from, e).toString();
    }

    // --- errors, worded and placed as by the ccc parser and its wrapper

    /** The next token is none of the expected ones. */
    final SyntaxError unexpected(long[] expected) {
        return error(kind, start, end, null, expected);
    }

    /** The next token is not the expected one. */
    final SyntaxError expecting(int expectedKind) {
        return error(kind, start, end, null, Kinds.set(expectedKind));
    }

    /** An error with its own message, placed at the last consumed token. */
    final SyntaxError atPrevious(String message) {
        return prevKind < 0 ? error(kind, start, end, message, null)
                : error(prevKind, prevStart, prevEnd, message, null);
    }

    private SyntaxError error(int locKind, int locStart, int locEnd, String message, long[] expected) {
        int line;
        int column;
        if (locKind == EOF && prevKind >= 0) {
            // the end lies past the text: the statement ends right after its last token
            int last = prevEnd > prevStart ? prevEnd - 1 : prevStart;
            line = line(last);
            column = (prevEnd > prevStart ? column(last) : column(prevStart)) + 1;
        } else {
            line = line(locStart);
            column = column(locStart);
        }
        StringBuilder b = new StringBuilder("Encountered an error at (or somewhere around) input:").append(line).append(':').append(column);
        if (message != null) {
            b.append('\n').append(message);
        }
        if (locKind == EOF) {
            b.append("\nUnexpected end of input.");
        }
        if (expected != null && !Kinds.contains(expected, locKind)) {
            String content = locKind == EOF ? "" : text.substring(locStart, locEnd);
            if (content.isEmpty()) {
                b.append("\n Found token of type ").append(Kinds.name(locKind));
            } else {
                if (content.length() > 32) {
                    content = content.substring(0, 32) + "...";
                }
                b.append("\nFound string \"");
                escape(b, content);
                b.append("\" ");
                if (!Kinds.isFixedText(locKind)) {
                    b.append("of type ").append(Kinds.name(locKind));
                }
            }
            if (Kinds.size(expected) == 1) {
                b.append("\nWas expecting: ");
            } else {
                b.append("\nWas expecting one of the following:\n");
            }
            String separator = "";
            for (int k = 0; k < COUNT; k++) {
                if (Kinds.contains(expected, k)) {
                    b.append(separator).append(Kinds.name(k));
                    separator = ", ";
                }
            }
        }
        return new SyntaxError(b.toString(), line, column);
    }

    private static void escape(StringBuilder b, String s) {
        s.codePoints().forEach(ch -> {
            switch (ch) {
            case '\b' -> b.append("\\b");
            case '\t' -> b.append("\\t");
            case '\n' -> b.append("\\n");
            case '\f' -> b.append("\\f");
            case '\r' -> b.append("\\r");
            case '"' -> b.append("\\\"");
            case '\'' -> b.append("\\'");
            case '\\' -> b.append("\\\\");
            default -> {
                if (Character.isISOControl(ch)) {
                    String hex = "0000" + Integer.toString(ch, 16);
                    b.append("\\u").append(hex, hex.length() - 4, hex.length());
                } else {
                    b.appendCodePoint(ch);
                }
            }
            }
        });
    }

    /** The 1-based line of the offset. */
    final int line(int pos) {
        int n = 1;
        int limit = Math.min(pos, length);
        for (int i = 0; i < limit; i++) {
            if (text.charAt(i) == '\n') {
                n++;
            }
        }
        return n;
    }

    /**
     * The 1-based column of the offset, counted in code points, a tab going on to the next multiple of 4; past the
     * text it is 1. A line without tabs and supplementary characters is counted in chars.
     */
    final int column(int pos) {
        if (pos >= length || pos == 0) {
            return 1;
        }
        int lineStart = text.lastIndexOf('\n', pos - 1) + 1;
        int lineEnd = text.indexOf('\n', pos);
        if (lineEnd < 0) {
            lineEnd = length;
        }
        boolean counted = true;
        for (int i = lineStart; i < lineEnd; i++) {
            char c = text.charAt(i);
            if (c == '\t' || Character.isHighSurrogate(c)) {
                counted = false;
                break;
            }
        }
        if (counted) {
            return pos - lineStart + 1;
        }
        if (Character.isLowSurrogate(text.charAt(pos))) {
            pos--;
        }
        int result = 1;
        for (int i = lineStart; i < pos; i++) {
            char c = text.charAt(i);
            if (c == '\t') {
                result += 4 - (result - 1) % 4;
            } else if (Character.isHighSurrogate(c)) {
                result++;
                i++;
            } else {
                result++;
            }
        }
        return result;
    }
}
