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

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import org.eclipse.daanse.mdx.model.api.CreateMemberStatement;
import org.eclipse.daanse.mdx.model.api.CreateSetStatement;
import org.eclipse.daanse.mdx.model.api.DrillthroughStatement;
import org.eclipse.daanse.mdx.model.api.DropMemberStatement;
import org.eclipse.daanse.mdx.model.api.DropSetStatement;
import org.eclipse.daanse.mdx.model.api.ExplainStatement;
import org.eclipse.daanse.mdx.model.api.MdxStatement;
import org.eclipse.daanse.mdx.model.api.RefreshStatement;
import org.eclipse.daanse.mdx.model.api.ReturnItem;
import org.eclipse.daanse.mdx.model.api.SelectStatement;
import org.eclipse.daanse.mdx.model.api.UpdateStatement;
import org.eclipse.daanse.mdx.model.api.expression.MdxExpression;
import org.eclipse.daanse.mdx.model.api.select.MemberPropertyDefinition;
import org.eclipse.daanse.mdx.model.api.select.SelectCellPropertyListClause;
import org.eclipse.daanse.mdx.model.api.select.SelectCubeClause;
import org.eclipse.daanse.mdx.model.api.select.SelectDimensionPropertyListClause;
import org.eclipse.daanse.mdx.model.api.select.SelectQueryAsteriskClause;
import org.eclipse.daanse.mdx.model.api.select.SelectQueryAxesClause;
import org.eclipse.daanse.mdx.model.api.select.SelectQueryAxisClause;
import org.eclipse.daanse.mdx.model.api.select.SelectSlicerAxisClause;
import org.eclipse.daanse.mdx.model.api.select.SelectWithClause;
import org.eclipse.daanse.mdx.parser.api.MdxParser;
import org.eclipse.daanse.mdx.parser.api.MdxParserException;

/**
 * An MDX parser in plain Java, without a parser generator. It takes the language of the ccc parser and gives the
 * same trees; a statement it refuses ends with the same message at the same position. Every call parses on from
 * where the last one stopped.
 */
public final class NativeMdxParser implements MdxParser {

    /** How deep a statement may be nested by default, as in the ccc parser. */
    public static final int DEFAULT_MAX_NESTING = Parser.DEFAULT_MAX_NESTING;

    private final Parser parser;

    public NativeMdxParser(CharSequence mdx, Set<String> propertyWords) throws MdxParserException {
        this(mdx, propertyWords, DEFAULT_MAX_NESTING);
    }

    /**
     * @param propertyWords the property names, in upper case, that make {@code x.NAME} a property call instead of
     *                      a part of a compound id; null is none
     * @param maxNesting    how deep a statement may be nested, counted in nested productions of the ccc grammar;
     *                      a value below 1 is the default
     */
    public NativeMdxParser(CharSequence mdx, Set<String> propertyWords, int maxNesting) throws MdxParserException {
        if (mdx == null) {
            throw new MdxParserException("statement must not be null");
        }
        if (mdx.length() == 0) {
            throw new MdxParserException("statement must not be empty");
        }
        parser = new Parser(lineEndings(mdx), propertyWords == null ? Set.of() : propertyWords,
                maxNesting < 1 ? DEFAULT_MAX_NESTING : maxNesting);
    }

    /** CR LF and a lone CR become LF, as in the ccc parser; only a text with a CR is copied. */
    private static String lineEndings(CharSequence mdx) {
        String text = mdx.toString();
        if (text.indexOf('\r') < 0) {
            return text;
        }
        return text.replace("\r\n", "\n").replace('\r', '\n');
    }

    @Override
    public MdxStatement parseMdxStatement() throws MdxParserException {
        try {
            return parser.mdxStatement();
        } catch (SyntaxError e) {
            throw new MdxParserException(e.getMessage(), e, e.line(), e.column());
        } catch (RuntimeException e) {
            throw new MdxParserException(e);
        } catch (StackOverflowError e) {
            throw tooDeep();
        }
    }

    /**
     * Every failure of a parse is a MdxParserException, also the stack that runs out on input the nesting limit
     * did not stop.
     */
    private static MdxParserException tooDeep() {
        // no cause: its stack trace is as long as the stack and says nothing
        return new MdxParserException("statement is nested too deep");
    }

    private <T> T parse(String what, Supplier<T> production) throws MdxParserException {
        try {
            return production.get();
        } catch (SyntaxError e) {
            throw new MdxParserException(e.getMessage(), e, e.line(), e.column());
        } catch (RuntimeException e) {
            throw new MdxParserException("Failed to parse " + what, e);
        } catch (StackOverflowError e) {
            throw tooDeep();
        }
    }

    @Override
    public SelectStatement parseSelectStatement() throws MdxParserException {
        return parse("SELECT statement", () -> parser.selectStatement(0));
    }

    @Override
    public SelectQueryAsteriskClause parseSelectQueryAsteriskClause() throws MdxParserException {
        return parse("Select Query Asterisk Clause", parser::selectQueryAsteriskClause);
    }

    @Override
    public SelectQueryAxesClause parseSelectQueryAxesClause() throws MdxParserException {
        return parse("Select Query Axes Clause", () -> parser.selectQueryAxesClause(0));
    }

    @Override
    public MdxExpression parseExpression() throws MdxParserException {
        return parse("MDX expression", () -> parser.expression(0));
    }

    @Override
    public SelectCubeClause parseSelectCubeClause() throws MdxParserException {
        return parse("Select Cube Clause", () -> parser.selectCubeClause(0));
    }

    @Override
    public DrillthroughStatement parseDrillthroughStatement() throws MdxParserException {
        return parse("Drillthrough Statement", () -> parser.drillthroughStatement(0));
    }

    @Override
    public ExplainStatement parseExplainStatement() throws MdxParserException {
        return parse("Explain Statement", () -> parser.explainStatement(0));
    }

    @Override
    public RefreshStatement parseRefreshStatement() throws MdxParserException {
        return parse("Refresh Statement", parser::refreshStatement);
    }

    @Override
    public SelectWithClause parseSelectWithClause() throws MdxParserException {
        return parse("Select With Clause", () -> parser.selectWithClause(0));
    }

    @Override
    public MemberPropertyDefinition parseMemberPropertyDefinition() throws MdxParserException {
        return parse("Member Property Definition", () -> parser.memberPropertyDefinition(0));
    }

    @Override
    public List<? extends ReturnItem> parseReturnItems() throws MdxParserException {
        return parse("Return Items", parser::returnItems);
    }

    @Override
    public SelectCellPropertyListClause parseSelectCellPropertyListClause() throws MdxParserException {
        return parse("Select Cell Property List Clause", parser::selectCellPropertyListClause);
    }

    @Override
    public SelectDimensionPropertyListClause parseSelectDimensionPropertyListClause() throws MdxParserException {
        return parse("Select Dimension PropertyList Clause", parser::selectDimensionPropertyListClause);
    }

    @Override
    public SelectQueryAxisClause parseSelectQueryAxisClause() throws MdxParserException {
        return parse("Select Query Axis Clause", () -> parser.selectQueryAxisClause(0));
    }

    @Override
    public Optional<SelectSlicerAxisClause> parseSelectSlicerAxisClause() throws MdxParserException {
        return parse("Select Slicer Axis Clause", () -> parser.selectSlicerAxisClause(0));
    }

    @Override
    public UpdateStatement parseUpdateStatement() throws MdxParserException {
        return parse("Update Statement", () -> parser.updateStatement(0));
    }

    @Override
    public CreateMemberStatement parseCreateMemberStatement() throws MdxParserException {
        return parse("Create Member Statement", () -> parser.createMemberStatement(0));
    }

    @Override
    public CreateSetStatement parseCreateSetStatement() throws MdxParserException {
        return parse("Create Set Statement", () -> parser.createSetStatement(0));
    }

    @Override
    public DropMemberStatement parseDropMemberStatement() throws MdxParserException {
        return parse("Drop Member Statement", parser::dropMemberStatement);
    }

    @Override
    public DropSetStatement parseDropSetStatement() throws MdxParserException {
        return parse("Drop Set Statement", parser::dropSetStatement);
    }
}
