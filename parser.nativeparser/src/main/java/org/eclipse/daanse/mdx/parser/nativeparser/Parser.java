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

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.eclipse.daanse.mdx.model.api.CallStatement;
import org.eclipse.daanse.mdx.model.api.CreateMemberStatement;
import org.eclipse.daanse.mdx.model.api.CreateSetStatement;
import org.eclipse.daanse.mdx.model.api.DropSubcubeStatement;
import org.eclipse.daanse.mdx.model.api.CreateSubcubeStatement;
import org.eclipse.daanse.mdx.model.api.CubeReference;
import org.eclipse.daanse.mdx.model.api.DrillthroughStatement;
import org.eclipse.daanse.mdx.model.api.DropMemberStatement;
import org.eclipse.daanse.mdx.model.api.DropSetStatement;
import org.eclipse.daanse.mdx.model.api.ExplainStatement;
import org.eclipse.daanse.mdx.model.api.MdxStatement;
import org.eclipse.daanse.mdx.model.api.QualifiedName;
import org.eclipse.daanse.mdx.model.api.RefreshStatement;
import org.eclipse.daanse.mdx.model.api.ReturnItem;
import org.eclipse.daanse.mdx.model.api.SelectStatement;
import org.eclipse.daanse.mdx.model.api.SetEvaluation;
import org.eclipse.daanse.mdx.model.api.TransactionKind;
import org.eclipse.daanse.mdx.model.api.TransactionStatement;
import org.eclipse.daanse.mdx.model.api.UpdateStatement;
import org.eclipse.daanse.mdx.model.api.expression.CompoundId;
import org.eclipse.daanse.mdx.model.api.expression.KeyObjectIdentifier;
import org.eclipse.daanse.mdx.model.api.expression.MdxExpression;
import org.eclipse.daanse.mdx.model.api.expression.NameObjectIdentifier;
import org.eclipse.daanse.mdx.model.api.expression.ObjectIdentifier;
import org.eclipse.daanse.mdx.model.api.expression.ObjectIdentifier.Quoting;
import org.eclipse.daanse.mdx.model.api.expression.operation.AmpersandQuotedPropertyOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.BracesOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.CaseOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.CastOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.EmptyOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.FunctionOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.InfixOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.MethodOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.OperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.ParenthesesOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.PlainPropertyOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.PostfixOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.PrefixOperationAtom;
import org.eclipse.daanse.mdx.model.api.expression.operation.QuotedPropertyOperationAtom;
import org.eclipse.daanse.mdx.model.api.select.Allocation;
import org.eclipse.daanse.mdx.model.api.select.Axis;
import org.eclipse.daanse.mdx.model.api.select.CreateMemberBodyClause;
import org.eclipse.daanse.mdx.model.api.select.CreateSetBodyClause;
import org.eclipse.daanse.mdx.model.api.select.MemberPropertyDefinition;
import org.eclipse.daanse.mdx.model.api.select.SelectCellPropertyListClause;
import org.eclipse.daanse.mdx.model.api.select.SelectCubeClause;
import org.eclipse.daanse.mdx.model.api.select.SelectCubeClauseSubStatement;
import org.eclipse.daanse.mdx.model.api.select.SelectDimensionPropertyListClause;
import org.eclipse.daanse.mdx.model.api.select.SelectQueryAsteriskClause;
import org.eclipse.daanse.mdx.model.api.select.SelectQueryAxesClause;
import org.eclipse.daanse.mdx.model.api.select.SelectQueryAxisClause;
import org.eclipse.daanse.mdx.model.api.select.SelectQueryClause;
import org.eclipse.daanse.mdx.model.api.select.SelectSlicerAxisClause;
import org.eclipse.daanse.mdx.model.api.select.SelectWithClause;
import org.eclipse.daanse.mdx.model.api.select.UpdateClause;
import org.eclipse.daanse.mdx.model.record.CallStatementR;
import org.eclipse.daanse.mdx.model.record.CreateMemberStatementR;
import org.eclipse.daanse.mdx.model.record.CreateSetStatementR;
import org.eclipse.daanse.mdx.model.record.DropSubcubeStatementR;
import org.eclipse.daanse.mdx.model.record.CreateSubcubeStatementR;
import org.eclipse.daanse.mdx.model.record.DrillthroughStatementR;
import org.eclipse.daanse.mdx.model.record.DropMemberStatementR;
import org.eclipse.daanse.mdx.model.record.DropSetStatementR;
import org.eclipse.daanse.mdx.model.record.ExplainStatementR;
import org.eclipse.daanse.mdx.model.record.QualifiedNameR;
import org.eclipse.daanse.mdx.model.record.RefreshStatementR;
import org.eclipse.daanse.mdx.model.record.ReturnItemR;
import org.eclipse.daanse.mdx.model.record.SelectStatementR;
import org.eclipse.daanse.mdx.model.record.TransactionStatementR;
import org.eclipse.daanse.mdx.model.record.UpdateStatementR;
import org.eclipse.daanse.mdx.model.record.expression.CallExpressionR;
import org.eclipse.daanse.mdx.model.record.expression.CompoundIdR;
import org.eclipse.daanse.mdx.model.record.expression.KeyObjectIdentifierR;
import org.eclipse.daanse.mdx.model.record.expression.NameObjectIdentifierR;
import org.eclipse.daanse.mdx.model.record.expression.NullLiteralR;
import org.eclipse.daanse.mdx.model.record.expression.NumericLiteralR;
import org.eclipse.daanse.mdx.model.record.expression.StringLiteralR;
import org.eclipse.daanse.mdx.model.record.expression.SymbolLiteralR;
import org.eclipse.daanse.mdx.model.record.select.AxisR;
import org.eclipse.daanse.mdx.model.record.select.CreateMemberBodyClauseR;
import org.eclipse.daanse.mdx.model.record.select.CreateSetBodyClauseR;
import org.eclipse.daanse.mdx.model.record.select.MeasureBodyClauseR;
import org.eclipse.daanse.mdx.model.record.select.MemberPropertyDefinitionR;
import org.eclipse.daanse.mdx.model.record.select.SelectCellPropertyListClauseR;
import org.eclipse.daanse.mdx.model.record.select.SelectCubeClauseNameR;
import org.eclipse.daanse.mdx.model.record.select.SelectCubeClauseSubStatementR;
import org.eclipse.daanse.mdx.model.record.select.SelectDimensionPropertyListClauseR;
import org.eclipse.daanse.mdx.model.record.select.SelectQueryAsteriskClauseR;
import org.eclipse.daanse.mdx.model.record.select.SelectQueryAxesClauseR;
import org.eclipse.daanse.mdx.model.record.select.SelectQueryAxisClauseR;
import org.eclipse.daanse.mdx.model.record.select.SelectQueryEmptyClauseR;
import org.eclipse.daanse.mdx.model.record.select.SelectSlicerAxisClauseR;
import org.eclipse.daanse.mdx.model.record.select.UpdateClauseR;

/**
 * The MDX grammar of the ccc parser as a recursive descent, with the same decisions, trees and error messages.
 * <p>
 * Every method that stands for a production of the ccc grammar takes {@code d}, the depth the ccc parser has there
 * (its call stack: one entry per production called), so {@link #maxNesting} stops the same input. Lists are built
 * on a stack of the parser and handed to the records as immutable lists, which they take without a copy.
 */
final class Parser extends Lexer {

    /** The default of {@code maxNesting}, as in the ccc parser. */
    static final int DEFAULT_MAX_NESTING = 1000;

    // first sets, one bit each per kind
    private static final byte NAME = 1;
    private static final byte ATOM = 2;
    private static final byte TERM = 4;
    private static final byte EXPRESSION = 8;
    private static final byte AXES = 16;
    private static final byte WITH_CLAUSE = 32;
    private static final byte RELATION = 64;
    private static final byte[] FIRST = new byte[COUNT];

    static {
        for (int k : new int[] { QUOTED_ID, ID, AXIS, DIMENSION, PROPERTIES, ATSIGN }) {
            FIRST[k] |= NAME | ATOM | TERM | EXPRESSION | AXES;
        }
        for (int k : new int[] { SINGLE_QUOTED_STRING, DOUBLE_QUOTED_STRING, UNSIGNED_INTEGER_LITERAL,
                APPROX_NUMERIC_LITERAL, DECIMAL_NUMERIC_LITERAL, NULL, CAST, LPAREN, LBRACE, CASE }) {
            FIRST[k] |= ATOM | TERM | EXPRESSION | AXES;
        }
        for (int k : new int[] { PLUS, MINUS, EXISTING }) {
            FIRST[k] |= TERM | EXPRESSION | AXES;
        }
        FIRST[NOT] |= EXPRESSION | AXES | RELATION;
        FIRST[NON] |= AXES;
        for (int k : new int[] { CELL, MEMBER, MEASURE, SET, ID }) {
            FIRST[k] |= WITH_CLAUSE;
        }
        for (int k : new int[] { EQ, NE, LT, GT, LE, GE, IS, MATCHES, IN }) {
            FIRST[k] |= RELATION;
        }
    }

    // what an error names as expected, as the ccc parser does
    private static final long[] S_STATEMENT = set(BEGIN, COMMIT, DRILLTHROUGH, EXPLAIN, REFRESH, ROLLBACK, SELECT,
            UPDATE, WITH, ID);
    private static final long[] S_EXPLAINED = set(DRILLTHROUGH, SELECT, WITH);
    private static final long[] S_WITH_CLAUSE = set(CELL, MEMBER, MEASURE, SET, ID);
    private static final long[] S_NAME = set(AXIS, DIMENSION, PROPERTIES, ATSIGN, ID, QUOTED_ID);
    private static final long[] S_CUBE = union(S_NAME, LPAREN);
    private static final long[] S_IDENTIFIER = union(S_NAME, AMP_QUOTED_ID, AMP_UNQUOTED_ID);
    private static final long[] S_CELL_PROPERTY = set(ID, QUOTED_ID);
    private static final long[] S_ATOM = union(S_NAME, CASE, CAST, NULL, LPAREN, LBRACE, UNSIGNED_INTEGER_LITERAL,
            APPROX_NUMERIC_LITERAL, DECIMAL_NUMERIC_LITERAL, SINGLE_QUOTED_STRING, DOUBLE_QUOTED_STRING);
    private static final long[] S_FACTOR = union(S_ATOM, PLUS, MINUS, EXISTING);
    private static final long[] S_EXPRESSION = union(S_FACTOR, NOT);
    private static final long[] S_TRAN = set(TRAN, TRANSACTION);
    private static final long[] S_AXIS = set(AXIS, CHAPTERS, COLUMNS, PAGES, ROWS, SECTIONS,
            UNSIGNED_INTEGER_LITERAL);

    /** The functions a RETURN column may be wrapped in, in upper case. */
    private static final Set<String> RETURN_FUNCTIONS = Set.of("NAME", "UNIQUENAME", "KEY", "CAPTION", "MEMBERVALUE",
            "CUSTOMROLLUP", "CUSTOMROLLUPPROPERTIES", "UNARYOPERATOR");

    // the operation atoms are values, one of each will do
    private static final InfixOperationAtom OR_OP = new InfixOperationAtom("OR");
    private static final InfixOperationAtom XOR_OP = new InfixOperationAtom("XOR");
    private static final InfixOperationAtom RANGE_OP = new InfixOperationAtom(":");
    private static final InfixOperationAtom AND_OP = new InfixOperationAtom("AND");
    private static final InfixOperationAtom EQ_OP = new InfixOperationAtom("=");
    private static final InfixOperationAtom NE_OP = new InfixOperationAtom("<>");
    private static final InfixOperationAtom LT_OP = new InfixOperationAtom("<");
    private static final InfixOperationAtom GT_OP = new InfixOperationAtom(">");
    private static final InfixOperationAtom LE_OP = new InfixOperationAtom("<=");
    private static final InfixOperationAtom GE_OP = new InfixOperationAtom(">=");
    private static final InfixOperationAtom IS_OP = new InfixOperationAtom("IS");
    private static final InfixOperationAtom MATCHES_OP = new InfixOperationAtom("MATCHES");
    private static final InfixOperationAtom IN_OP = new InfixOperationAtom("IN");
    private static final InfixOperationAtom PLUS_OP = new InfixOperationAtom("+");
    private static final InfixOperationAtom MINUS_OP = new InfixOperationAtom("-");
    private static final InfixOperationAtom CONCAT_OP = new InfixOperationAtom("||");
    private static final InfixOperationAtom TIMES_OP = new InfixOperationAtom("*");
    private static final InfixOperationAtom DIVIDE_OP = new InfixOperationAtom("/");
    private static final InfixOperationAtom POWER_OP = new InfixOperationAtom("^");
    private static final InfixOperationAtom AS_OP = new InfixOperationAtom("AS");
    private static final PrefixOperationAtom NOT_OP = new PrefixOperationAtom("NOT");
    private static final PrefixOperationAtom NEGATE_OP = new PrefixOperationAtom("-");
    private static final PrefixOperationAtom EXISTING_OP = new PrefixOperationAtom("Existing");
    private static final PostfixOperationAtom IS_NULL_OP = new PostfixOperationAtom("IS NULL");
    private static final PostfixOperationAtom IS_EMPTY_OP = new PostfixOperationAtom("IS EMPTY");
    private static final CastOperationAtom CAST_OP = new CastOperationAtom();
    private static final ParenthesesOperationAtom PARENTHESES_OP = new ParenthesesOperationAtom();
    private static final BracesOperationAtom BRACES_OP = new BracesOperationAtom();
    private static final EmptyOperationAtom EMPTY_OP = new EmptyOperationAtom();
    private static final CaseOperationAtom CASE_MATCH_OP = new CaseOperationAtom("_CaseMatch");
    private static final CaseOperationAtom CASE_TEST_OP = new CaseOperationAtom("_CaseTest");

    private static final SelectQueryAsteriskClause ASTERISK_CLAUSE = new SelectQueryAsteriskClauseR();
    private static final SelectQueryEmptyClauseR EMPTY_CLAUSE = new SelectQueryEmptyClauseR();
    private static final CubeReference CURRENT_CUBE = new CubeReference.Current();
    private static final CubeReference OMITTED_CUBE = new CubeReference.Omitted();

    /**
     * Unquoted names seen before (functions, properties, dimensions written without brackets), shared by all
     * parsers and found by the hash the lexer took of the word: a name that comes again is the record made the
     * first time. Direct-mapped, a newer name takes the slot; the records are values with final fields only, so
     * the table needs no lock.
     */
    private static final NameObjectIdentifierR[] UNQUOTED_NAMES = new NameObjectIdentifierR[1024];

    private final Set<String> propertyWords;
    private final int maxNesting;

    /**
     * True while the operand of a {@code Cast(<operand> AS <type>)} is parsed: there the AS belongs to the cast, not
     * to an inline set alias. Every nested expression clears it again.
     */
    private boolean inCastOperand;

    /** The elements of the lists under construction, the innermost on top. */
    private Object[] stack = new Object[16];
    private int sp;

    /**
     * @param text       the statement, line ends already LF
     * @param maxNesting at least 1
     */
    Parser(String text, Set<String> propertyWords, int maxNesting) {
        super(text);
        this.propertyWords = propertyWords;
        this.maxNesting = maxNesting;
    }

    // --- tokens

    private void expect(int k) {
        if (kind != k) {
            throw expecting(k);
        }
        advance();
    }

    private SyntaxError nestedTooDeep() {
        return atPrevious("statement is nested too deep, the limit is " + maxNesting + " nested productions");
    }

    // --- lists

    private void push(Object element) {
        if (sp == stack.length) {
            stack = Arrays.copyOf(stack, sp * 2);
        }
        stack[sp++] = element;
    }

    /** The elements pushed since {@code base}, as an immutable list; they leave the stack. */
    @SuppressWarnings("unchecked")
    private <E> List<E> popList(int base) {
        Object[] s = stack;
        int n = sp - base;
        sp = base;
        // List.of with up to ten arguments fills its array itself, beyond that it copies the one it is given
        return (List<E>) switch (n) {
        case 0 -> List.of();
        case 1 -> List.of(s[base]);
        case 2 -> List.of(s[base], s[base + 1]);
        case 3 -> List.of(s[base], s[base + 1], s[base + 2]);
        case 4 -> List.of(s[base], s[base + 1], s[base + 2], s[base + 3]);
        case 5 -> List.of(s[base], s[base + 1], s[base + 2], s[base + 3], s[base + 4]);
        case 6 -> List.of(s[base], s[base + 1], s[base + 2], s[base + 3], s[base + 4], s[base + 5]);
        case 7 -> List.of(s[base], s[base + 1], s[base + 2], s[base + 3], s[base + 4], s[base + 5], s[base + 6]);
        case 8 -> List.of(s[base], s[base + 1], s[base + 2], s[base + 3], s[base + 4], s[base + 5], s[base + 6],
                s[base + 7]);
        case 9 -> List.of(s[base], s[base + 1], s[base + 2], s[base + 3], s[base + 4], s[base + 5], s[base + 6],
                s[base + 7], s[base + 8]);
        case 10 -> List.of(s[base], s[base + 1], s[base + 2], s[base + 3], s[base + 4], s[base + 5], s[base + 6],
                s[base + 7], s[base + 8], s[base + 9]);
        default -> List.of(Arrays.copyOfRange(s, base, base + n));
        };
    }

    private static CallExpressionR call(OperationAtom op, MdxExpression x) {
        return new CallExpressionR(op, List.of(x));
    }

    private static CallExpressionR call(OperationAtom op, MdxExpression x, MdxExpression y) {
        return new CallExpressionR(op, List.of(x, y));
    }

    // --- statements

    MdxStatement mdxStatement() {
        MdxStatement statement = switch (kind) {
        case SELECT, WITH -> selectStatement(1);
        case DRILLTHROUGH -> drillthroughStatement(1);
        case EXPLAIN -> explainStatement(1);
        case REFRESH -> refreshStatement();
        case UPDATE -> updateStatement(1);
        case BEGIN, COMMIT, ROLLBACK -> transactionStatement();
        default -> {
            // CREATE and DROP are words, not tokens: they stay names everywhere else
            if (isWord("CREATE")) {
                if (isWord2("SUBCUBE")) {
                    // CREATE SUBCUBE = ... and CREATE SUBCUBE.x = ... stay the positional CREATE of a member
                    advance();
                    yield isPositionalCreate() ? positionalCreateMemberStatement(1) : subcubeAfterCreate();
                }
                // the positional CREATE <member> = <expression> of a cube script begins with a name, no word
                yield switch (kindAfterNames()) {
                case MEMBER, QUOTED_ID, DOT, EQ -> createMemberStatement(1);
                default -> createSetStatement(1);
                };
            }
            if (isWord("DROP")) {
                if (isWord2("SUBCUBE")) {
                    yield dropSubcubeStatement();
                }
                yield peek2() == SET ? dropSetStatement() : dropMemberStatement();
            }
            if (isWord("CALL")) {
                yield callStatement(1);
            }
            throw unexpected(S_STATEMENT);
        }
        };
        expect(EOF);
        return statement;
    }

    /**
     * {@code CALL <procedure> [ON <cube>]}. CALL is a word, not a token. The procedure is read as a primary
     * expression: a.b.Proc(x) is the method Proc on a.b, Proc(x) a function, a.b.Proc a compound id.
     */
    CallStatement callStatement(int d) {
        advance();
        MdxExpression procedure = primary(d + 1);
        Optional<NameObjectIdentifier> cube = Optional.empty();
        if (kind == ON) {
            advance();
            cube = Optional.of(nameObjectIdentifier());
        }
        return new CallStatementR(procedure, cube);
    }

    DrillthroughStatement drillthroughStatement(int d) {
        expect(DRILLTHROUGH);
        Optional<Integer> maxRows = Optional.empty();
        Optional<Integer> firstRowSet = Optional.empty();
        if (kind == MAXROWS) {
            advance();
            expect(UNSIGNED_INTEGER_LITERAL);
            maxRows = Optional.of(Integer.valueOf(previousImage()));
        }
        if (kind == FIRSTROWSET) {
            advance();
            expect(UNSIGNED_INTEGER_LITERAL);
            firstRowSet = Optional.of(Integer.valueOf(previousImage()));
        }
        SelectStatement select = selectStatement(d + 1);
        List<ReturnItem> returnItems = null;
        if (kind == RETURN) {
            advance();
            returnItems = returnItems();
        }
        return new DrillthroughStatementR(maxRows, firstRowSet, select, returnItems);
    }

    ExplainStatement explainStatement(int d) {
        expect(EXPLAIN);
        expect(PLAN);
        expect(FOR);
        MdxStatement statement = switch (kind) {
        case SELECT, WITH -> selectStatement(d + 1);
        case DRILLTHROUGH -> drillthroughStatement(d + 1);
        default -> throw unexpected(S_EXPLAINED);
        };
        return new ExplainStatementR(statement);
    }

    List<ReturnItem> returnItems() {
        int base = sp;
        push(returnItem());
        while (kind == COMMA) {
            advance();
            push(returnItem());
        }
        return popList(base);
    }

    /** A bare column, e.g. [$Port].[Port], or one wrapped in a function: Key([$Port].[Port], 2). */
    private ReturnItem returnItem() {
        if (kind != ID || peek2() != LPAREN || !RETURN_FUNCTIONS.contains(image().toUpperCase(Locale.ROOT))) {
            return new ReturnItemR(compoundId());
        }
        String function = image();
        advance();
        advance();
        CompoundId column = compoundId();
        int base = sp;
        while (kind == COMMA) {
            advance();
            push(expression(1));
        }
        expect(RPAREN);
        return new ReturnItemR(column, Optional.of(function), popList(base));
    }

    SelectWithClause selectWithClause(int d) {
        switch (kind) {
        case CELL:
            advance();
            expect(CALCULATION);
            // CREATE CELL CALCULATION is not supported: the ccc grammar takes seven NOT and gives null
            notSeven();
            return null;
        case MEMBER, ID:
            if (isWord("CALCULATED")) {
                advance();
            }
            expect(MEMBER);
            return createMemberBodyClause(d + 1);
        case SET:
            advance();
            return createSetBodyClause(d + 1);
        case MEASURE:
            advance();
            notSeven();
            return new MeasureBodyClauseR();
        default:
            throw unexpected(S_WITH_CLAUSE);
        }
    }

    private void notSeven() {
        for (int i = 0; i < 7; i++) {
            expect(NOT);
        }
    }

    SelectStatement selectStatement(int d) {
        int base = sp;
        if (kind == WITH) {
            advance();
            push(selectWithClause(d + 1));
            while ((FIRST[kind] & WITH_CLAUSE) != 0) {
                push(selectWithClause(d + 1));
            }
        }
        expect(SELECT);
        SelectQueryClause query = selectQueryClause(d);
        expect(FROM);
        SelectCubeClause cube = selectCubeClause(d + 1);
        Optional<SelectSlicerAxisClause> slicer = kind == WHERE ? selectSlicerAxisClause(d + 1) : Optional.empty();
        SelectCellPropertyListClause cellProperties = kind == CELL || kind == PROPERTIES
                ? selectCellPropertyListClause()
                : null;
        // a null clause (CELL CALCULATION) fails here, as in the record of the ccc parser
        return new SelectStatementR(popList(base), query, cube, slicer, Optional.ofNullable(cellProperties));
    }

    /** What follows SELECT: *, axes or nothing. */
    private SelectQueryClause selectQueryClause(int d) {
        if (kind == ASTERISK) {
            advance();
            return ASTERISK_CLAUSE;
        }
        if ((FIRST[kind] & AXES) != 0) {
            return selectQueryAxesClause(d + 1);
        }
        return EMPTY_CLAUSE;
    }

    SelectCubeClause selectCubeClause(int d) {
        if (d > maxNesting) {
            throw nestedTooDeep();
        }
        if ((FIRST[kind] & NAME) != 0) {
            return new SelectCubeClauseNameR(nameObjectIdentifier());
        }
        return subselect(d);
    }

    /** {@code [NON VISUAL] (SELECT ...)} at depth {@code d}; VISUAL is a word, not a token. */
    private SelectCubeClauseSubStatement subselect(int d) {
        boolean nonVisual = false;
        if (kind == NON && isWord2("VISUAL")) {
            advance();
            advance();
            nonVisual = true;
            if (kind != LPAREN) {
                throw expecting(LPAREN);
            }
        } else if (kind != LPAREN) {
            throw unexpected(S_CUBE);
        }
        advance();
        SelectCubeClauseSubStatement subselect = subselectBody(d, nonVisual);
        expect(RPAREN);
        return subselect;
    }

    /** {@code SELECT <axes> FROM <cube> [WHERE <slicer>]} of a subselect at depth {@code d}, no WITH. */
    private SelectCubeClauseSubStatement subselectBody(int d, boolean nonVisual) {
        expect(SELECT);
        SelectQueryClause query = selectQueryClause(d + 1);
        expect(FROM);
        SelectCubeClause cube = selectCubeClause(d + 2);
        Optional<SelectSlicerAxisClause> slicer = kind == WHERE ? selectSlicerAxisClause(d + 2) : Optional.empty();
        return new SelectCubeClauseSubStatementR(query, cube, slicer, nonVisual);
    }

    /**
     * {@code CREATE SUBCUBE <cube> AS <select> | NON VISUAL (<select>)}, CREATE SUBCUBE already read. The select is
     * kept as a subselect; WITH, NON EMPTY and the properties are not read, as the reference does not allow them.
     */
    CreateSubcubeStatement createSubcubeStatement(int d) {
        NameObjectIdentifier cubeName = nameObjectIdentifier();
        expect(AS);
        SelectCubeClauseSubStatement subcube = kind == SELECT ? subselectBody(d + 1, false) : subselect(d + 1);
        return new CreateSubcubeStatementR(cubeName, subcube);
    }

    /** {@code DROP SUBCUBE <cube>}; SUBCUBE is a word, not a token. */
    DropSubcubeStatement dropSubcubeStatement() {
        expect(ID);
        expect(ID);
        return new DropSubcubeStatementR(nameObjectIdentifier());
    }

    SelectQueryAsteriskClause selectQueryAsteriskClause() {
        expect(ASTERISK);
        return ASTERISK_CLAUSE;
    }

    SelectQueryAxesClause selectQueryAxesClause(int d) {
        int base = sp;
        push(selectQueryAxisClause(d + 1));
        while (kind == COMMA) {
            advance();
            push(selectQueryAxisClause(d + 1));
        }
        return new SelectQueryAxesClauseR(popList(base));
    }

    Optional<SelectSlicerAxisClause> selectSlicerAxisClause(int d) {
        expect(WHERE);
        return Optional.of(new SelectSlicerAxisClauseR(expression(d + 1)));
    }

    SelectCellPropertyListClause selectCellPropertyListClause() {
        boolean cell = false;
        if (kind == CELL) {
            advance();
            cell = true;
        }
        expect(PROPERTIES);
        int base = sp;
        push(cellPropertyName());
        while (kind == COMMA) {
            advance();
            push(cellPropertyName());
        }
        return new SelectCellPropertyListClauseR(popList(base), cell);
    }

    /** A plain or a bracketed name, e.g. VALUE or [FORMATTED_VALUE]. */
    private String cellPropertyName() {
        String name;
        if (kind == ID) {
            name = image();
        } else if (kind == QUOTED_ID) {
            name = quotedContent(1, ']');
        } else {
            throw unexpected(S_CELL_PROPERTY);
        }
        advance();
        return name;
    }

    /** CREATE <member> = <expression>, CREATE already read. */
    private CreateMemberStatement positionalCreateMemberStatement(int d) {
        return new CreateMemberStatementR(false, false, OMITTED_CUBE, positionalCreateMemberBodyClause(d + 1));
    }

    /** CREATE SUBCUBE, CREATE already read. */
    private CreateSubcubeStatement subcubeAfterCreate() {
        expect(ID);
        return createSubcubeStatement(1);
    }

    /**
     * The positional CREATE of a cube script, CREATE <member> = <expression>, starts at the next token: a bracketed
     * name, or an unbracketed one followed by . or =. CURRENTCUBE is left to the keyword form, the words of the
     * keyword form (SESSION, CALCULATED, ...) are followed by neither . nor =.
     */
    private boolean isPositionalCreate() {
        if (kind == QUOTED_ID) {
            return true;
        }
        if (kind != ID || isWord("CURRENTCUBE")) {
            return false;
        }
        int next = peek2();
        return next == DOT || next == EQ;
    }

    /** The body of the positional CREATE: <member> = <expression> [, <identifier> = <expression>]... */
    CreateMemberBodyClause positionalCreateMemberBodyClause(int d) {
        CompoundId name = compoundId();
        expect(EQ);
        MdxExpression expression = setMemberExpression(d + 1);
        int base = sp;
        while (kind == COMMA) {
            advance();
            push(memberPropertyDefinition(d + 1));
        }
        return new CreateMemberBodyClauseR(name, expression, popList(base));
    }

    CreateMemberBodyClause createMemberBodyClause(int d) {
        CompoundId name = compoundId();
        expect(AS);
        MdxExpression expression = setMemberExpression(d + 1);
        int base = sp;
        while (kind == COMMA) {
            advance();
            push(memberPropertyDefinition(d + 1));
        }
        return new CreateMemberBodyClauseR(name, expression, popList(base));
    }

    CreateSetBodyClause createSetBodyClause(int d) {
        CompoundId name = compoundId();
        expect(AS);
        MdxExpression expression = setMemberExpression(d + 1);
        int base = sp;
        while (kind == COMMA) {
            advance();
            push(memberPropertyDefinition(d + 1));
        }
        return new CreateSetBodyClauseR(name, expression, popList(base));
    }

    MemberPropertyDefinition memberPropertyDefinition(int d) {
        ObjectIdentifier name = identifier();
        expect(EQ);
        return new MemberPropertyDefinitionR(expression(d + 1), name);
    }

    /**
     * The formula of a member or set. A single-quoted string is the whole formula only when a clause boundary
     * follows it; it is then parsed as an expression of its own, up to the end of the string: input after the
     * expression is an error, not dropped, as in the ccc and cccx parsers. Otherwise the string merely begins an
     * expression, e.g. 'a' || 'b'.
     */
    private MdxExpression setMemberExpression(int d) {
        if (kind == SINGLE_QUOTED_STRING && isClauseBoundary(peek2())) {
            advance();
            if (prevEnd - prevStart == 2) {
                return new StringLiteralR("");
            }
            String formula = unquote(prevStart + 1, prevEnd - 1, '\'');
            String failure;
            try {
                Parser inner = new Parser(formula, propertyWords, maxNesting);
                MdxExpression expression = inner.expression(0);
                inner.expect(EOF);
                return expression;
            } catch (SyntaxError e) {
                failure = e.getMessage();
            } catch (RuntimeException e) {
                failure = "Failed to parse MDX expression";
            } catch (StackOverflowError e) {
                failure = "statement is nested too deep";
            }
            // the position of the string, the inner one is in the message
            throw atPrevious("parseSetMemberExpression error " + failure);
        }
        if ((FIRST[kind] & EXPRESSION) != 0) {
            return expression(d + 1);
        }
        throw unexpected(S_EXPRESSION);
    }

    private boolean isClauseBoundary(int next) {
        return switch (next) {
        case COMMA, SELECT, EOF, CELL, MEMBER, SET, MEASURE -> true;
        default -> isWord2("CALCULATED");
        };
    }

    SelectDimensionPropertyListClause selectDimensionPropertyListClause() {
        if (kind == DIMENSION) {
            advance();
        }
        expect(PROPERTIES);
        int base = sp;
        push(compoundId());
        while (kind == COMMA) {
            advance();
            push(compoundId());
        }
        return new SelectDimensionPropertyListClauseR(popList(base));
    }

    RefreshStatement refreshStatement() {
        expect(REFRESH);
        expect(CUBE);
        return new RefreshStatementR(nameObjectIdentifier());
    }

    CreateMemberStatement createMemberStatement(int d) {
        expect(ID);
        if (isPositionalCreate()) {
            return positionalCreateMemberStatement(d);
        }
        boolean session = false;
        boolean calculated = false;
        if (isWord("SESSION")) {
            advance();
            session = true;
        }
        if (isWord("CALCULATED")) {
            advance();
            calculated = true;
        }
        expect(MEMBER);
        CubeReference cube = cubeReference();
        expect(DOT);
        return new CreateMemberStatementR(session, calculated, cube, createMemberBodyClause(d + 1));
    }

    CreateSetStatement createSetStatement(int d) {
        expect(ID);
        boolean session = false;
        Optional<SetEvaluation> evaluation = Optional.empty();
        boolean hidden = false;
        if (isWord("SESSION")) {
            advance();
            session = true;
        }
        if (isWord("STATIC")) {
            advance();
            evaluation = Optional.of(SetEvaluation.STATIC);
        } else if (isWord("DYNAMIC")) {
            advance();
            evaluation = Optional.of(SetEvaluation.DYNAMIC);
        }
        if (isWord("HIDDEN")) {
            advance();
            hidden = true;
        }
        expect(SET);
        CubeReference cube = cubeReference();
        expect(DOT);
        return new CreateSetStatementR(session, evaluation, hidden, cube, createSetBodyClause(d + 1));
    }

    DropMemberStatement dropMemberStatement() {
        expect(ID);
        expect(MEMBER);
        return new DropMemberStatementR(qualifiedNames());
    }

    DropSetStatement dropSetStatement() {
        expect(ID);
        expect(SET);
        return new DropSetStatementR(qualifiedNames());
    }

    private List<QualifiedName> qualifiedNames() {
        int base = sp;
        push(qualifiedName());
        while (kind == COMMA) {
            advance();
            push(qualifiedName());
        }
        return popList(base);
    }

    private QualifiedName qualifiedName() {
        CubeReference cube = cubeReference();
        expect(DOT);
        return new QualifiedNameR(cube, compoundId());
    }

    /** CURRENTCUBE unbracketed; [CURRENTCUBE] is a cube of that name. */
    private CubeReference cubeReference() {
        if (isWord("CURRENTCUBE")) {
            advance();
            return CURRENT_CUBE;
        }
        if ((FIRST[kind] & NAME) == 0) {
            throw unexpected(S_NAME);
        }
        return new CubeReference.Named(nameObjectIdentifier());
    }

    private TransactionStatement transactionStatement() {
        TransactionKind transactionKind = switch (kind) {
        case BEGIN -> TransactionKind.BEGIN;
        case COMMIT -> TransactionKind.COMMIT;
        default -> TransactionKind.ROLLBACK;
        };
        advance();
        if (kind != TRANSACTION && kind != TRAN) {
            throw unexpected(S_TRAN);
        }
        advance();
        return new TransactionStatementR(transactionKind);
    }

    UpdateStatement updateStatement(int d) {
        expect(UPDATE);
        expect(CUBE);
        NameObjectIdentifier cube = nameObjectIdentifier();
        expect(SET);
        int base = sp;
        push(updateClause(d + 1));
        while (kind == COMMA) {
            advance();
            push(updateClause(d + 1));
        }
        return new UpdateStatementR(cube, popList(base));
    }

    private UpdateClause updateClause(int d) {
        MdxExpression tuple = atom(d + 1);
        expect(EQ);
        MdxExpression value = expression(d + 1);
        Allocation allocation = Allocation.NO_ALLOCATION;
        MdxExpression weight = null;
        switch (kind) {
        case USE_EQUAL_ALLOCATION -> {
            advance();
            allocation = Allocation.USE_EQUAL_ALLOCATION;
        }
        case USE_EQUAL_INCREMENT -> {
            advance();
            allocation = Allocation.USE_EQUAL_INCREMENT;
        }
        case USE_WEIGHTED_ALLOCATION, USE_WEIGHTED_INCREMENT -> {
            allocation = kind == USE_WEIGHTED_ALLOCATION ? Allocation.USE_WEIGHTED_ALLOCATION
                    : Allocation.USE_WEIGHTED_INCREMENT;
            advance();
            if (kind == BY) {
                advance();
                weight = expression(d + 1);
            }
        }
        default -> {
        }
        }
        return new UpdateClauseR(tuple, value, allocation, Optional.ofNullable(weight));
    }

    /** {@code [NON EMPTY] <set> [<dimension properties>] ON <axis>} */
    SelectQueryAxisClause selectQueryAxisClause(int d) {
        boolean nonEmpty = false;
        if (kind == NON) {
            advance();
            expect(EMPTY);
            nonEmpty = true;
        }
        MdxExpression expression = expression(d + 1);
        SelectDimensionPropertyListClause properties = kind == DIMENSION || kind == PROPERTIES
                ? selectDimensionPropertyListClause()
                : null;
        expect(ON);
        Axis axis;
        switch (kind) {
        case UNSIGNED_INTEGER_LITERAL -> {
            advance();
            axis = AxisR.create(Integer.valueOf(previousImage()));
        }
        case AXIS -> {
            advance();
            expect(LPAREN);
            expect(UNSIGNED_INTEGER_LITERAL);
            int n = Integer.valueOf(previousImage());
            expect(RPAREN);
            axis = AxisR.create(n);
        }
        case COLUMNS -> {
            advance();
            axis = AxisR.COLUMNS_NAMED;
        }
        case ROWS -> {
            advance();
            axis = AxisR.ROWS_NAMED;
        }
        case PAGES -> {
            advance();
            axis = AxisR.PAGES_NAMED;
        }
        case SECTIONS -> {
            advance();
            axis = AxisR.SECTIONS_NAMED;
        }
        case CHAPTERS -> {
            advance();
            axis = AxisR.CHAPTERS_NAMED;
        }
        default -> throw unexpected(S_AXIS);
        }
        return new SelectQueryAxisClauseR(nonEmpty, expression, axis, properties);
    }

    private String previousImage() {
        return text.substring(prevStart, prevEnd);
    }

    // --- names

    CompoundId compoundId() {
        int base = sp;
        push(identifier());
        while (kind == DOT) {
            advance();
            push(identifier());
        }
        return new CompoundIdR(popList(base));
    }

    private ObjectIdentifier identifier() {
        if ((FIRST[kind] & NAME) != 0) {
            return nameObjectIdentifier();
        }
        if (kind == AMP_QUOTED_ID || kind == AMP_UNQUOTED_ID) {
            return keyIdentifier();
        }
        throw unexpected(S_IDENTIFIER);
    }

    /** [name], name, a keyword that is a name (DIMENSION, PROPERTIES, AXIS) or @name. */
    private NameObjectIdentifier nameObjectIdentifier() {
        String name;
        Quoting quoting = Quoting.UNQUOTED;
        switch (kind) {
        case QUOTED_ID -> {
            name = quotedContent(1, ']');
            quoting = Quoting.QUOTED;
        }
        case ID, AXIS, DIMENSION, PROPERTIES -> {
            NameObjectIdentifierR shared = unquotedName();
            advance();
            return shared;
        }
        case ATSIGN -> {
            advance();
            if (kind != ID) {
                throw expecting(ID);
            }
            name = prevEnd == start ? text.substring(prevStart, end) : "@" + image();
        }
        default -> throw unexpected(S_NAME);
        }
        advance();
        return new NameObjectIdentifierR(name, quoting);
    }

    /** The next token, a word, as an unquoted name; shared if it was seen before. */
    private NameObjectIdentifierR unquotedName() {
        final NameObjectIdentifierR[] names = UNQUOTED_NAMES;
        int h = info;
        int slot = (h ^ h >>> 10) & (names.length - 1);
        NameObjectIdentifierR shared = names[slot];
        int n = end - start;
        if (shared != null) {
            String name = shared.name();
            if (name.length() == n && text.regionMatches(start, name, 0, n)) {
                return shared;
            }
        }
        NameObjectIdentifierR name = new NameObjectIdentifierR(text.substring(start, end), Quoting.UNQUOTED);
        names[slot] = name;
        return name;
    }

    /** For example '&foo&[1]&bar' in '[x].&foo&[1]&bar.[y]'. */
    private KeyObjectIdentifier keyIdentifier() {
        int base = sp;
        do {
            if (kind == AMP_QUOTED_ID) {
                push(new NameObjectIdentifierR(quotedContent(2, ']'), Quoting.QUOTED));
            } else {
                push(new NameObjectIdentifierR(text.substring(start + 1, end), Quoting.UNQUOTED));
            }
            advance();
        } while (kind == AMP_QUOTED_ID || kind == AMP_UNQUOTED_ID);
        return new KeyObjectIdentifierR(popList(base));
    }

    // --- expressions

    MdxExpression expression(int d) {
        boolean saved = inCastOperand;
        inCastOperand = false;
        MdxExpression x = unaliasedExpression(d + 1);
        inCastOperand = saved;
        return x;
    }

    /** OR, XOR and the range {@code :}, left to right. */
    private MdxExpression unaliasedExpression(int d) {
        if (d > maxNesting) {
            throw nestedTooDeep();
        }
        MdxExpression x = term5(d + 1);
        for (;;) {
            InfixOperationAtom op;
            switch (kind) {
            case OR -> op = OR_OP;
            case XOR -> op = XOR_OP;
            case COLON -> op = RANGE_OP;
            default -> {
                return x;
            }
            }
            advance();
            x = call(op, x, term5(d + 1));
        }
    }

    private MdxExpression term5(int d) {
        MdxExpression x = term4(d + 1);
        while (kind == AND) {
            advance();
            x = call(AND_OP, x, term4(d + 1));
        }
        return x;
    }

    private MdxExpression term4(int d) {
        if (kind == NOT) {
            advance();
            if (d > maxNesting) {
                throw nestedTooDeep();
            }
            return call(NOT_OP, term4(d + 1));
        }
        if ((FIRST[kind] & TERM) == 0) {
            throw unexpected(S_EXPRESSION);
        }
        return term3(d + 1);
    }

    /** Comparisons, IS, MATCHES and IN, left to right. */
    private MdxExpression term3(int d) {
        MdxExpression x = term2(d + 1);
        while ((FIRST[kind] & RELATION) != 0) {
            InfixOperationAtom op;
            switch (kind) {
            case EQ -> op = EQ_OP;
            case NE -> op = NE_OP;
            case LT -> op = LT_OP;
            case GT -> op = GT_OP;
            case LE -> op = LE_OP;
            case GE -> op = GE_OP;
            case IS -> {
                int next = peek2();
                if (next == NULL) {
                    advance();
                    advance();
                    x = call(IS_NULL_OP, x);
                    continue;
                }
                if ((FIRST[next] & TERM) == 0) {
                    advance();
                    expect(EMPTY);
                    x = call(IS_EMPTY_OP, x);
                    continue;
                }
                op = IS_OP;
            }
            case MATCHES -> op = MATCHES_OP;
            case IN -> op = IN_OP;
            default -> { // NOT MATCHES, NOT IN
                advance();
                if (kind == MATCHES) {
                    advance();
                    x = call(NOT_OP, call(MATCHES_OP, x, term2(d + 1)));
                } else {
                    expect(IN);
                    x = call(NOT_OP, call(IN_OP, x, term2(d + 1)));
                }
                continue;
            }
            }
            advance();
            x = call(op, x, term2(d + 1));
        }
        return x;
    }

    /** + - ||, left to right. */
    private MdxExpression term2(int d) {
        MdxExpression x = term(d + 1);
        for (;;) {
            InfixOperationAtom op;
            switch (kind) {
            case PLUS -> op = PLUS_OP;
            case MINUS -> op = MINUS_OP;
            case CONCAT -> op = CONCAT_OP;
            default -> {
                return x;
            }
            }
            advance();
            x = call(op, x, term(d + 1));
        }
    }

    /** * and /, left to right. */
    private MdxExpression term(int d) {
        MdxExpression x = factor(d + 1);
        for (;;) {
            InfixOperationAtom op;
            if (kind == ASTERISK) {
                op = TIMES_OP;
            } else if (kind == SOLIDUS) {
                op = DIVIDE_OP;
            } else {
                return x;
            }
            advance();
            x = call(op, x, factor(d + 1));
        }
    }

    /** A power with a sign or EXISTING; the sign binds to the power, - - 1 is no expression. */
    private MdxExpression factor(int d) {
        switch (kind) {
        case PLUS:
            advance();
            return power(d + 1);
        case MINUS:
            advance();
            return call(NEGATE_OP, power(d + 1));
        case EXISTING:
            advance();
            return call(EXISTING_OP, power(d + 1));
        default:
            if ((FIRST[kind] & ATOM) == 0) {
                throw unexpected(S_FACTOR);
            }
            return power(d + 1);
        }
    }

    /**
     * {@code x ^ y}: binds more tightly than * / and a leading sign, groups from right to left, the exponent may
     * carry a sign (SSAS).
     */
    private MdxExpression power(int d) {
        MdxExpression x = primary(d + 1);
        if (kind == CARET) {
            advance();
            return call(POWER_OP, x, factor(d + 1));
        }
        return x;
    }

    /**
     * An atom with members, properties and methods ({@code x.y}, {@code x.Prop}, {@code x.m(a)}), then inline set
     * aliases ({@code <set> AS name}), which bind more tightly than * + - : (SSAS); not inside a Cast operand.
     * <p>
     * A name stays a compound id while it is followed by more names: {@code [a].[b].&[1]}. The ccc parser makes a
     * new compound id for every part; here the parts are collected and the compound id made once.
     */
    private MdxExpression primary(int d) {
        MdxExpression x;
        if ((FIRST[kind] & NAME) != 0) {
            x = nameAtom(d + 1, d);
        } else {
            x = atom(d + 1);
        }
        while (kind == DOT) {
            advance();
            x = member(x, dotIdentifier(), d);
        }
        while (kind == AS && !inCastOperand) {
            advance();
            x = call(AS_OP, x, new CompoundIdR(List.of(identifier())));
        }
        return x;
    }

    /**
     * The atom that begins with a name, at depth {@code d}: a function call or a compound id. Below a primary (at
     * {@code primaryDepth}, else -1) the compound id takes the members that follow it, up to the first member that
     * makes it a call.
     */
    private MdxExpression nameAtom(int d, int primaryDepth) {
        int base = sp;
        NameObjectIdentifier name = nameObjectIdentifier();
        // 'whiz!bang!foo(a, b)' qualifies a function name with package names: it is the method foo on whiz.bang,
        // as whiz.bang.foo(a, b) is; the qualifiers wait on the stack
        while (kind == BANG) {
            advance();
            push(name);
            name = nameObjectIdentifier();
        }
        boolean qualified = sp > base;
        if (kind == LPAREN) {
            advance();
            if (qualified) {
                CompoundIdR qualifier = new CompoundIdR(popList(base));
                push(qualifier);
            }
            if (kind != RPAREN) {
                pushArguments(d + 1);
            }
            expect(RPAREN);
            List<MdxExpression> arguments = popList(base);
            return new CallExpressionR(qualified ? new MethodOperationAtom(name.name())
                    : new FunctionOperationAtom(name.name()), arguments);
        }
        if (qualified && name.quoting() == Quoting.UNQUOTED && isPropertyWord(name.name())) {
            return member(new CompoundIdR(popList(base)), name, primaryDepth < 0 ? d : primaryDepth);
        }
        if (primaryDepth < 0) {
            push(name);
            return new CompoundIdR(popList(base));
        }
        push(name);
        while (kind == DOT) {
            advance();
            ObjectIdentifier part = dotIdentifier();
            if (kind == LPAREN
                    || part.quoting() == Quoting.UNQUOTED && isPropertyWord(((NameObjectIdentifier) part).name())) {
                return member(new CompoundIdR(popList(base)), part, primaryDepth);
            }
            push(part);
        }
        return new CompoundIdR(popList(base));
    }

    private boolean isPropertyWord(String name) {
        return !propertyWords.isEmpty() && propertyWords.contains(name.toUpperCase());
    }

    /** What follows a dot: a name or a key. */
    private ObjectIdentifier dotIdentifier() {
        if ((FIRST[kind] & NAME) != 0) {
            return nameObjectIdentifier();
        }
        if (kind == AMP_QUOTED_ID || kind == AMP_UNQUOTED_ID) {
            return keyIdentifier();
        }
        throw unexpected(S_IDENTIFIER);
    }

    /**
     * {@code x.name(args)}, a method, or {@code x.name}, a property of x, which is no compound id that the name
     * extends. The primary is at depth {@code d}.
     */
    private MdxExpression member(MdxExpression x, ObjectIdentifier part, int d) {
        String name = nameOf(part);
        if (kind == LPAREN) {
            advance();
            int base = sp;
            push(x);
            pushArguments(d + 1);
            expect(RPAREN);
            return new CallExpressionR(new MethodOperationAtom(name), popList(base));
        }
        OperationAtom op = switch (part.quoting()) {
        case UNQUOTED -> new PlainPropertyOperationAtom(name);
        case QUOTED -> new QuotedPropertyOperationAtom(name);
        default -> new AmpersandQuotedPropertyOperationAtom(name);
        };
        return call(op, x);
    }

    /** The name of a name, or of a key of one part: x.&[1]; else null. */
    private static String nameOf(ObjectIdentifier part) {
        if (part instanceof NameObjectIdentifier name) {
            return name.name();
        }
        List<? extends NameObjectIdentifier> parts = ((KeyObjectIdentifier) part).nameObjectIdentifiers();
        return parts.size() == 1 ? parts.get(0).name() : null;
    }

    /**
     * The arguments of a call, at the depth of the argument list: comma-separated expressions, each of which may be
     * empty. They are pushed, not returned.
     */
    private void pushArguments(int d) {
        push(argument(d + 1));
        while (kind == COMMA) {
            advance();
            push(argument(d + 1));
        }
    }

    private MdxExpression argument(int d) {
        if ((FIRST[kind] & EXPRESSION) != 0) {
            return expression(d + 1);
        }
        return new CallExpressionR(EMPTY_OP, List.of());
    }

    /** Expressions, none of which may be empty, at the depth of the list. */
    private List<MdxExpression> expressions(int d) {
        int base = sp;
        push(expression(d + 1));
        while (kind == COMMA) {
            advance();
            push(expression(d + 1));
        }
        return popList(base);
    }

    private MdxExpression atom(int d) {
        switch (kind) {
        case SINGLE_QUOTED_STRING: {
            String value = quotedContent(1, '\'');
            advance();
            return new StringLiteralR(value);
        }
        case DOUBLE_QUOTED_STRING: {
            String value = quotedContent(1, '"');
            advance();
            return new StringLiteralR(value);
        }
        case UNSIGNED_INTEGER_LITERAL, DECIMAL_NUMERIC_LITERAL, APPROX_NUMERIC_LITERAL: {
            BigDecimal value = number();
            advance();
            return new NumericLiteralR(value);
        }
        case NULL:
            advance();
            return NullLiteralR.SINGLETON;
        case CAST: {
            advance();
            expect(LPAREN);
            boolean saved = inCastOperand;
            inCastOperand = true;
            MdxExpression operand = unaliasedExpression(d + 1);
            inCastOperand = saved;
            expect(AS);
            NameObjectIdentifier type = nameObjectIdentifier();
            expect(RPAREN);
            return call(CAST_OP, operand, new SymbolLiteralR(type.name()));
        }
        case LPAREN: {
            // ([Sales], [Time]) is a tuple, ([Sales]) and (5) are just expressions
            advance();
            List<MdxExpression> elements = expressions(d + 1);
            expect(RPAREN);
            return new CallExpressionR(PARENTHESES_OP, elements);
        }
        case LBRACE: {
            advance();
            List<MdxExpression> elements;
            if (kind == RBRACE) {
                elements = List.of();
            } else if ((FIRST[kind] & EXPRESSION) != 0) {
                elements = expressions(d + 1);
            } else {
                throw unexpected(S_EXPRESSION);
            }
            expect(RBRACE);
            return new CallExpressionR(BRACES_OP, elements);
        }
        case CASE:
            return caseExpression(d + 1);
        default:
            if ((FIRST[kind] & NAME) != 0) {
                return nameAtom(d, -1);
            }
            throw unexpected(S_ATOM);
        }
    }

    /**
     * The value of the number token, as {@code new BigDecimal(image)} gives it; without the text for the usual
     * integers and decimals of up to 18 characters.
     */
    private BigDecimal number() {
        if (kind != APPROX_NUMERIC_LITERAL && end - start <= 18) {
            long unscaled = 0;
            int scale = 0;
            boolean fraction = false;
            for (int i = start; i < end; i++) {
                char c = text.charAt(i);
                if (c == '.') {
                    fraction = true;
                } else {
                    unscaled = unscaled * 10 + (c - '0');
                    if (fraction) {
                        scale++;
                    }
                }
            }
            return BigDecimal.valueOf(unscaled, scale);
        }
        return new BigDecimal(image());
    }

    /** CASE [x] WHEN a THEN b ... [ELSE c] END: with x a match, without it a test. */
    private MdxExpression caseExpression(int d) {
        advance();
        int base = sp;
        boolean match = false;
        if ((FIRST[kind] & EXPRESSION) != 0) {
            push(expression(d + 1));
            match = true;
        }
        while (kind == WHEN) {
            advance();
            push(expression(d + 1));
            expect(THEN);
            push(expression(d + 1));
        }
        if (kind == ELSE) {
            advance();
            push(expression(d + 1));
        }
        expect(END);
        return new CallExpressionR(match ? CASE_MATCH_OP : CASE_TEST_OP, popList(base));
    }
}
