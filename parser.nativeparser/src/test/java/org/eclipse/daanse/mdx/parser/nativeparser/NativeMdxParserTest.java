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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.eclipse.daanse.mdx.model.api.MdxStatement;
import org.eclipse.daanse.mdx.model.api.expression.CallExpression;
import org.eclipse.daanse.mdx.model.api.expression.CompoundId;
import org.eclipse.daanse.mdx.model.api.expression.MdxExpression;
import org.eclipse.daanse.mdx.model.api.expression.NameObjectIdentifier;
import org.eclipse.daanse.mdx.model.api.expression.NumericLiteral;
import org.eclipse.daanse.mdx.parser.api.MdxParserException;
import org.junit.jupiter.api.Test;

/**
 * What the lexer and parser do where it is easy to get wrong. That they do what the ccc parser does is checked by
 * SameOutcomeTest in the combined tests, for many more texts.
 */
class NativeMdxParserTest {

    private static MdxExpression expression(String mdx) throws MdxParserException {
        return new NativeMdxParser(mdx, Set.of("MEMBERS")).parseExpression();
    }

    @Test
    void noPropertyWordsIsNone() throws MdxParserException {
        assertThat(new NativeMdxParser("[a].Members", null).parseExpression()).isInstanceOf(CompoundId.class);
        assertThat(expression("[a].Members")).isInstanceOf(CallExpression.class);
    }

    @Test
    void keywordsAreInAsciiLettersOnly() throws MdxParserException {
        // a long s and a dotless i stay letters of a name
        assertThat(expression("\u017Felect")).isInstanceOf(CompoundId.class);
        assertThat(expression("selectx")).isInstanceOf(CompoundId.class);
        assertThat(catchThrowableOfType(MdxParserException.class, () -> expression("select"))).isNotNull();
    }

    @Test
    void aCommentThatIsNotClosedEndsTheText() throws MdxParserException {
        assertThat(new NativeMdxParser("SELECT FROM [c] /* open", Set.of()).parseMdxStatement()).isNotNull();
        assertThat(new NativeMdxParser("SELECT FROM [c] -- no line end", Set.of()).parseMdxStatement()).isNotNull();
    }

    @Test
    void numbersKeepTheirScale() throws MdxParserException {
        List<String> texts = List.of("1", "007", "1.50", ".5", "1.", "0.000", "1e5", "1.5E-3", "123456789012345678",
                "12345678901234567890123");
        for (String text : texts) {
            NumericLiteral literal = (NumericLiteral) expression(text);
            assertThat(literal.value()).as(text).isEqualTo(new BigDecimal(text));
        }
    }

    @Test
    void anErrorIsPlacedInLinesAndColumns() {
        MdxParserException e = catchThrowableOfType(MdxParserException.class,
                () -> new NativeMdxParser("SELECT\r\n\t[a] ON 0\r\nFROM", Set.of()).parseMdxStatement());
        // CR LF is one line end, the statement ends after FROM
        assertThat(e.line()).isEqualTo(3);
        assertThat(e.column()).isEqualTo(5);
        assertThat(e.getMessage()).startsWith("Encountered an error at (or somewhere around) input:3:5\nUnexpected end of input.");
    }

    @Test
    void theNestingLimitCountsProductions() throws MdxParserException {
        // a parenthesis costs 11 productions of the ccc grammar
        String nested = "(".repeat(8) + "1" + ")".repeat(8);
        assertThat(new NativeMdxParser(nested, Set.of(), 100).parseExpression()).isNotNull();
        MdxParserException e = catchThrowableOfType(MdxParserException.class,
                () -> new NativeMdxParser(nested, Set.of(), 50).parseExpression());
        assertThat(e.getMessage()).contains("statement is nested too deep, the limit is 50 nested productions");
    }

    @Test
    void parsingGoesOnWhereTheLastCallStopped() throws MdxParserException {
        NativeMdxParser parser = new NativeMdxParser("[a], [b]", Set.of());
        assertThat(((NameObjectIdentifier) ((CompoundId) parser.parseExpression()).objectIdentifiers().get(0)).name())
                .isEqualTo("a");
        assertThat(catchThrowableOfType(MdxParserException.class, parser::parseExpression)).isNotNull();
    }

    @Test
    void sharedNamesStayRightAcrossThreads() throws Exception {
        // more distinct names than the tables have slots, so slots are taken over while other threads read them
        Random random = new Random(11);
        List<String> statements = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            StringBuilder mdx = new StringBuilder("SELECT {");
            for (int j = 0; j < 30; j++) {
                mdx.append(j == 0 ? "" : ", ").append("[d").append(random.nextInt(20_000)).append("].f")
                        .append(random.nextInt(20_000)).append(".[m").append(random.nextInt(50)).append(']');
            }
            statements.add(mdx.append("} ON 0 FROM [c").append(i).append(']').toString());
        }
        List<MdxStatement> expected = new ArrayList<>();
        for (String mdx : statements) {
            expected.add(new NativeMdxParser(mdx, Set.of()).parseMdxStatement());
        }
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int t = 0; t < 4; t++) {
                results.add(pool.submit(() -> {
                    int wrong = 0;
                    for (int pass = 0; pass < 5; pass++) {
                        for (int i = 0; i < statements.size(); i++) {
                            if (!new NativeMdxParser(statements.get(i), Set.of()).parseMdxStatement()
                                    .equals(expected.get(i))) {
                                wrong++;
                            }
                        }
                    }
                    return wrong;
                }));
            }
            for (Future<Integer> result : results) {
                assertThat(result.get()).isZero();
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
