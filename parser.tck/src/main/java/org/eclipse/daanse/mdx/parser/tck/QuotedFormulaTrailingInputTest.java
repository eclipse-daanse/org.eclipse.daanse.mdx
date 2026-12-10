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
 */
package org.eclipse.daanse.mdx.parser.tck;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.daanse.mdx.parser.tck.CubeTest.propertyWords;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.eclipse.daanse.mdx.model.api.MdxStatement;
import org.eclipse.daanse.mdx.model.api.SelectStatement;
import org.eclipse.daanse.mdx.model.api.expression.NameObjectIdentifier;
import org.eclipse.daanse.mdx.model.api.select.CreateMemberBodyClause;
import org.eclipse.daanse.mdx.parser.api.MdxParserException;
import org.eclipse.daanse.mdx.parser.api.MdxParserProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.osgi.service.component.annotations.RequireServiceComponentRuntime;
import org.osgi.test.common.annotation.InjectService;

/**
 * A formula in single quotes, {@code MEMBER x AS '<expression>'}, is one whole expression: what follows the expression
 * inside the quotes is an error, not dropped. Dropping it hides mistakes: a closing parenthesis too many, or a property
 * of the member written inside the quotes, which then never applies. The statements are those of the olap tests
 * NonEmptyTest.testMon2202RunningSum, CompoundSlicerTest.testCompoundAggCalcMemberInSlicer2 and
 * NativeSetEvaluationTest.testOverridingCompoundFilter, which carried these mistakes.
 */
@RequireServiceComponentRuntime
class QuotedFormulaTrailingInputTest {

    private static MdxStatement parse(MdxParserProvider parsers, String mdx) throws MdxParserException {
        return parsers.newParser(mdx, propertyWords).parseMdxStatement();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // a closing parenthesis too many in a set formula
            "WITH SET [S] AS 'NonEmptyCrossJoin([A],NonEmptyCrossJoin([B],[C])))' SELECT [S] ON 0 FROM [Sales]",
            // a closing parenthesis too many in a member formula
            "WITH MEMBER [Store].[agg] AS 'Aggregate({([P].[Drink], [T].[Q1]), ([P].[Food], [T].[Q2])}))' "
                    + "SELECT {} ON 0 FROM [Sales] WHERE [Store].[agg]",
            // a property of the member inside the quotes
            "WITH MEMBER [Measures].[TotalVal] AS 'Aggregate(Filter({[Store].[Store City].Members}, "
                    + "[Measures].[Unit Sales] < 2300)), solve_order=900' SELECT {[Measures].[TotalVal]} ON 0 FROM [Sales]",
            // any other token after the expression
            "WITH MEMBER [Measures].[x] AS '1 2' SELECT {[Measures].[x]} ON 0 FROM [Sales]" })
    void inputAfterTheFormulaIsAnError(String mdx, @InjectService MdxParserProvider parsers) {
        MdxParserException e = assertThrows(MdxParserException.class, () -> parse(parsers, mdx));
        assertThat(e.getMessage()).isNotBlank();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "WITH SET [S] AS 'NonEmptyCrossJoin([A],NonEmptyCrossJoin([B],[C]))' SELECT [S] ON 0 FROM [Sales]",
            "WITH MEMBER [Store].[agg] AS 'Aggregate({([P].[Drink], [T].[Q1]), ([P].[Food], [T].[Q2])})' "
                    + "SELECT {} ON 0 FROM [Sales] WHERE [Store].[agg]",
            // white space around the expression is no input after it
            "WITH MEMBER [Measures].[x] AS '  1 + 2  ' SELECT {[Measures].[x]} ON 0 FROM [Sales]" })
    void theCorrectedFormulaParses(String mdx, @InjectService MdxParserProvider parsers) throws MdxParserException {
        assertThat(parse(parsers, mdx)).isInstanceOf(SelectStatement.class);
    }

    /** The property written after the closing quote belongs to the member. */
    @Test
    void aPropertyAfterTheQuotesBelongsToTheMember(@InjectService MdxParserProvider parsers)
            throws MdxParserException {
        MdxStatement statement = parse(parsers, "WITH MEMBER [Measures].[TotalVal] AS 'Aggregate(Filter("
                + "{[Store].[Store City].Members}, [Measures].[Unit Sales] < 2300))', solve_order=900 "
                + "SELECT {[Measures].[TotalVal]} ON 0 FROM [Sales]");
        CreateMemberBodyClause member = (CreateMemberBodyClause) ((SelectStatement) statement).selectWithClauses()
                .get(0);
        assertThat(member.memberPropertyDefinitions()).hasSize(1);
        assertThat(((NameObjectIdentifier) member.memberPropertyDefinitions().get(0).objectIdentifier()).name())
                .isEqualToIgnoringCase("solve_order");
    }
}
